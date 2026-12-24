package com.example.domain.tax

import kotlin.math.max

data class SarsSbcTaxResult(
    val taxableProfit: Double,
    val taxToPay: Double,
    val bracketName: String,
    val rateApplied: String,
    val netAfterTax: Double
)

data class SarsTurnoverTaxResult(
    val annualTurnover: Double,
    val annualTax: Double,
    val monthlyTaxEstimate: Double,
    val bracketLabel: String
)

/**
 * South African Revenue Service (SARS) tax helpers.
 * - SBC Section 12E: Used across Overview Dashboard and Treasury Ledger.
 * - Micro-Business Turnover Tax: Used in Guided Onboarding Step 2.
 */
object SarsTaxEngine {

    /**
     * SARS Small Business Corporation (SBC) Section 12E progressive brackets:
     * - <= R95,750: 0%
     * - <= R365,000: 7% of amount above R95,750
     * - <= R550,000: R18,848 + 21% of amount above R365,000
     * - > R550,000: R57,698 + 27% of amount above R550,000
     */
    fun calculateSbcTax(netOperatingMargin: Double): SarsSbcTaxResult {
        val taxableProfit = max(0.0, netOperatingMargin)
        val (tax, bracket, rate) = when {
            taxableProfit <= 95_750.0 -> Triple(
                0.0,
                "Tier 1: Tax-Free Threshold (≤ R95,750)",
                "0%"
            )
            taxableProfit <= 365_000.0 -> Triple(
                (taxableProfit - 95_750.0) * 0.07,
                "Tier 2: 7% above R95,750",
                "7%"
            )
            taxableProfit <= 550_000.0 -> Triple(
                18_848.0 + (taxableProfit - 365_000.0) * 0.21,
                "Tier 3: R18,848 + 21% above R365,000",
                "21%"
            )
            else -> Triple(
                57_698.0 + (taxableProfit - 550_000.0) * 0.27,
                "Tier 4: R57,698 + 27% above R550,000",
                "27%"
            )
        }
        val roundedTax = kotlin.math.round(tax * 100.0) / 100.0
        val netAfterTax = netOperatingMargin - roundedTax
        return SarsSbcTaxResult(
            taxableProfit = taxableProfit,
            taxToPay = roundedTax,
            bracketName = bracket,
            rateApplied = rate,
            netAfterTax = netAfterTax
        )
    }

    /**
     * SARS Micro-Business Turnover Tax brackets:
     * - <= R335,000/yr: 0%
     * - <= R500,000/yr: 1% above R335,000
     * - <= R750,000/yr: R1,650 + 2% above R500,000
     * - > R750,000/yr: R6,650 + 3% above R750,000
     */
    fun calculateTurnoverTax(monthlyTurnoverZar: Double): SarsTurnoverTaxResult {
        val annual = max(0.0, monthlyTurnoverZar) * 12.0
        val (annualTax, label) = when {
            annual <= 335_000.0 -> 0.0 to "0% Exempt (≤ R335,000/yr)"
            annual <= 500_000.0 -> (annual - 335_000.0) * 0.01 to "1% above R335,000/yr"
            annual <= 750_000.0 -> (1_650.0 + (annual - 500_000.0) * 0.02) to "R1,650 + 2% above R500k/yr"
            else -> (6_650.0 + (annual - 750_000.0) * 0.03) to "R6,650 + 3% above R750k/yr"
        }
        val roundedAnnual = kotlin.math.round(annualTax * 100.0) / 100.0
        return SarsTurnoverTaxResult(
            annualTurnover = annual,
            annualTax = roundedAnnual,
            monthlyTaxEstimate = kotlin.math.round((roundedAnnual / 12.0) * 100.0) / 100.0,
            bracketLabel = label
        )
    }
}
