package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseAuthResult(
    val userId: String,
    val accessToken: String,
    val email: String?
)

/**
 * Lightweight Supabase Auth & Postgrest REST client backed by BuildConfig credentials.
 * Falls back gracefully to offline-first local mode when placeholder keys are present.
 */
class SupabaseRestClient(
    private val baseUrl: String = BuildConfig.SUPABASE_URL,
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            !baseUrl.contains("YOUR_PROJECT_REF") &&
            anonKey.isNotBlank() &&
            !anonKey.contains("YOUR_SUPABASE_ANON_KEY")

    suspend fun signInWithPassword(email: String, password: String): Result<SupabaseAuthResult> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(IllegalStateException("Supabase offline mode"))
            }
            try {
                val payload = JSONObject().apply {
                    put("email", email)
                    put("password", password)
                }
                val request = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/auth/v1/token?grant_type=password")
                    .addHeader("apikey", anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Auth HTTP ${response.code}: $body"))
                    }
                    val json = JSONObject(body)
                    val token = json.getString("access_token")
                    val user = json.getJSONObject("user")
                    Result.success(
                        SupabaseAuthResult(
                            userId = user.getString("id"),
                            accessToken = token,
                            email = user.optString("email", email)
                        )
                    )
                }
            } catch (e: Exception) {
                Log.w("SupabaseClient", "Sign-in fallback to offline", e)
                Result.failure(e)
            }
        }

    suspend fun signUp(email: String, password: String, metadata: JSONObject): Result<SupabaseAuthResult> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(IllegalStateException("Supabase offline mode"))
            }
            try {
                val payload = JSONObject().apply {
                    put("email", email)
                    put("password", password)
                    put("data", metadata)
                }
                val request = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/auth/v1/signup")
                    .addHeader("apikey", anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Sign-up HTTP ${response.code}: $body"))
                    }
                    val json = JSONObject(body)
                    val user = json.optJSONObject("user") ?: json
                    val token = json.optString("access_token", "")
                    Result.success(
                        SupabaseAuthResult(
                            userId = user.getString("id"),
                            accessToken = token,
                            email = user.optString("email", email)
                        )
                    )
                }
            } catch (e: Exception) {
                Log.w("SupabaseClient", "Sign-up fallback to offline", e)
                Result.failure(e)
            }
        }

    suspend fun upsertRecord(
        table: String,
        payloadJson: String,
        accessToken: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.success(Unit)
        }
        try {
            val bearer = accessToken?.takeIf { it.isNotBlank() } ?: anonKey
            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/rest/v1/$table")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $bearer")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(payloadJson.toRequestBody(jsonMedia))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty()
                    return@withContext Result.failure(IllegalStateException("Supabase $table HTTP ${response.code}: $err"))
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchTable(
        table: String,
        accessToken: String?,
        filterColumn: String = "user_id",
        filterValue: String
    ): Result<JSONArray> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.success(JSONArray())
        }
        try {
            val bearer = accessToken?.takeIf { it.isNotBlank() } ?: anonKey
            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/rest/v1/$table?$filterColumn=eq.$filterValue&select=*")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $bearer")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Fetch $table HTTP ${response.code}"))
                }
                Result.success(JSONArray(body.ifBlank { "[]" }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
