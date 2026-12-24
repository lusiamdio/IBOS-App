package com.example

import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyAndCartTest {

    @Test
    fun convertFromZar_appliesExactNgnRate() {
        val ngn = CurrencyUtils.convertFromZar(100.0, CurrencyCode.NGN)
        assertEquals(8500.0, ngn, 0.001)
    }

    @Test
    fun cartSubtotal_sumsItemsAndCustomAmount() {
        val cart = mapOf("sku_bread" to 2, "sku_kota" to 3)
        val prices = mapOf("sku_bread" to 18.0, "sku_kota" to 35.0)
        val subtotal = CurrencyUtils.calculateCartSubtotalZar(cart, prices, customAmountZar = 20.0)
        assertEquals(161.0, subtotal, 0.001)
        assertEquals(6, CurrencyUtils.calculateCartUnitCount(cart, customAmountZar = 20.0))
    }

    @Test
    fun operatorCode_matchesExpectedFormat() {
        val code = CurrencyUtils.generateOperatorCode(123456L)
        assertTrue(code.matches(Regex("^OP-\\d{5}$")))
    }
}
