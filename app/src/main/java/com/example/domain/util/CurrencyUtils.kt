package com.example.domain.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

enum class CurrencyCode(val symbol: String, val label: String, val rateFromZar: Double) {
    ZAR("R", "ZAR (R)", 1.0),
    NGN("₦", "NGN (₦)", 85.0)
}

object CurrencyUtils {
    const val ZAR_TO_NGN_RATE = 85.0

    fun convertFromZar(amountZar: Double, target: CurrencyCode): Double =
        amountZar * target.rateFromZar

    fun formatMoney(amountZar: Double, currency: CurrencyCode = CurrencyCode.ZAR, showSign: Boolean = false): String {
        val converted = convertFromZar(amountZar, currency)
        val absVal = kotlin.math.abs(converted)
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val formatted = nf.format(absVal)
        val sign = when {
            converted < 0 -> "-"
            showSign && converted > 0 -> "+"
            else -> ""
        }
        return if (currency == CurrencyCode.ZAR) {
            "${sign}R $formatted"
        } else {
            "${sign}₦$formatted"
        }
    }

    fun calculateCartSubtotalZar(cartQuantities: Map<String, Int>, unitPricesZar: Map<String, Double>, customAmountZar: Double = 0.0): Double {
        val itemsTotal = cartQuantities.entries.sumOf { (skuId, qty) ->
            val price = unitPricesZar[skuId] ?: 0.0
            price * qty.coerceAtLeast(0)
        }
        return ((itemsTotal + customAmountZar.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0
    }

    fun calculateCartUnitCount(cartQuantities: Map<String, Int>, customAmountZar: Double = 0.0): Int {
        val count = cartQuantities.values.sumOf { it.coerceAtLeast(0) }
        return if (customAmountZar > 0.0) count + 1 else count
    }

    fun generateOperatorCode(seed: Long = System.currentTimeMillis()): String {
        val num = ((kotlin.math.abs(seed) % 90000L) + 10000L).toInt()
        return "OP-$num"
    }
}
