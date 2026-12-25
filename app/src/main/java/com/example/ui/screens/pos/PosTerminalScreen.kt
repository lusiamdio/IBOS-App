package com.example.ui.screens.pos

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.InventoryEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.SaleEntity
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import com.example.ui.components.AmberTag
import com.example.ui.components.AnimatedMetricText
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosHeroCard
import com.example.ui.components.QrCodeImage
import com.example.ui.components.SegmentedToggle
import com.example.ui.components.ShareCatalogModal
import com.example.ui.components.pressableCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderObsidian
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle
import com.example.util.ShareIntents

@Composable
fun PosTerminalScreen(
    profile: ProfileEntity?,
    inventory: List<InventoryEntity>,
    cartQuantities: Map<String, Int>,
    customAmountZar: Double,
    currency: CurrencyCode,
    onCurrencyChange: (CurrencyCode) -> Unit,
    onAddToCart: (String) -> Unit,
    onDecrementFromCart: (String) -> Unit,
    onAddQuickDenomination: (Double) -> Unit,
    onSetCustomAmountZar: (Double) -> Unit,
    onClearCart: () -> Unit,
    onSettleSale: (method: String, onDone: (SaleEntity) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var showSettlementModal by remember { mutableStateOf(false) }
    var showQrPayStep by remember { mutableStateOf(false) }
    var showDraftReceipt by remember { mutableStateOf(false) }
    var settledSale by remember { mutableStateOf<SaleEntity?>(null) }
    var showShareCatalog by remember { mutableStateOf(false) }
    var customInput by remember { mutableStateOf("") }

    val unitPrices = remember(inventory) { inventory.associate { it.id to it.sellingPriceZar } }
    val totalZar = remember(cartQuantities, unitPrices, customAmountZar) {
        CurrencyUtils.calculateCartSubtotalZar(cartQuantities, unitPrices, customAmountZar)
    }
    val unitCount = remember(cartQuantities, customAmountZar) {
        CurrencyUtils.calculateCartUnitCount(cartQuantities, customAmountZar)
    }

    val quickAmountsZar = listOf(10.0, 20.0, 50.0, 100.0, 200.0)

    if (showShareCatalog) {
        ShareCatalogModal(
            businessName = profile?.businessName ?: "IBOS Merchant Store",
            defaultPhone = profile?.phone.orEmpty(),
            defaultEmail = profile?.email.orEmpty(),
            inventory = inventory,
            onDismiss = { showShareCatalog = false }
        )
    }

    if (showDraftReceipt) {
        Dialog(onDismissRequest = { showDraftReceipt = false }) {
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
                        Column {
                            Text("Draft Receipt", style = MaterialTheme.typography.titleLarge, color = JetBlack)
                            Text(profile?.businessName ?: "IBOS Store", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                        AmberTag("Verified Slip")
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = BorderHairline)
                    Spacer(Modifier.height(10.dp))
                    cartQuantities.forEach { (id, qty) ->
                        val item = inventory.firstOrNull { it.id == id }
                        if (item != null && qty > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${qty}× ${item.name}", style = MaterialTheme.typography.bodyMedium, color = JetBlack)
                                Text(
                                    CurrencyUtils.formatMoney(item.sellingPriceZar * qty, currency),
                                    style = monoNumericStyle(13f, FontWeight.SemiBold),
                                    color = JetBlack
                                )
                            }
                        }
                    }
                    if (customAmountZar > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Quick Amount", style = MaterialTheme.typography.bodyMedium, color = JetBlack)
                            Text(
                                CurrencyUtils.formatMoney(customAmountZar, currency),
                                style = monoNumericStyle(13f, FontWeight.SemiBold),
                                color = JetBlack
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = BorderHairline)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("VAT / POS Tax", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        Text("SME Exemption / 0% at POS", style = MaterialTheme.typography.labelSmall, color = Emerald)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Draft Total", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                        Text(
                            CurrencyUtils.formatMoney(totalZar, currency),
                            style = monoNumericStyle(18f, FontWeight.Bold),
                            color = JetBlack
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showDraftReceipt = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Close") }
                        Button(
                            onClick = {
                                showDraftReceipt = false
                                showSettlementModal = true
                            },
                            enabled = totalZar > 0.0,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                            modifier = Modifier.weight(1.3f).height(48.dp)
                        ) { Text("Proceed to Charge") }
                    }
                }
            }
        }
    }

    if (showSettlementModal) {
        Dialog(onDismissRequest = {
            showSettlementModal = false
            showQrPayStep = false
        }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (showQrPayStep) "Scan to Pay" else "Select Settlement Method",
                            style = MaterialTheme.typography.titleLarge,
                            color = JetBlack
                        )
                        IconButton(onClick = {
                            showSettlementModal = false
                            showQrPayStep = false
                        }) { Icon(Icons.Default.Close, contentDescription = "Close") }
                    }
                    Text(
                        CurrencyUtils.formatMoney(totalZar, currency),
                        style = monoNumericStyle(26f, FontWeight.Bold),
                        color = JetBlack
                    )
                    Spacer(Modifier.height(16.dp))

                    AnimatedContent(
                        targetState = showQrPayStep,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                                (fadeOut(tween(150)) + scaleOut(targetScale = 0.98f, animationSpec = tween(150)))
                        },
                        label = "settlement_step_transition"
                    ) { qrStep ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            if (qrStep) {
                                QrCodeImage(
                                    payload = "IBOS_PAY:${profile?.operatorCode ?: "OP-00000"}:${"%.2f".format(totalZar)}:$currency",
                                    sizeDp = 180.dp
                                )
                                Spacer(Modifier.height(12.dp))
                                Text("Customer scans with banking or wallet app", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                Spacer(Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        onSettleSale("QR") { sale ->
                                            showSettlementModal = false
                                            showQrPayStep = false
                                            customInput = ""
                                            settledSale = sale
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) { Text("Confirm QR Settlement") }
                            } else {
                                SettlementOptionRow("Cash Payment", Icons.Default.Payments) {
                                    onSettleSale("CASH") { sale ->
                                        showSettlementModal = false
                                        customInput = ""
                                        settledSale = sale
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                SettlementOptionRow("Card / Yoco / Speedpoint", Icons.Default.CreditCard) {
                                    onSettleSale("CARD") { sale ->
                                        showSettlementModal = false
                                        customInput = ""
                                        settledSale = sale
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                SettlementOptionRow("Scan to Pay (QR)", Icons.Default.QrCode2) {
                                    showQrPayStep = true
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    settledSale?.let { sale ->
        Dialog(onDismissRequest = { settledSale = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Emerald,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Transaction Settled", style = MaterialTheme.typography.titleLarge, color = JetBlack)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        CurrencyUtils.formatMoney(sale.totalZar, currency),
                        style = monoNumericStyle(28f, FontWeight.Bold),
                        color = Emerald
                    )
                    Spacer(Modifier.height(4.dp))
                    EmeraldTag("${sale.paymentMethod} · ${sale.itemCount} item(s)")
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            val receiptMsg = buildString {
                                appendLine("*${profile?.businessName ?: "IBOS Merchant"}* — Receipt")
                                appendLine("Ref: ${sale.id}")
                                appendLine("Method: ${sale.paymentMethod}")
                                appendLine("Items: ${sale.itemCount}")
                                appendLine("Total: ${CurrencyUtils.formatMoney(sale.totalZar, CurrencyCode.ZAR)}")
                                appendLine("VAT: SME Exempt (0% at POS)")
                            }
                            ShareIntents.shareWhatsApp(context, receiptMsg)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share Receipt via WhatsApp")
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { settledSale = null },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Start Next Sale")
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        // Currency Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "CHECKOUT DESK",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MutedText
                )
                Text(
                    "POS Terminal",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = JetBlack
                )
            }
            SegmentedToggle(
                options = listOf("ZAR (R)", "NGN (₦)"),
                selectedIndex = if (currency == CurrencyCode.ZAR) 0 else 1,
                onSelect = { onCurrencyChange(if (it == 0) CurrencyCode.ZAR else CurrencyCode.NGN) },
                modifier = Modifier.width(184.dp)
            )
        }

        // Hero Dark Charge Card with Charge Total + Draft Receipt DIRECTLY BELOW
        IbosHeroCard(padding = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.2f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Cart Total", style = MaterialTheme.typography.labelLarge, color = SubtleText)
                        if (unitCount > 0) {
                            AmberTag("$unitCount unit${if (unitCount == 1) "" else "s"}", darkSurface = true)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    AnimatedMetricText(
                        text = CurrencyUtils.formatMoney(totalZar, currency),
                        style = monoNumericStyle(28f, FontWeight.Bold, -0.8f),
                        color = SurfaceWhite
                    )
                    if (totalZar > 0.0) {
                        TextButton(
                            onClick = {
                                onClearCart()
                                customInput = ""
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Clear", color = AmberGold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Right action stack: Charge Total + Draft Receipt DIRECTLY BELOW
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showSettlementModal = true },
                        enabled = totalZar > 0.0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Emerald,
                            contentColor = SurfaceWhite,
                            disabledContainerColor = BorderObsidian,
                            disabledContentColor = SubtleText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pos_charge_total_button")
                    ) {
                        Text("Charge Total", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showDraftReceipt = true },
                        enabled = totalZar > 0.0,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderObsidian),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SurfaceWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pos_draft_receipt_button")
                    ) {
                        Text("Draft Receipt", maxLines = 1)
                    }
                }
            }
        }

        // Quick Cash Denominations
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Quick Cash Add", style = MaterialTheme.typography.labelLarge, color = MutedText)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickAmountsZar) { denom ->
                    val label = if (currency == CurrencyCode.ZAR) {
                        "+R${denom.toInt()}"
                    } else {
                        "+₦${(denom * CurrencyUtils.ZAR_TO_NGN_RATE).toInt()}"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier
                            .height(48.dp)
                            .pressableCard(onClick = { onAddQuickDenomination(denom) }, cornerRadius = 10.dp, pressedScale = 0.94f)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(label, style = monoNumericStyle(13f, FontWeight.SemiBold), color = JetBlack)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = customInput,
                onValueChange = { txt ->
                    val filtered = txt.filter { it.isDigit() || it == '.' }
                    customInput = filtered
                    val parsed = filtered.toDoubleOrNull() ?: 0.0
                    val asZar = if (currency == CurrencyCode.NGN) parsed / CurrencyUtils.ZAR_TO_NGN_RATE else parsed
                    onSetCustomAmountZar(asZar)
                },
                label = { Text("Custom Amount (${currency.symbol})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Quick Items Catalog header + Share Catalog button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Quick Items Catalog", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                Text("${inventory.size} SKUs available", style = MaterialTheme.typography.bodySmall, color = MutedText)
            }
            OutlinedButton(
                onClick = { showShareCatalog = true },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp).testTag("pos_share_catalog_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Catalog")
            }
        }

        // Product Grid (2 columns)
        val rows = inventory.chunked(2)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    val qtyInCart = cartQuantities[item.id] ?: 0
                    ProductTile(
                        item = item,
                        qtyInCart = qtyInCart,
                        currency = currency,
                        onAdd = { onAddToCart(item.id) },
                        onDecrement = { onDecrementFromCart(item.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(92.dp))
    }
}

@Composable
private fun ProductTile(
    item: InventoryEntity,
    qtyInCart: Int,
    currency: CurrencyCode,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = qtyInCart > 0
    val borderColor by animateColorAsState(
        targetValue = if (selected) Emerald else BorderHairline,
        animationSpec = tween(180),
        label = "product_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) EmeraldBg.copy(alpha = 0.45f) else SurfaceWhite,
        animationSpec = tween(180),
        label = "product_bg"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 2.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = JetBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    EmeraldTag("×$qtyInCart")
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                CurrencyUtils.formatMoney(item.sellingPriceZar, currency),
                style = monoNumericStyle(16f, FontWeight.Bold),
                color = JetBlack
            )
            Text(
                "${item.quantity} ${item.unit} left",
                style = MaterialTheme.typography.labelSmall,
                color = if (item.quantity <= item.lowStockThreshold && item.lowStockThreshold > 0) AmberGold else MutedText
            )
            Spacer(Modifier.height(10.dp))

            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    (fadeIn(tween(180, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180))) togetherWith
                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)))
                },
                label = "tile_action_transition"
            ) { inCart ->
                if (!inCart) {
                    Button(
                        onClick = onAdd,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MutedSurface, contentColor = JetBlack),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Add to Sale", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDecrement) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease quantity", tint = JetBlack)
                            }
                            Text(
                                "$qtyInCart",
                                style = monoNumericStyle(16f, FontWeight.Bold),
                                color = JetBlack
                            )
                            IconButton(onClick = onAdd) {
                                Icon(Icons.Default.Add, contentDescription = "Increase quantity", tint = JetBlack)
                            }
                        }
                        Text(
                            "Sub: ${CurrencyUtils.formatMoney(item.sellingPriceZar * qtyInCart, currency)}",
                            style = monoNumericStyle(11f, FontWeight.SemiBold),
                            color = Emerald,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettlementOptionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MutedSurface,
        border = BorderStroke(1.dp, BorderHairline),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .pressableCard(onClick = onClick, cornerRadius = 12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Obsidian)
            Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = JetBlack)
        }
    }
}
