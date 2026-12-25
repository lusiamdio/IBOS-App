package com.example.ui.screens.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DebtorEntity
import com.example.data.local.ProfileEntity
import com.example.domain.model.StaticCatalogData
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import com.example.ui.components.AmberTag
import com.example.ui.components.AnimatedMetricText
import com.example.ui.components.CashflowRatioBar
import com.example.ui.components.DebtorsBookModal
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.IbosHeroCard
import com.example.ui.components.LogExpenseModal
import com.example.ui.components.QrCodeImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedToggle
import com.example.ui.components.pressableCard
import com.example.ui.theme.AmberBg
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
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.Rose
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseDarkText
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle
import com.example.ui.viewmodel.IbosDashboardMetrics

@Composable
fun DashboardScreen(
    profile: ProfileEntity?,
    metrics: IbosDashboardMetrics,
    debtors: List<DebtorEntity>,
    onNavigateTerminal: () -> Unit,
    onNavigateStock: () -> Unit,
    onNavigateLedgerTax: () -> Unit,
    onNavigateCompliance: () -> Unit,
    onNavigateCapital: () -> Unit,
    onNavigateAssistant: () -> Unit,
    onNavigateTools: () -> Unit,
    onLogExpense: (title: String, category: String, amountZar: Double, notes: String) -> Unit,
    onAddDebtor: (name: String, phone: String, amountZar: Double, note: String) -> Unit,
    onSettleDebtor: (debtorId: String) -> Unit
) {
    var modeIdx by remember { mutableIntStateOf(0) } // 0 = Overview, 1 = Analytics
    var showExpenseModal by remember { mutableStateOf(false) }
    var showDebtorsModal by remember { mutableStateOf(false) }

    val storeName = profile?.businessName ?: "IBOS Merchant Store"
    val opCode = profile?.operatorCode ?: "OP-44102"
    val region = profile?.region ?: "Soweto"

    if (showExpenseModal) {
        LogExpenseModal(
            onDismiss = { showExpenseModal = false },
            onSave = onLogExpense
        )
    }

    if (showDebtorsModal) {
        DebtorsBookModal(
            debtors = debtors,
            onDismiss = { showDebtorsModal = false },
            onAddDebtor = onAddDebtor,
            onMarkSettled = onSettleDebtor
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MERCHANT COMMAND",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MutedText
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = storeName,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = JetBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = opCode,
                                style = monoNumericStyle(11f, FontWeight.SemiBold),
                                color = MutedText
                            )
                            Text("·", color = MutedText)
                            Text(
                                text = region,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                    }
                    EmeraldTag("Verified")
                }

                SegmentedToggle(
                    options = listOf("Overview", "Analytics"),
                    selectedIndex = modeIdx,
                    onSelect = { modeIdx = it },
                    modifier = Modifier.testTag("dashboard_mode_toggle")
                )
            }
        }

        // Hero Dark Card
        item {
            IbosHeroCard(padding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cumulative Net Operating Margin",
                        style = MaterialTheme.typography.labelLarge,
                        color = SubtleText,
                        modifier = Modifier.weight(1f)
                    )
                    EmeraldTag("SARS SBC Verified", darkSurface = true)
                }

                Spacer(Modifier.height(10.dp))

                AnimatedMetricText(
                    text = CurrencyUtils.formatMoney(metrics.netOperatingMarginZar, CurrencyCode.ZAR),
                    style = monoNumericStyle(32f, FontWeight.Bold, -0.9f),
                    color = SurfaceWhite
                )

                Spacer(Modifier.height(10.dp))
                CashflowRatioBar(
                    inflow = metrics.totalRevenueZar,
                    outflow = metrics.totalExpensesZar
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = BorderObsidian)
                Spacer(Modifier.height(12.dp))

                // Inline metrics row: Inflows | Outflows | Tax To Pay (DIRECTLY next to Outflows)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Inflows", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                        Spacer(Modifier.height(2.dp))
                        AnimatedMetricText(
                            text = CurrencyUtils.formatMoney(metrics.totalRevenueZar, CurrencyCode.ZAR, showSign = true),
                            style = monoNumericStyle(12f, FontWeight.SemiBold, -0.2f),
                            color = EmeraldDarkText
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Outflows", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                        Spacer(Modifier.height(2.dp))
                        AnimatedMetricText(
                            text = "-${CurrencyUtils.formatMoney(metrics.totalExpensesZar, CurrencyCode.ZAR)}",
                            style = monoNumericStyle(12f, FontWeight.SemiBold, -0.2f),
                            color = RoseDarkText
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onNavigateLedgerTax)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("dashboard_tax_to_pay_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Tax To Pay", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                            AmberTag("SARS SME", darkSurface = true)
                        }
                        Spacer(Modifier.height(2.dp))
                        AnimatedMetricText(
                            text = CurrencyUtils.formatMoney(metrics.taxResult.taxToPay, CurrencyCode.ZAR),
                            style = monoNumericStyle(12f, FontWeight.Bold, -0.2f),
                            color = AmberGold
                        )
                    }
                }

                // Analytics expanded breakdown
                AnimatedVisibility(
                    visible = modeIdx == 1,
                    enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
                ) {
                    Column {
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = BorderObsidian)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Post-Tax Margin", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                                Text(
                                    CurrencyUtils.formatMoney(metrics.taxResult.netAfterTax, CurrencyCode.ZAR),
                                    style = monoNumericStyle(12f, FontWeight.Bold),
                                    color = SurfaceWhite
                                )
                            }
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text("Tax Bracket", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                                Text(
                                    "Sec 12E (${metrics.taxResult.rateApplied})",
                                    style = monoNumericStyle(12f, FontWeight.Bold),
                                    color = AmberGold
                                )
                            }
                            Column(modifier = Modifier.weight(0.8f)) {
                                Text("Margin %", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                                Text(
                                    "${"%.1f".format(metrics.operatingMarginPct)}%",
                                    style = monoNumericStyle(12f, FontWeight.Bold),
                                    color = EmeraldDarkText
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Verified Digital Pass sub-card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF09090B),
                    border = BorderStroke(1.dp, BorderObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateCompliance)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QrCodeImage(
                            payload = "IBOS_MERCHANT_${opCode}_VERIFIED",
                            sizeDp = 64.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = EmeraldDarkText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "Verified Digital Pass",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SurfaceWhite
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                opCode,
                                style = monoNumericStyle(12f, FontWeight.SemiBold),
                                color = AmberGold
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Inspect credentials",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SubtleText
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = SubtleText,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2x2 Operational Action Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(eyebrow = "Quick Actions", title = "Daily Operations")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Record Sale",
                        subtitle = "Instant POS checkout",
                        icon = Icons.Default.PointOfSale,
                        tint = Emerald,
                        badgeBg = EmeraldBg,
                        modifier = Modifier.weight(1f).testTag("action_record_sale"),
                        onClick = onNavigateTerminal
                    )
                    QuickActionTile(
                        title = "Log Outflow",
                        subtitle = "Expense or restock",
                        icon = Icons.Default.ReceiptLong,
                        tint = Rose,
                        badgeBg = RoseBg,
                        modifier = Modifier.weight(1f).testTag("action_log_outflow"),
                        onClick = { showExpenseModal = true }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Customer Credit",
                        subtitle = "Owing: ${CurrencyUtils.formatMoney(metrics.totalDebtorsZar, CurrencyCode.ZAR)}",
                        icon = Icons.Default.AccountBalanceWallet,
                        tint = Obsidian,
                        badgeBg = MutedSurface,
                        modifier = Modifier.weight(1f).testTag("action_customer_credit"),
                        onClick = { showDebtorsModal = true }
                    )
                    QuickActionTile(
                        title = "Inventory Catalog",
                        subtitle = "${metrics.lowStockCount} low stock alert(s)",
                        icon = Icons.Default.Inventory2,
                        tint = Obsidian,
                        badgeBg = MutedSurface,
                        modifier = Modifier.weight(1f).testTag("action_inventory_catalog"),
                        onClick = onNavigateStock
                    )
                }
            }
        }

        // Voice Assistant + Business Tools Strips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Obsidian,
                    border = BorderStroke(1.dp, BorderObsidian),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .weight(1.3f)
                        .pressableCard(onClick = onNavigateAssistant, cornerRadius = 16.dp)
                        .testTag("open_assistant_strip")
                ) {
                    Box(
                        modifier = Modifier.drawWithCache {
                            val bg = Brush.linearGradient(
                                colors = listOf(ObsidianElevated, ObsidianDeep),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                            val glow = Brush.radialGradient(
                                colors = listOf(AmberGold.copy(alpha = 0.14f), Color.Transparent),
                                center = Offset(size.width * 0.15f, size.height * 0.5f),
                                radius = size.minDimension * 1.1f
                            )
                            onDrawBehind {
                                drawRect(bg)
                                drawRect(glow)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(AmberGold.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Voice Desk", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SurfaceWhite)
                                Text("13 languages · Intel", style = MaterialTheme.typography.labelSmall, color = SubtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderHairline),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .weight(0.95f)
                        .pressableCard(onClick = onNavigateTools, cornerRadius = 16.dp)
                        .testTag("open_tools_strip")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MutedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = Obsidian, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tools", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = JetBlack)
                            Text("5 modules", style = MaterialTheme.typography.labelSmall, color = MutedText, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Local Commodity & Supplier Intelligence
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    eyebrow = "Market Pulse",
                    title = "Commodity & Supplier Intel",
                    trailing = "7-day trend"
                )
                IbosCard(padding = 16.dp) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Text("COMMODITY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MutedText, modifier = Modifier.weight(1.55f))
                        Text("WHOLESALE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MutedText, modifier = Modifier.weight(1f))
                        Text("RETAIL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MutedText, modifier = Modifier.weight(0.85f))
                        Text("7D", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MutedText, modifier = Modifier.weight(0.95f))
                    }
                    HorizontalDivider(color = BorderHairline)
                    StaticCatalogData.commodities.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                item.name,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = JetBlack,
                                modifier = Modifier.weight(1.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "R${"%.2f".format(item.avgWholesaleZar)}",
                                style = monoNumericStyle(11f, FontWeight.Medium),
                                color = MutedText,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "R${"%.2f".format(item.recommendedRetailZar)}",
                                style = monoNumericStyle(11f, FontWeight.Bold),
                                color = JetBlack,
                                modifier = Modifier.weight(0.85f)
                            )
                            Box(modifier = Modifier.weight(0.95f), contentAlignment = Alignment.CenterStart) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (item.isUp) EmeraldBg else RoseBg)
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.isUp) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                        contentDescription = null,
                                        tint = if (item.isUp) Emerald else Rose,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        item.trend7d,
                                        style = monoNumericStyle(10f, FontWeight.Bold),
                                        color = if (item.isUp) Emerald else Rose
                                    )
                                }
                            }
                        }
                        if (idx < StaticCatalogData.commodities.lastIndex) {
                            HorizontalDivider(color = BorderHairline)
                        }
                    }
                }
            }
        }

        // Two Summary Cards: Working Capital & Stock Warnings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IbosCard(
                    padding = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .pressableCard(onClick = onNavigateCapital, cornerRadius = 16.dp)
                        .testTag("dashboard_working_capital_card")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CreditScore, contentDescription = null, tint = Emerald, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Working Capital", style = MaterialTheme.typography.labelLarge, color = JetBlack)
                    Spacer(Modifier.height(2.dp))
                    Text("R 15,000.00", style = monoNumericStyle(15f, FontWeight.Bold), color = Emerald)
                    Text("Pre-qualified line", style = MaterialTheme.typography.labelSmall, color = MutedText)
                }

                IbosCard(
                    padding = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .pressableCard(onClick = onNavigateStock, cornerRadius = 16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (metrics.lowStockCount > 0) AmberBg else EmeraldBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (metrics.lowStockCount > 0) AmberGold else Emerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Stock Warnings", style = MaterialTheme.typography.labelLarge, color = JetBlack)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${metrics.lowStockCount} Low SKU${if (metrics.lowStockCount == 1) "" else "s"}",
                        style = monoNumericStyle(15f, FontWeight.Bold),
                        color = if (metrics.lowStockCount > 0) Rose else Emerald
                    )
                    Text("Tap to reorder", style = MaterialTheme.typography.labelSmall, color = MutedText)
                }
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    badgeBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.pressableCard(onClick = onClick, cornerRadius = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderHairline),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MutedText.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = JetBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
