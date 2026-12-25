package com.example.ui.screens.ledger

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.ExpenseEntity
import com.example.data.local.LoanEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.SaleEntity
import com.example.data.local.StokvelContributionEntity
import com.example.domain.model.StaticCatalogData
import com.example.domain.model.TrustScoreSummary
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import com.example.ui.components.AmberTag
import com.example.ui.components.AnimatedMetricText
import com.example.ui.components.CashflowRatioBar
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.IbosHeroCard
import com.example.ui.components.LogExpenseModal
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderObsidian
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.Rose
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseDarkText
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle
import com.example.ui.viewmodel.IbosDashboardMetrics
import com.example.util.ShareIntents
import com.example.util.TaxExportGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LedgerScreen(
    profile: ProfileEntity?,
    metrics: IbosDashboardMetrics,
    trustSummary: TrustScoreSummary,
    sales: List<SaleEntity>,
    expenses: List<ExpenseEntity>,
    loans: List<LoanEntity>,
    stokvelContributions: List<StokvelContributionEntity>,
    openTaxModalInitially: Boolean = false,
    onConsumeTaxModalFlag: () -> Unit = {},
    onNavigateCapital: () -> Unit,
    onLogExpense: (title: String, category: String, amountZar: Double, notes: String) -> Unit,
    onContributeStokvel: () -> Unit
) {
    val context = LocalContext.current
    var showTaxModal by remember { mutableStateOf(false) }
    var showExpenseModal by remember { mutableStateOf(false) }
    var showRosterModal by remember { mutableStateOf(false) }

    LaunchedEffect(openTaxModalInitially) {
        if (openTaxModalInitially) {
            showTaxModal = true
            onConsumeTaxModalFlag()
        }
    }

    if (showExpenseModal) {
        LogExpenseModal(
            onDismiss = { showExpenseModal = false },
            onSave = onLogExpense
        )
    }

    if (showTaxModal) {
        Dialog(onDismissRequest = { showTaxModal = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SARS SME Tax Schedule", style = MaterialTheme.typography.titleLarge, color = JetBlack)
                        IconButton(onClick = { showTaxModal = false }) { Icon(Icons.Default.Close, contentDescription = "Close") }
                    }
                    Spacer(Modifier.height(10.dp))
                    IbosHeroCard(padding = 16.dp) {
                        AmberTag("Section 12E SBC Calculation", darkSurface = true)
                        Spacer(Modifier.height(8.dp))
                        TaxRow("Taxable Profit", CurrencyUtils.formatMoney(metrics.taxResult.taxableProfit, CurrencyCode.ZAR))
                        TaxRow("Bracket", metrics.taxResult.bracketName, AmberGold)
                        TaxRow("Rate Applied", metrics.taxResult.rateApplied)
                        HorizontalDivider(color = BorderObsidian, modifier = Modifier.padding(vertical = 8.dp))
                        TaxRow("Estimated Tax To Pay", CurrencyUtils.formatMoney(metrics.taxResult.taxToPay, CurrencyCode.ZAR), AmberGold)
                        TaxRow("Post-Tax Margin", CurrencyUtils.formatMoney(metrics.taxResult.netAfterTax, CurrencyCode.ZAR), EmeraldDarkText)
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            profile?.let {
                                val file = TaxExportGenerator.generateSarsPdf(
                                    context, it, metrics.totalRevenueZar, metrics.totalExpensesZar, metrics.taxResult
                                )
                                ShareIntents.shareFile(context, file, "application/pdf", "Share SARS Tax PDF Statement")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("PDF Statement")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            profile?.let {
                                val file = TaxExportGenerator.generateLedgerCsv(context, it, sales, expenses)
                                ShareIntents.shareFile(context, file, "text/csv", "Share CSV Ledger")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_csv_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("CSV Ledger")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Estimates only for planning — confirm final filings with a registered tax practitioner or SARS.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText
                    )
                }
            }
        }
    }

    if (showRosterModal) {
        Dialog(onDismissRequest = { showRosterModal = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Stokvel Roster & History", style = MaterialTheme.typography.titleLarge, color = JetBlack)
                            Text("Gauteng Traders Circle #4", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                        IconButton(onClick = { showRosterModal = false }) { Icon(Icons.Default.Close, contentDescription = "Close") }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (stokvelContributions.isNotEmpty()) {
                        Text("Your Contributions", style = MaterialTheme.typography.labelLarge, color = JetBlack)
                        Spacer(Modifier.height(6.dp))
                        stokvelContributions.forEach { c ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(c.cycleMonth, style = MaterialTheme.typography.bodySmall, color = JetBlack)
                                Text(CurrencyUtils.formatMoney(c.amountZar, CurrencyCode.ZAR), style = monoNumericStyle(12f, FontWeight.Bold), color = Emerald)
                            }
                        }
                        HorizontalDivider(color = BorderHairline, modifier = Modifier.padding(vertical = 10.dp))
                    }
                    Text("Circle Members (12)", style = MaterialTheme.typography.labelLarge, color = JetBlack)
                    Spacer(Modifier.height(6.dp))
                    StaticCatalogData.stokvelRoster.forEach { (member, status) ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(member, style = MaterialTheme.typography.bodySmall, color = JetBlack)
                            if (status.startsWith("Paid")) EmeraldTag(status) else AmberTag(status)
                        }
                        HorizontalDivider(color = BorderHairline)
                    }
                }
            }
        }
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // Header actions
        item {
            Column {
                Text(
                    text = "FINANCIALS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MutedText
                )
                Text(
                    "Treasury & Ledger",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = JetBlack
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showTaxModal = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("ledger_export_statement")
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Statement", maxLines = 1)
                }
                Button(
                    onClick = { showExpenseModal = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("ledger_log_outflow")
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Log Outflow", maxLines = 1)
                }
            }
        }

        // Hero Dark Card — Cumulative Net Operating Margin with Tax To Pay NEXT TO Outflows
        item {
            IbosHeroCard(padding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cumulative Net Operating Margin", style = MaterialTheme.typography.labelLarge, color = SubtleText, modifier = Modifier.weight(1f))
                    EmeraldTag("SARS SBC Estimate", darkSurface = true)
                }
                Spacer(Modifier.height(8.dp))
                AnimatedMetricText(
                    text = CurrencyUtils.formatMoney(metrics.netOperatingMarginZar, CurrencyCode.ZAR),
                    style = monoNumericStyle(32f, FontWeight.Bold, -0.9f),
                    color = SurfaceWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Post-Tax: ${CurrencyUtils.formatMoney(metrics.taxResult.netAfterTax, CurrencyCode.ZAR)} · ${metrics.taxResult.bracketName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleText
                )
                Spacer(Modifier.height(10.dp))
                CashflowRatioBar(inflow = metrics.totalRevenueZar, outflow = metrics.totalExpensesZar)
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = BorderObsidian)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Inflows", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                        Text(
                            CurrencyUtils.formatMoney(metrics.totalRevenueZar, CurrencyCode.ZAR, showSign = true),
                            style = monoNumericStyle(12f, FontWeight.SemiBold),
                            color = EmeraldDarkText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Outflows", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                        Text(
                            "-${CurrencyUtils.formatMoney(metrics.totalExpensesZar, CurrencyCode.ZAR)}",
                            style = monoNumericStyle(12f, FontWeight.SemiBold),
                            color = RoseDarkText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showTaxModal = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("ledger_tax_to_pay_chip")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Tax To Pay", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                            AmberTag("SARS SME", darkSurface = true)
                        }
                        Text(
                            CurrencyUtils.formatMoney(metrics.taxResult.taxToPay, CurrencyCode.ZAR),
                            style = monoNumericStyle(12f, FontWeight.Bold),
                            color = AmberGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // FinTech Credit Standing
        item {
            IbosCard(
                padding = 16.dp,
                modifier = Modifier.clickable(onClick = onNavigateCapital)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Credit Readiness Score", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                    Text("${trustSummary.creditScore} / 850", style = monoNumericStyle(15f, FontWeight.Bold), color = Emerald)
                }
                Spacer(Modifier.height(8.dp))
                val animatedScore by animateFloatAsState(
                    targetValue = (trustSummary.creditScore.toFloat() / 850f).coerceIn(0f, 1f),
                    animationSpec = tween(700, easing = FastOutSlowInEasing),
                    label = "credit_score_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedScore },
                    color = Emerald,
                    trackColor = MutedSurface,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Indicative Limit · ${trustSummary.standingLabel}", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        val limitLabel = if (trustSummary.preApprovedLimitZar > 0.0) {
                            CurrencyUtils.formatMoney(trustSummary.preApprovedLimitZar, CurrencyCode.ZAR)
                        } else {
                            "Log sales to unlock"
                        }
                        Text(limitLabel, style = monoNumericStyle(16f, FontWeight.Bold), color = JetBlack)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onNavigateCapital,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian)
                    ) {
                        Text("Apply")
                    }
                }
            }
        }

        // Active Loan Applications Ledger
        if (loans.isNotEmpty()) {
            item {
                IbosCard(padding = 16.dp) {
                    Text("Active Loan Applications", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                    Spacer(Modifier.height(8.dp))
                    loans.forEach { loan ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${loan.loanId} · ${loan.purpose}", style = MaterialTheme.typography.titleSmall, color = JetBlack)
                                Text(
                                    "${CurrencyUtils.formatMoney(loan.amountZar)} · ${loan.durationDays} days · ${dateFmt.format(Date(loan.createdAt))}",
                                    style = monoNumericStyle(11f, FontWeight.Medium),
                                    color = MutedText
                                )
                            }
                            AmberTag(loan.status.replace('_', ' '))
                        }
                        HorizontalDivider(color = BorderHairline)
                    }
                }
            }
        }

        // Rotational Savings Circle (Stokvel) — EXACT button ordering!
        item {
            IbosCard(padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = Obsidian, modifier = Modifier.size(20.dp))
                    Text("Rotational Savings Circle (Stokvel)", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                }
                Spacer(Modifier.height(8.dp))
                Text("Gauteng Traders Circle #4", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = JetBlack)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("12 Members · Next Payout Oct 30", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    Text("R 15,000.00", style = monoNumericStyle(14f, FontWeight.Bold), color = Emerald)
                }
                Spacer(Modifier.height(4.dp))
                Text("Pool Volume · ${stokvelContributions.size} contribution(s) logged", style = MaterialTheme.typography.labelSmall, color = MutedText)

                Spacer(Modifier.height(14.dp))

                // 1. Secondary Outlined Button FIRST
                OutlinedButton(
                    onClick = { showRosterModal = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("stokvel_view_roster_button")
                ) {
                    Text("View Roster & History")
                }

                Spacer(Modifier.height(8.dp))

                // 2. Primary Dark Button DIRECTLY UNDER "View Roster & History"
                Button(
                    onClick = onContributeStokvel,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("stokvel_contribute_button")
                ) {
                    Text("Contribute R 1,250", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Recent Ledger Activity
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(eyebrow = "Audit Trail", title = "Recent Ledger Activity")
                IbosCard(padding = 16.dp) {
                    val merged = (sales.map { Triple(it.createdAt, "POS Sale (${it.paymentMethod})", it.totalZar) } +
                        expenses.map { Triple(it.createdAt, it.title, -it.amountZar) })
                        .sortedByDescending { it.first }
                        .take(8)
                    if (merged.isEmpty()) {
                        Text("No ledger entries yet.", color = MutedText, style = MaterialTheme.typography.bodySmall)
                    } else {
                        merged.forEachIndexed { idx, (ts, label, amt) ->
                            val isInflow = amt >= 0
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isInflow) EmeraldBg else RoseBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isInflow) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                        contentDescription = if (isInflow) "Inflow" else "Outflow",
                                        tint = if (isInflow) Emerald else Rose,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = JetBlack, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(dateFmt.format(Date(ts)), style = MaterialTheme.typography.labelSmall, color = MutedText)
                                }
                                Text(
                                    CurrencyUtils.formatMoney(amt, CurrencyCode.ZAR, showSign = amt > 0),
                                    style = monoNumericStyle(13f, FontWeight.Bold),
                                    color = if (isInflow) Emerald else Rose
                                )
                            }
                            if (idx < merged.lastIndex) {
                                HorizontalDivider(color = BorderHairline)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
private fun TaxRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = SurfaceWhite) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SubtleText)
        Text(value, style = monoNumericStyle(12f, FontWeight.SemiBold), color = valueColor)
    }
}
