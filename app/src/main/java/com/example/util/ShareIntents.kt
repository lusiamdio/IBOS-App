package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.InventoryEntity
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import java.io.File

object ShareIntents {

    fun buildCatalogMessage(
        businessName: String,
        phone: String,
        email: String,
        inventory: List<InventoryEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("*$businessName*")
        if (phone.isNotBlank()) sb.appendLine("Tel / WhatsApp: $phone")
        if (email.isNotBlank()) sb.appendLine("Email: $email")
        sb.appendLine()
        sb.appendLine("PRODUCT CATALOG (${inventory.size} items):")
        sb.appendLine("-----------------------------")
        inventory.forEachIndexed { idx, item ->
            val stockStatus = if (item.quantity > 0) "${item.quantity} in stock" else "On order"
            val priceStr = CurrencyUtils.formatMoney(item.sellingPriceZar, CurrencyCode.ZAR)
            sb.appendLine("${idx + 1}. ${item.name} — $priceStr ($stockStatus)")
        }
        sb.appendLine("-----------------------------")
        sb.appendLine("Total items listed: ${inventory.size}")
        sb.appendLine("Orders welcome via WhatsApp or in-store.")
        return sb.toString()
    }

    fun shareWhatsApp(context: Context, text: String, phoneDigits: String? = null) {
        val encoded = Uri.encode(text)
        val url = if (!phoneDigits.isNullOrBlank()) {
            val clean = phoneDigits.filter { it.isDigit() }
            "https://api.whatsapp.com/send?phone=$clean&text=$encoded"
        } else {
            "https://api.whatsapp.com/send?text=$encoded"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        tryLaunch(context, intent, "WhatsApp not available — opening share sheet") {
            shareGeneric(context, text, "Share via")
        }
    }

    fun shareEmail(context: Context, email: String, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(email)}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        tryLaunch(context, intent, "No email app found") {
            shareGeneric(context, body, subject)
        }
    }

    fun shareTelegram(context: Context, text: String) {
        val encoded = Uri.encode(text)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/share/url?url=&text=$encoded"))
        tryLaunch(context, intent, "Telegram not available") {
            shareGeneric(context, text, "Share catalog")
        }
    }

    fun shareSms(context: Context, phone: String, text: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(phone)}")
            putExtra("sms_body", text)
        }
        tryLaunch(context, intent, "SMS app not available") {
            shareGeneric(context, text, "Share catalog")
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun shareGeneric(context: Context, text: String, chooserTitle: String = "Share") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    private fun tryLaunch(context: Context, intent: Intent, fallbackToast: String, onFallback: () -> Unit) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, fallbackToast, Toast.LENGTH_SHORT).show()
            onFallback()
        }
    }
}
