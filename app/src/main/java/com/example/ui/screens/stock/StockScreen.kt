package com.example.ui.screens.stock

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.InventoryEntity
import com.example.data.local.ProfileEntity
import com.example.domain.model.StaticCatalogData
import com.example.domain.model.SupplierInfo
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import com.example.ui.components.AmberTag
import com.example.ui.components.AnimatedMetricText
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.IbosHeroCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShareCatalogModal
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderObsidian
import com.example.ui.theme.Emerald
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.Rose
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle
import com.example.ui.viewmodel.IbosDashboardMetrics
import com.example.util.ShareIntents

@Composable
fun StockScreen(
    profile: ProfileEntity?,
    inventory: List<InventoryEntity>,
    metrics: IbosDashboardMetrics,
    onAddSku: (name: String, costZar: Double, sellZar: Double, qty: Int, threshold: Int, unit: String) -> Unit,
    onLoadSampleInventory: () -> Unit = {}
) {
    val context = LocalContext.current
    var showAddSkuModal by remember { mutableStateOf(false) }
    var showShareCatalog by remember { mutableStateOf(false) }
    var selectedSupplier by remember { mutableStateOf<SupplierInfo?>(null) }
    var showSyndicateModal by remember { mutableStateOf(false) }
    var ricePoolBags by remember { mutableIntStateOf(65) }

    val lowStockItems = remember(inventory) {
        inventory.filter { it.lowStockThreshold > 0 && it.quantity <= it.lowStockThreshold }
    }

    if (showShareCatalog) {
        ShareCatalogModal(
            businessName = profile?.businessName ?: "IBOS Merchant Store",
            defaultPhone = profile?.phone.orEmpty(),
            defaultEmail = profile?.email.orEmpty(),
            inventory = inventory,
            onDismiss = { showShareCatalog = false }
        )
    }

    if (showAddSkuModal) {
        AddSkuModal(
            onDismiss = { showAddSkuModal = false },
            onSave = onAddSku
        )
    }

    selectedSupplier?.let { sup ->
        Dialog(onDismissRequest = { selectedSupplier = null }) {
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
                        Text(sup.name, style = MaterialTheme.typography.titleLarge, color = JetBlack, modifier = Modifier.weight(1f))
                        IconButton(onClick = { selectedSupplier = null }) { Icon(Icons.Default.Close, contentDescription = "Close") }
                    }
                    EmeraldTag("${sup.rating} ★ Verified Supplier")
                    Spacer(Modifier.height(10.dp))
                    Text("Area: ${sup.area}", style = MaterialTheme.typography.bodyMedium, color = JetBlack)
                    Text("Address: ${sup.address}", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    Text("Phone: ${sup.phone}", style = monoNumericStyle(12f, FontWeight.SemiBold), color = JetBlack)
                    Spacer(Modifier.height(8.dp))
                    Text("Categories: ${sup.categories}", style = MaterialTheme.typography.bodySmall, color = JetBlack)
                    Text(sup.deliveryNote, style = MaterialTheme.typography.bodySmall, color = Emerald)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val po = "Hi ${sup.name}, order request from ${profile?.businessName ?: "IBOS Store"} (${profile?.operatorCode ?: ""}). Please share today's wholesale price list."
                            ShareIntents.shareWhatsApp(context, po, sup.phone)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send Order WhatsApp")
                    }
                }
            }
        }
    }

    if (showSyndicateModal) {
        var joinBagsText by remember { mutableStateOf("5") }
        Dialog(onDismissRequest = { showSyndicateModal = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Join Collective Order", style = MaterialTheme.typography.titleLarge, color = JetBlack)
                    Spacer(Modifier.height(4.dp))
                    Text("Parboiled Long Grain Rice 10kg · Bulk R95 (vs R120 retail)", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = joinBagsText,
                        onValueChange = { joinBagsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Bags to reserve") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val bags = (joinBagsText.toIntOrNull() ?: 1).coerceIn(1, 35)
                    Text(
                        "Total commitment: ${CurrencyUtils.formatMoney(bags * 95.0, CurrencyCode.ZAR)} (Save ${CurrencyUtils.formatMoney(bags * 25.0, CurrencyCode.ZAR)})",
                        style = monoNumericStyle(12f, FontWeight.SemiBold),
                        color = Emerald
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showSyndicateModal = false }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                ricePoolBags = (ricePoolBags + bags).coerceAtMost(100)
                                showSyndicateModal = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                            modifier = Modifier.weight(1.3f).height(48.dp)
                        ) { Text("Reserve Bags") }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // Header Actions
        item {
            Column {
                Text(
                    text = "SUPPLY CHAIN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MutedText
                )
                Text(
                    "Inventory & Supply",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = JetBlack
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showShareCatalog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("stock_share_catalog_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Catalog", maxLines = 1)
                }
                Button(
                    onClick = { showAddSkuModal = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                    modifier = Modifier.weight(1.1f).height(48.dp).testTag("stock_add_sku_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add SKU Stock", maxLines = 1)
                }
            }
        }

        // Dark Hero Valuation Card
        item {
            IbosHeroCard(padding = 20.dp) {
                Text("Warehouse Valuation at Cost", style = MaterialTheme.typography.labelLarge, color = SubtleText)
                Spacer(Modifier.height(6.dp))
                AnimatedMetricText(
                    text = CurrencyUtils.formatMoney(metrics.inventoryValuationZar, CurrencyCode.ZAR),
                    style = monoNumericStyle(30f, FontWeight.Bold, -0.8f),
                    color = SurfaceWhite
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = BorderObsidian)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Active SKUs", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                        Text("${inventory.size}", style = monoNumericStyle(16f, FontWeight.Bold), color = SurfaceWhite)
                    }
                    Column {
                        Text("Critical Alerts", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                        Text(
                            "${metrics.lowStockCount}",
                            style = monoNumericStyle(16f, FontWeight.Bold),
                            color = if (metrics.lowStockCount > 0) AmberGold else Emerald
                        )
                    }
                    Column {
                        Text("Avg Margin Spread", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                        Text("${"%.1f".format(metrics.avgMarginSpreadPct)}%", style = monoNumericStyle(16f, FontWeight.Bold), color = Emerald)
                    }
                }
            }
        }

        // Low Stock Watchlist
        if (lowStockItems.isNotEmpty()) {
            item {
                IbosCard(padding = 16.dp, borderColor = AmberBorder) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AmberTag("Low Stock Watchlist")
                        Text("${lowStockItems.size} item(s) below threshold", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                    Spacer(Modifier.height(10.dp))
                    lowStockItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, color = JetBlack)
                                Text("Qty ${item.quantity} / Threshold ${item.lowStockThreshold}", style = monoNumericStyle(11f, FontWeight.Medium), color = Rose)
                            }
                            OutlinedButton(
                                onClick = {
                                    ShareIntents.shareWhatsApp(
                                        context,
                                        "Draft PO from ${profile?.businessName ?: "IBOS Store"}: Please restock ${item.name} (current qty: ${item.quantity})."
                                    )
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Draft PO")
                            }
                        }
                    }
                }
            }
        }

        // Regional Buying Syndicate
        item {
            IbosCard(padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = Obsidian, modifier = Modifier.size(20.dp))
                    Text("Active Regional Buying Syndicate", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                }
                Spacer(Modifier.height(8.dp))
                Text("Parboiled Long Grain Rice 10kg", style = MaterialTheme.typography.titleSmall, color = JetBlack)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("R95.00 / bag", style = monoNumericStyle(16f, FontWeight.Bold), color = Emerald)
                    Text("vs R120.00 retail", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }
                Spacer(Modifier.height(10.dp))
                val animatedPool by animateFloatAsState(
                    targetValue = ricePoolBags / 100f,
                    animationSpec = tween(420, easing = FastOutSlowInEasing),
                    label = "rice_pool_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedPool },
                    color = Obsidian,
                    trackColor = MutedSurface,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(6.dp))
                Text("$ricePoolBags / 100 bags reserved", style = monoNumericStyle(11f, FontWeight.SemiBold), color = MutedText)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { showSyndicateModal = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Join Collective Order")
                }
            }
        }

        // Verified Supplier Directory
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(eyebrow = "Wholesale Network", title = "Verified Supplier Directory")
                IbosCard(padding = 16.dp) {
                    StaticCatalogData.suppliers.forEachIndexed { idx, sup ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedSupplier = sup }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MutedSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = Obsidian, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sup.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = JetBlack)
                                Text("${sup.area} · ${sup.categories}", style = MaterialTheme.typography.bodySmall, color = MutedText, maxLines = 1)
                            }
                            EmeraldTag("${sup.rating} ★")
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText, modifier = Modifier.size(16.dp))
                        }
                        if (idx < StaticCatalogData.suppliers.lastIndex) {
                            HorizontalDivider(color = BorderHairline)
                        }
                    }
                }
            }
        }

        // Registered SKUs table
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(eyebrow = "Catalog", title = "Registered SKUs", trailing = "${inventory.size} total")
                IbosCard(padding = 16.dp) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Text("SKU NAME", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MutedText, modifier = Modifier.weight(1.5f))
                        Text("STOCK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MutedText, modifier = Modifier.weight(0.8f))
                        Text("COST", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MutedText, modifier = Modifier.weight(0.9f))
                        Text("SELL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MutedText, modifier = Modifier.weight(0.9f))
                    }
                    HorizontalDivider(color = BorderHairline)
                    if (inventory.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No SKUs added yet", style = MaterialTheme.typography.titleSmall, color = JetBlack)
                            Text(
                                "Tap Add SKU Stock to add your real items, or optionally load 6 example products.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                            OutlinedButton(
                                onClick = onLoadSampleInventory,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("stock_load_sample_button")
                            ) {
                                Text("Load Sample Catalog")
                            }
                        }
                    } else {
                        inventory.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = JetBlack, modifier = Modifier.weight(1.5f))
                                Text(
                                    "${item.quantity}",
                                    style = monoNumericStyle(12f, FontWeight.Bold),
                                    color = if (item.lowStockThreshold > 0 && item.quantity <= item.lowStockThreshold) Rose else JetBlack,
                                    modifier = Modifier.weight(0.8f)
                                )
                                Text("R${"%.2f".format(item.costPriceZar)}", style = monoNumericStyle(11f, FontWeight.Normal), color = MutedText, modifier = Modifier.weight(0.9f))
                                Text("R${"%.2f".format(item.sellingPriceZar)}", style = monoNumericStyle(11f, FontWeight.Bold), color = Emerald, modifier = Modifier.weight(0.9f))
                            }
                            if (idx < inventory.lastIndex) {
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
private fun AddSkuModal(
    onDismiss: () -> Unit,
    onSave: (name: String, costZar: Double, sellZar: Double, qty: Int, threshold: Int, unit: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var sell by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("10") }
    var threshold by remember { mutableStateOf("5") }
    var unit by remember { mutableStateOf("unit") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Add SKU Stock", style = MaterialTheme.typography.titleLarge, color = JetBlack)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("SKU Name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cost, onValueChange = { cost = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Cost (R)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sell, onValueChange = { sell = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Sell (R)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it.filter { c -> c.isDigit() } }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = threshold, onValueChange = { threshold = it.filter { c -> c.isDigit() } }, label = { Text("Min Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSave(name, cost.toDoubleOrNull() ?: 0.0, sell.toDoubleOrNull() ?: 0.0, qty.toIntOrNull() ?: 0, threshold.toIntOrNull() ?: 5, unit)
                            onDismiss()
                        },
                        enabled = name.isNotBlank() && (sell.toDoubleOrNull() ?: 0.0) > 0.0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                        modifier = Modifier.weight(1.2f).height(48.dp)
                    ) { Text("Save SKU") }
                }
            }
        }
    }
}
