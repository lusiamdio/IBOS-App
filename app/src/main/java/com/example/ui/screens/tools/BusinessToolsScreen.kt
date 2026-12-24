package com.example.ui.screens.tools

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VideoCameraBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.BusinessGrowthRoadmap
import com.example.domain.model.ScannedReceiptResult
import com.example.domain.model.StaticCatalogData
import com.example.domain.model.StockAuditItem
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import com.example.ui.components.AmberTag
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.IbosHeroCard
import com.example.ui.components.RoseTag
import com.example.ui.components.SegmentedToggle
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.Emerald
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle
import com.example.ui.viewmodel.AiTaskState
import com.example.util.ShareIntents

private enum class ToolModule {
    HUB, TRANSLATE, RECEIPT, VIDEO_AUDIT, INTEL, GRAPHICS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessToolsScreen(
    translateState: AiTaskState<String>,
    receiptState: AiTaskState<ScannedReceiptResult>,
    stockAuditState: AiTaskState<List<StockAuditItem>>,
    roadmapState: AiTaskState<BusinessGrowthRoadmap>,
    graphicState: AiTaskState<Bitmap>,
    onBack: () -> Unit,
    onTranslate: (String, String) -> Unit,
    onScanReceipt: (Bitmap) -> Unit,
    onSaveReceiptExpense: (vendor: String, totalZar: Double, notes: String) -> Unit,
    onAnalyzeShelfFrames: (List<Bitmap>) -> Unit,
    onGenerateRoadmap: (String) -> Unit,
    onGenerateGraphic: (String, String) -> Unit
) {
    val context = LocalContext.current
    var activeModule by remember { mutableStateOf(ToolModule.HUB) }

    BackHandler {
        if (activeModule == ToolModule.HUB) onBack() else activeModule = ToolModule.HUB
    }

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) onScanReceipt(bmp)
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Could not open image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            try {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 5000L
                val stepMs = (durationMs / 5L).coerceAtLeast(500L)
                val frames = buildList {
                    for (i in 0 until 5) {
                        val tUs = (i * stepMs).coerceAtMost(durationMs) * 1000L
                        retriever.getFrameAtTime(tUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { add(it) }
                    }
                }
                retriever.release()
                if (frames.isNotEmpty()) onAnalyzeShelfFrames(frames)
            } catch (e: Exception) {
                Toast.makeText(context, "Could not extract video frames: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (activeModule == ToolModule.HUB) onBack() else activeModule = ToolModule.HUB }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = when (activeModule) {
                    ToolModule.HUB -> "Enterprise Tools"
                    ToolModule.TRANSLATE -> "AfriTranslate"
                    ToolModule.RECEIPT -> "Receipt Scanner"
                    ToolModule.VIDEO_AUDIT -> "Video Stock Count"
                    ToolModule.INTEL -> "Business Intelligence"
                    ToolModule.GRAPHICS -> "Storefront Graphics"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = JetBlack
            )
        }

        when (activeModule) {
            ToolModule.HUB -> {
                IbosHeroCard(padding = 18.dp) {
                    AmberTag("Cooperative Membership", darkSurface = true)
                    Spacer(Modifier.height(8.dp))
                    Text("Soweto Informal Traders Syndicate", style = MaterialTheme.typography.titleMedium, color = SurfaceWhite)
                    Text("COOP-4091 · Verified Trade Access", style = monoNumericStyle(12f, FontWeight.SemiBold), color = AmberGold)
                }

                ToolTile("AfriTranslate", "Translate across 10 African & trade dialects", Icons.Default.Translate) { activeModule = ToolModule.TRANSLATE }
                ToolTile("Receipt Scanner", "Extract supplier invoices & save to ledger", Icons.Default.Receipt) { activeModule = ToolModule.RECEIPT }
                ToolTile("Video Stock Count", "Sample up to 5 shelf frames for stock estimates", Icons.Default.VideoCameraBack) { activeModule = ToolModule.VIDEO_AUDIT }
                ToolTile("Business Intelligence", "Structured growth roadmap & risk analysis", Icons.Default.Analytics) { activeModule = ToolModule.INTEL }
                ToolTile("Storefront Graphics", "Generate promotional posters (1:1, 16:9, 9:16)", Icons.Default.Image) { activeModule = ToolModule.GRAPHICS }
            }

            ToolModule.TRANSLATE -> {
                var srcText by remember { mutableStateOf("") }
                var dialect by remember { mutableStateOf(StaticCatalogData.translateDialects.first()) }
                var expanded by remember { mutableStateOf(false) }

                IbosCard(padding = 16.dp) {
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = dialect,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Dialect") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            StaticCatalogData.translateDialects.forEach { d ->
                                DropdownMenuItem(text = { Text(d) }, onClick = { dialect = d; expanded = false })
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = srcText,
                        onValueChange = { srcText = it },
                        label = { Text("Message to translate") },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onTranslate(srcText, dialect) },
                        enabled = srcText.isNotBlank() && translateState !is AiTaskState.Loading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Translate") }
                }

                when (translateState) {
                    is AiTaskState.Loading -> LoadingCard("Translating into $dialect...")
                    is AiTaskState.Error -> RoseTag(translateState.message)
                    is AiTaskState.Success -> IbosCard(padding = 16.dp) {
                        EmeraldTag("Translated ($dialect)")
                        Spacer(Modifier.height(8.dp))
                        Text(translateState.data, style = MaterialTheme.typography.bodyLarge, color = JetBlack)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { ShareIntents.copyToClipboard(context, "Translation", translateState.data) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Translation")
                        }
                    }
                    AiTaskState.Idle -> {}
                }
            }

            ToolModule.RECEIPT -> {
                IbosCard(padding = 16.dp) {
                    Text("Pick a supplier invoice or receipt photo using the Android Photo Picker.", style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = receiptState !is AiTaskState.Loading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Select Receipt Image") }
                }

                when (receiptState) {
                    is AiTaskState.Loading -> LoadingCard("Reading receipt lines...")
                    is AiTaskState.Error -> RoseTag(receiptState.message)
                    is AiTaskState.Success -> {
                        val r = receiptState.data
                        IbosCard(padding = 16.dp) {
                            EmeraldTag("Structured Extract")
                            Spacer(Modifier.height(8.dp))
                            Text(r.vendor, style = MaterialTheme.typography.titleMedium, color = JetBlack)
                            Text("Date: ${r.date.ifBlank { "Detected" }}", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            Text(CurrencyUtils.formatMoney(r.totalZar, CurrencyCode.ZAR), style = monoNumericStyle(22f, FontWeight.Bold), color = JetBlack)
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = BorderHairline)
                            r.items.forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.bodySmall, color = JetBlack, modifier = Modifier.padding(vertical = 3.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onSaveReceiptExpense(r.vendor, r.totalZar, r.items.joinToString("; "))
                                    Toast.makeText(context, "Saved to Ledger", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Save to Ledger") }
                        }
                    }
                    AiTaskState.Idle -> {}
                }
            }

            ToolModule.VIDEO_AUDIT -> {
                IbosCard(padding = 16.dp) {
                    Text("Select a short shelf walkthrough video (up to 30s). Five frames are extracted on-device for stock counting.", style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        enabled = stockAuditState !is AiTaskState.Loading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Select Shelf Video") }
                }

                when (stockAuditState) {
                    is AiTaskState.Loading -> LoadingCard("Auditing extracted shelf frames...")
                    is AiTaskState.Error -> RoseTag(stockAuditState.message)
                    is AiTaskState.Success -> IbosCard(padding = 16.dp) {
                        Text("Shelf Audit Results", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                        Spacer(Modifier.height(8.dp))
                        stockAuditState.data.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(row.itemName, style = MaterialTheme.typography.titleSmall, color = JetBlack)
                                    Text("Est. count: ${row.estimatedCount}", style = monoNumericStyle(11f, FontWeight.Medium), color = MutedText)
                                }
                                when (row.status.uppercase()) {
                                    "CRITICAL" -> RoseTag("CRITICAL")
                                    "LOW" -> AmberTag("LOW")
                                    else -> EmeraldTag("OK")
                                }
                            }
                            HorizontalDivider(color = BorderHairline)
                        }
                    }
                    AiTaskState.Idle -> {}
                }
            }

            ToolModule.INTEL -> {
                var situation by remember { mutableStateOf("") }
                IbosCard(padding = 16.dp) {
                    OutlinedTextField(
                        value = situation,
                        onValueChange = { situation = it },
                        label = { Text("Describe your business situation or goal") },
                        placeholder = { Text("e.g. Weekend kota demand is rising but oil costs spiked") },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onGenerateRoadmap(situation) },
                        enabled = situation.isNotBlank() && roadmapState !is AiTaskState.Loading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Generate Growth Roadmap") }
                }

                when (roadmapState) {
                    is AiTaskState.Loading -> LoadingCard("Building growth roadmap...")
                    is AiTaskState.Error -> RoseTag(roadmapState.message)
                    is AiTaskState.Success -> {
                        val rm = roadmapState.data
                        IbosCard(padding = 16.dp) {
                            Text("Executive Summary", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                            Text(rm.summary, style = MaterialTheme.typography.bodyMedium, color = MutedText)
                            Spacer(Modifier.height(12.dp))
                            RoseTag("Risks")
                            rm.risks.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = JetBlack, modifier = Modifier.padding(top = 4.dp)) }
                            Spacer(Modifier.height(12.dp))
                            EmeraldTag("Opportunities")
                            rm.opportunities.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = JetBlack, modifier = Modifier.padding(top = 4.dp)) }
                            Spacer(Modifier.height(12.dp))
                            AmberTag("Financial Planning")
                            rm.financialPlan.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = JetBlack, modifier = Modifier.padding(top = 4.dp)) }
                        }
                    }
                    AiTaskState.Idle -> {}
                }
            }

            ToolModule.GRAPHICS -> {
                var prompt by remember { mutableStateOf("") }
                val ratios = listOf("1:1", "16:9", "9:16")
                var ratioIdx by remember { mutableStateOf(0) }

                IbosCard(padding = 16.dp) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Promotional Graphic Prompt") },
                        placeholder = { Text("e.g. Weekend Kota & Cold Drink Combo R45") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    SegmentedToggle(
                        options = ratios,
                        selectedIndex = ratioIdx,
                        onSelect = { ratioIdx = it }
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onGenerateGraphic(prompt, ratios[ratioIdx]) },
                        enabled = prompt.isNotBlank() && graphicState !is AiTaskState.Loading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Generate Graphic") }
                }

                when (graphicState) {
                    is AiTaskState.Loading -> LoadingCard("Rendering graphic (may take 30–60s)...")
                    is AiTaskState.Error -> RoseTag(graphicState.message)
                    is AiTaskState.Success -> IbosCard(padding = 12.dp) {
                        Image(
                            bitmap = graphicState.data.asImageBitmap(),
                            contentDescription = "Generated storefront graphic",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                saveBitmapToGallery(context, graphicState.data)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Save to Gallery")
                        }
                    }
                    AiTaskState.Idle -> {}
                }
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun ToolTile(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderHairline),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(MutedSurface, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Obsidian, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = JetBlack)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedText)
            }
        }
    }
}

@Composable
private fun LoadingCard(label: String) {
    IbosCard(padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(strokeWidth = 2.5.dp, color = Obsidian, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = JetBlack)
        }
    }
}

private fun saveBitmapToGallery(context: android.content.Context, bitmap: Bitmap) {
    try {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "IBOS_Promo_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/IBOS")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Toast.makeText(context, "Saved to Pictures/IBOS", Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
