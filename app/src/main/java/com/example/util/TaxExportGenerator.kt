package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.data.local.ExpenseEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.SaleEntity
import com.example.domain.tax.SarsSbcTaxResult
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TaxExportGenerator {

    fun generateSarsPdf(
        context: Context,
        profile: ProfileEntity,
        totalRevenueZar: Double,
        totalExpensesZar: Double,
        taxResult: SarsSbcTaxResult
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "IBOS_SARS_Tax_Statement_${profile.operatorCode}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#18181B") }
        canvas.drawRect(0f, 0f, 595f, 110f, headerBg)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 24f
            isFakeBoldText = true
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#FBBF24")
            textSize = 12f
            isFakeBoldText = true
        }
        canvas.drawText("IBOS · SARS SBC Section 12E Statement", 36f, 52f, titlePaint)
        canvas.drawText("Informal Business Operating System · Republic of South Africa", 36f, 78f, subPaint)

        val labelPaint = Paint().apply {
            color = Color.parseColor("#52525B")
            textSize = 12f
        }
        val valPaint = Paint().apply {
            color = Color.parseColor("#09090B")
            textSize = 14f
            isFakeBoldText = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E4E4E7")
            strokeWidth = 1f
        }

        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())
        var y = 152f
        fun row(label: String, value: String) {
            canvas.drawText(label, 36f, y, labelPaint)
            canvas.drawText(value, 310f, y, valPaint)
            y += 12f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 26f
        }

        row("Trading Business", profile.businessName)
        row("Operator Code", profile.operatorCode)
        row("Owner / Region", "${profile.fullName} · ${profile.region}")
        row("Generated On", dateStr)
        y += 10f
        row("Total Inflows (Revenue)", CurrencyUtils.formatMoney(totalRevenueZar, CurrencyCode.ZAR))
        row("Total Outflows (Expenses)", CurrencyUtils.formatMoney(totalExpensesZar, CurrencyCode.ZAR))
        row("Net Operating Margin", CurrencyUtils.formatMoney(totalRevenueZar - totalExpensesZar, CurrencyCode.ZAR))
        row("Taxable Profit", CurrencyUtils.formatMoney(taxResult.taxableProfit, CurrencyCode.ZAR))
        row("SARS SBC Bracket", taxResult.bracketName)
        row("Rate Applied", taxResult.rateApplied)
        row("Estimated Tax To Pay", CurrencyUtils.formatMoney(taxResult.taxToPay, CurrencyCode.ZAR))
        row("Post-Tax Net Margin", CurrencyUtils.formatMoney(taxResult.netAfterTax, CurrencyCode.ZAR))

        val footPaint = Paint().apply {
            color = Color.parseColor("#71717A")
            textSize = 10f
        }
        canvas.drawText(
            "Prepared for provisional SME review under SARS Small Business Corporation Section 12E guidelines.",
            36f,
            795f,
            footPaint
        )

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateLedgerCsv(
        context: Context,
        profile: ProfileEntity,
        sales: List<SaleEntity>,
        expenses: List<ExpenseEntity>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "IBOS_Ledger_${profile.operatorCode}.csv")
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        val sb = StringBuilder()
        sb.appendLine("Type,Date,Description,CategoryOrMethod,AmountZAR")
        sales.forEach { s ->
            sb.appendLine("INFLOW,${fmt.format(Date(s.createdAt))},\"POS Sale (${s.itemCount} items)\",${s.paymentMethod},${"%.2f".format(Locale.US, s.totalZar)}")
        }
        expenses.forEach { e ->
            val safeTitle = e.title.replace("\"", "\"\"")
            sb.appendLine("OUTFLOW,${fmt.format(Date(e.createdAt))},\"$safeTitle\",${e.category},-${"%.2f".format(Locale.US, e.amountZar)}")
        }
        file.writeText(sb.toString())
        return file
    }
}
