package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.domain.model.AssistantLanguage
import com.example.domain.model.AssistantMode
import com.example.domain.model.BusinessGrowthRoadmap
import com.example.domain.model.ChatMessage
import com.example.domain.model.ScannedReceiptResult
import com.example.domain.model.StockAuditItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "IbosAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class GeminiAiRepository {

    private fun baseModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a concise, practical business advisor inside IBOS (Informal Business Operating System) " +
                        "for South African merchants (spaza shops, produce stalls, kotas, salons, micro-wholesalers). " +
                        "Keep answers crisp, accurate, numeric where relevant (ZAR), and actionable. Do not mention AI branding."
                )
            }
        )

    private val primaryTextModel by lazy { baseModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { baseModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "vendor" to Schema.string(description = "Supplier or store name"),
            "date" to Schema.string(description = "Invoice or receipt date"),
            "totalZar" to Schema.double(description = "Total amount in ZAR"),
            "items" to Schema.array(Schema.string(), description = "Line items purchased")
        )
    )

    private fun receiptModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = receiptSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryReceiptModel by lazy { receiptModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackReceiptModel by lazy { receiptModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val auditSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "itemName" to Schema.string(),
                        "estimatedCount" to Schema.integer(),
                        "status" to Schema.enumeration(listOf("OK", "LOW", "CRITICAL"))
                    )
                )
            )
        )
    )

    private fun auditModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = auditSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryAuditModel by lazy { auditModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackAuditModel by lazy { auditModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val roadmapSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(),
            "risks" to Schema.array(Schema.string()),
            "opportunities" to Schema.array(Schema.string()),
            "financialPlan" to Schema.array(Schema.string())
        )
    )

    private fun roadmapModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = roadmapSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryRoadmapModel by lazy { roadmapModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackRoadmapModel by lazy { roadmapModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamAssistantReply(
        history: List<ChatMessage>,
        userPrompt: String,
        mode: AssistantMode,
        language: AssistantLanguage,
        merchantContext: String,
        locationCoords: String,
        onPartial: (String) -> Unit
    ): String {
        val modeInstruction = when (mode) {
            AssistantMode.GENERAL -> "Answer as a business operations desk advisor."
            AssistantMode.MARKET_INTEL -> "Provide South African informal retail market pricing intel and wholesale trend guidance."
            AssistantMode.SUPPLIERS -> "Recommend practical wholesale sourcing strategies and nearby trade corridors around coordinates $locationCoords."
        }
        val contextualPrompt = "$modeInstruction Respond in ${language.displayName} (${language.code}). " +
            "Merchant context: $merchantContext\n\nQuery: $userPrompt"

        val chatHistory = history.takeLast(8).map { msg ->
            content(if (msg.role == "user") "user" else "model") { text(msg.text) }
        }

        val reply = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onPartial(sb.toString())
                }
            }
            sb.toString()
        }
        if (reply.isBlank()) throw IllegalStateException("Empty response received from advisor.")
        return reply
    }

    suspend fun translateText(sourceText: String, targetDialect: String): String {
        val prompt = "Translate the following business text accurately into $targetDialect. " +
            "Return only the translated text with natural merchant phrasing:\n\n$sourceText"
        val result = runWithFallback { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString()
        }
        if (result.isBlank()) throw IllegalStateException("Empty translation returned.")
        return result.trim()
    }

    suspend fun scanReceipt(bitmap: Bitmap): ScannedReceiptResult {
        val prompt = content {
            image(bitmap)
            text(
                "Extract the receipt or wholesale invoice details. Provide vendor name, date, totalZar as a number in South African Rand, " +
                    "and a list of concise line items."
            )
        }
        val jsonStr = runWithFallback(primaryReceiptModel, fallbackReceiptModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Could not read receipt text.")
        val json = JSONObject(jsonStr)
        val arr = json.optJSONArray("items")
        val items = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }
        return ScannedReceiptResult(
            vendor = json.optString("vendor", "Unknown Supplier"),
            date = json.optString("date", ""),
            totalZar = json.optDouble("totalZar", 0.0),
            items = items
        )
    }

    suspend fun analyzeShelfFrames(frames: List<Bitmap>): List<StockAuditItem> {
        val prompt = content {
            frames.take(5).forEach { frame -> image(frame) }
            text(
                "Inspect these retail shelf frames. Identify visible product groups, estimate unit count on shelf, " +
                    "and classify status as OK, LOW, or CRITICAL."
            )
        }
        val jsonStr = runWithFallback(primaryAuditModel, fallbackAuditModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("No shelf audit data returned.")
        val json = JSONObject(jsonStr)
        val arr = json.optJSONArray("items")
        return buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        StockAuditItem(
                            itemName = obj.optString("itemName", "Item"),
                            estimatedCount = obj.optInt("estimatedCount", 0),
                            status = obj.optString("status", "OK")
                        )
                    )
                }
            }
        }
    }

    suspend fun generateGrowthRoadmap(situation: String, merchantMetrics: String): BusinessGrowthRoadmap {
        val prompt = "Analyze this South African informal merchant situation and build a growth roadmap.\n" +
            "Metrics: $merchantMetrics\nSituation: $situation"
        val jsonStr = runWithFallback(primaryRoadmapModel, fallbackRoadmapModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Empty roadmap returned.")
        val json = JSONObject(jsonStr)
        fun readList(key: String): List<String> {
            val arr = json.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).map { arr.getString(it) }
        }
        return BusinessGrowthRoadmap(
            summary = json.optString("summary", ""),
            risks = readList("risks"),
            opportunities = readList("opportunities"),
            financialPlan = readList("financialPlan")
        )
    }

    suspend fun generateStorefrontGraphic(promptText: String, aspectLabel: String): Bitmap {
        val ratio = when (aspectLabel) {
            "16:9" -> AspectRatio.LANDSCAPE_16x9
            "9:16" -> AspectRatio.PORTRAIT_9x16
            else -> AspectRatio.SQUARE_1x1
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(ratio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val model = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                "Clean minimalist commercial retail storefront promotional poster, high-contrast modern design, no watermark: $promptText"
            )
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
        return bitmap ?: throw IllegalStateException("No graphic was returned by the image model.")
    }
}
