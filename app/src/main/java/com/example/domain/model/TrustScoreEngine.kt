package com.example.domain.model

data class TrustEndorsement(
    val title: String,
    val subtitle: String,
    val badge: String
)

data class TrustScoreSummary(
    val communityTrustScore: Int,
    val creditScore: Int,
    val standingLabel: String,
    val preApprovedLimitZar: Double,
    val endorsements: List<TrustEndorsement>,
    val complianceCompleted: Int,
    val complianceTotal: Int
) {
    val complianceProgress: Float
        get() = if (complianceTotal <= 0) 0f else (complianceCompleted.toFloat() / complianceTotal.toFloat()).coerceIn(0f, 1f)
    val compliancePercent: Int
        get() = (complianceProgress * 100f).toInt()
}

/**
 * Computes transparent, deterministic merchant trust & credit readiness scores
 * directly from real ledger, inventory, debtor, stokvel, and compliance records.
 */
object TrustScoreEngine {
    fun calculate(
        salesCount: Int,
        totalRevenueZar: Double,
        expenseCount: Int,
        inventoryCount: Int,
        settledDebtorsCount: Int,
        totalDebtorsCount: Int,
        stokvelContributionCount: Int,
        complianceCompleted: Int,
        complianceTotal: Int
    ): TrustScoreSummary {
        var trust = 0
        // Sales activity & revenue (up to 30 pts)
        trust += (salesCount * 3).coerceAtMost(15)
        trust += when {
            totalRevenueZar >= 10_000.0 -> 15
            totalRevenueZar >= 2_500.0 -> 10
            totalRevenueZar >= 500.0 -> 5
            totalRevenueZar > 0.0 -> 2
            else -> 0
        }
        // Expense bookkeeping discipline (up to 15 pts)
        trust += (expenseCount * 3).coerceAtMost(15)
        // Inventory tracking (up to 15 pts)
        trust += (inventoryCount * 3).coerceAtMost(15)
        // Debtor settlement ratio (up to 10 pts)
        if (totalDebtorsCount > 0) {
            trust += ((settledDebtorsCount.toDouble() / totalDebtorsCount.toDouble()) * 10.0).toInt()
        }
        // Stokvel participation (up to 15 pts)
        trust += (stokvelContributionCount * 5).coerceAtMost(15)
        // Compliance checkpoints (up to 15 pts)
        if (complianceTotal > 0) {
            trust += ((complianceCompleted.toDouble() / complianceTotal.toDouble()) * 15.0).toInt()
        }

        val boundedTrust = trust.coerceIn(0, 100)
        // Map 0..100 trust score smoothly onto a 300..850 credit readiness scale
        val creditScore = (300 + (boundedTrust * 5.5)).toInt().coerceIn(300, 850)

        val standing = when {
            boundedTrust >= 75 -> "Strong Standing"
            boundedTrust >= 45 -> "Growing Standing"
            boundedTrust >= 15 -> "Building History"
            else -> "New Merchant"
        }

        // Indicative working capital estimate only (0 until sales history exists)
        val indicativeLimit = when {
            salesCount < 1 || totalRevenueZar <= 0.0 -> 0.0
            boundedTrust >= 75 -> (totalRevenueZar * 1.25).coerceIn(2_500.0, 25_000.0)
            boundedTrust >= 45 -> (totalRevenueZar * 0.85).coerceIn(1_500.0, 15_000.0)
            else -> (totalRevenueZar * 0.50).coerceIn(500.0, 5_000.0)
        }
        val roundedLimit = ((indicativeLimit / 250.0).toInt() * 250).toDouble()

        val endorsements = buildList {
            if (salesCount > 0) {
                add(
                    TrustEndorsement(
                        title = "Verified POS Sales Ledger",
                        subtitle = "$salesCount sale(s) recorded locally",
                        badge = "Active"
                    )
                )
            }
            if (stokvelContributionCount > 0) {
                add(
                    TrustEndorsement(
                        title = "Rotational Savings Member",
                        subtitle = "$stokvelContributionCount contribution(s) logged",
                        badge = "Logged"
                    )
                )
            }
            if (complianceCompleted > 0) {
                add(
                    TrustEndorsement(
                        title = "Formalization Checkpoints",
                        subtitle = "$complianceCompleted of $complianceTotal milestones checked",
                        badge = "Self-Reported"
                    )
                )
            }
            if (settledDebtorsCount > 0) {
                add(
                    TrustEndorsement(
                        title = "Credit Collection History",
                        subtitle = "$settledDebtorsCount customer tab(s) settled",
                        badge = "Verified"
                    )
                )
            }
        }

        return TrustScoreSummary(
            communityTrustScore = boundedTrust,
            creditScore = creditScore,
            standingLabel = standing,
            preApprovedLimitZar = roundedLimit,
            endorsements = endorsements,
            complianceCompleted = complianceCompleted,
            complianceTotal = complianceTotal
        )
    }
}
