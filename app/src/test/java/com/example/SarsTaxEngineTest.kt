package com.example

import com.example.domain.tax.SarsTaxEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SarsTaxEngineTest {

    @Test
    fun sbcTax_belowThresholdOrLoss_isZero() {
        val loss = SarsTaxEngine.calculateSbcTax(-1200.0)
        assertEquals(0.0, loss.taxToPay, 0.01)
        assertEquals(0.0, loss.taxableProfit, 0.01)
        assertEquals("0%", loss.rateApplied)

        val tier1 = SarsTaxEngine.calculateSbcTax(95_750.0)
        assertEquals(0.0, tier1.taxToPay, 0.01)
    }

    @Test
    fun sbcTax_tier2_calculatesSevenPercentAboveThreshold() {
        val result = SarsTaxEngine.calculateSbcTax(195_750.0)
        assertEquals(7_000.0, result.taxToPay, 0.01)
        assertEquals("7%", result.rateApplied)
        assertEquals(188_750.0, result.netAfterTax, 0.01)
    }

    @Test
    fun sbcTax_tier3_calculatesBasePlus21Percent() {
        val result = SarsTaxEngine.calculateSbcTax(465_000.0)
        val expected = 18_848.0 + (100_000.0 * 0.21)
        assertEquals(expected, result.taxToPay, 0.01)
        assertEquals("21%", result.rateApplied)
    }

    @Test
    fun sbcTax_tier4_calculatesBasePlus27Percent() {
        val result = SarsTaxEngine.calculateSbcTax(650_000.0)
        val expected = 57_698.0 + (100_000.0 * 0.27)
        assertEquals(expected, result.taxToPay, 0.01)
        assertEquals("27%", result.rateApplied)
    }

    @Test
    fun turnoverTax_respectsAnnualBrackets() {
        val exempt = SarsTaxEngine.calculateTurnoverTax(20_000.0) // R240k/yr
        assertEquals(0.0, exempt.annualTax, 0.01)

        val band2 = SarsTaxEngine.calculateTurnoverTax(35_000.0) // R420k/yr
        assertEquals((420_000.0 - 335_000.0) * 0.01, band2.annualTax, 0.01)
        assertTrue(band2.bracketLabel.contains("1%"))
    }
}
