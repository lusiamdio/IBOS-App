package com.example.ui.screens.capital

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import com.example.ui.components.AmberTag
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.IbosHeroCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.Rose
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle
import com.example.domain.model.TrustScoreSummary
import com.example.ui.viewmodel.IbosDashboardMetrics
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CapitalLoanWizardScreen(
    metrics: IbosDashboardMetrics,
    trustSummary: TrustScoreSummary,
    onBack: () -> Unit,
    onSubmit: (amountZar: Double, purpose: String, durationDays: Int, repaymentType: String, voicePitchPath: String?) -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(1) }

    var amountZar by remember { mutableDoubleStateOf(5000.0) }
    var customAmtText by remember { mutableStateOf("5000") }
    val purposes = listOf("Inventory Restock", "Bulk Wholesaler Order", "Equipment / Cold Storage", "Store Expansion")
    var purpose by remember { mutableStateOf(purposes.first()) }
    val tenures = listOf(7, 14, 30, 60)
    var durationDays by remember { mutableIntStateOf(30) }
    val deductionMethods = listOf("Daily POS Auto-Sweep", "Weekly EFT", "Stokvel Guarantee")
    var repaymentType by remember { mutableStateOf(deductionMethods.first()) }

    // Native audio pitch recorder
    var isRecording by remember { mutableStateOf(false) }
    var recordedPath by remember { mutableStateOf<String?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(context, "Microphone permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                recorder?.stop()
                recorder?.release()
            } catch (_: Exception) {}
        }
    }

    BackHandler {
        if (step > 1) step -= 1 else onBack()
    }

    val totalRepay = amountZar * 1.05
    val dailyInstallment = totalRepay / durationDays.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { if (step > 1) step -= 1 else onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Working Capital · Step $step of 6", style = MaterialTheme.typography.labelLarge, color = MutedText)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 1..6) {
                    Box(
                        modifier = Modifier
                            .size(if (i == step) 9.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (i <= step) Obsidian else BorderHairline)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (step) {
            1 -> {
                Text("Loan Terms", style = MaterialTheme.typography.headlineMedium, color = JetBlack)
                Spacer(Modifier.height(10.dp))
                IbosCard(padding = 16.dp) {
                    Text("Select Amount (ZAR)", style = MaterialTheme.typography.labelLarge, color = MutedText)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1000.0, 2500.0, 5000.0, 10000.0, 15000.0, 25000.0).forEach { pick ->
                            val selected = amountZar == pick
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Obsidian else MutedSurface,
                                border = BorderStroke(1.dp, if (selected) Obsidian else BorderHairline),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable {
                                        amountZar = pick
                                        customAmtText = pick.toInt().toString()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        "R${pick.toInt()}",
                                        style = monoNumericStyle(12f, FontWeight.SemiBold),
                                        color = if (selected) SurfaceWhite else JetBlack
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customAmtText,
                        onValueChange = { txt ->
                            val f = txt.filter { it.isDigit() }
                            customAmtText = f
                            amountZar = f.toDoubleOrNull()?.coerceAtLeast(500.0) ?: 500.0
                        },
                        label = { Text("Custom Amount (R)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Purpose", style = MaterialTheme.typography.labelLarge, color = MutedText)
                    Spacer(Modifier.height(6.dp))
                    purposes.forEach { p ->
                        val sel = purpose == p
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) Obsidian else MutedSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .height(48.dp)
                                .clickable { purpose = p }
                        ) {
                            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(p, style = MaterialTheme.typography.bodyMedium, color = if (sel) SurfaceWhite else JetBlack)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Tenure (Days)", style = MaterialTheme.typography.labelLarge, color = MutedText)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tenures.forEach { d ->
                            val sel = durationDays == d
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) Obsidian else MutedSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { durationDays = d }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("${d}d", style = monoNumericStyle(13f, FontWeight.Bold), color = if (sel) SurfaceWhite else JetBlack)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Text("Repayment Schedule", style = MaterialTheme.typography.headlineMedium, color = JetBlack)
                Spacer(Modifier.height(10.dp))
                IbosHeroCard(padding = 20.dp) {
                    AmberTag("5% Flat Service Fee", darkSurface = true)
                    Spacer(Modifier.height(8.dp))
                    Text("Daily Installment", style = MaterialTheme.typography.labelLarge, color = SubtleText)
                    Text(CurrencyUtils.formatMoney(dailyInstallment, CurrencyCode.ZAR), style = monoNumericStyle(28f, FontWeight.Bold), color = SurfaceWhite)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Principal: ${CurrencyUtils.formatMoney(amountZar)}  ·  Total Repay: ${CurrencyUtils.formatMoney(totalRepay)} over $durationDays days",
                        style = monoNumericStyle(11f, FontWeight.Medium),
                        color = SubtleText
                    )
                }
                Spacer(Modifier.height(12.dp))
                IbosCard(padding = 16.dp) {
                    Text("Deduction Mechanism", style = MaterialTheme.typography.titleSmall, color = JetBlack)
                    Spacer(Modifier.height(8.dp))
                    deductionMethods.forEach { m ->
                        val sel = repaymentType == m
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) Obsidian else MutedSurface,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(48.dp).clickable { repaymentType = m }
                        ) {
                            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(m, style = MaterialTheme.typography.bodyMedium, color = if (sel) SurfaceWhite else JetBlack)
                            }
                        }
                    }
                }
            }

            3 -> {
                Text("Verified Enterprise Records", style = MaterialTheme.typography.headlineMedium, color = JetBlack)
                Spacer(Modifier.height(10.dp))
                IbosCard(padding = 16.dp) {
                    EmeraldTag("Auto-Pulled from Ledger")
                    Spacer(Modifier.height(12.dp))
                    MetricRow("Cumulative Inflows", CurrencyUtils.formatMoney(metrics.totalRevenueZar))
                    MetricRow("Cumulative Outflows", CurrencyUtils.formatMoney(metrics.totalExpensesZar))
                    MetricRow("Net Operating Margin", CurrencyUtils.formatMoney(metrics.netOperatingMarginZar))
                    MetricRow("Warehouse Stock Value", CurrencyUtils.formatMoney(metrics.inventoryValuationZar))
                    MetricRow("Operating Margin %", "${"%.1f".format(metrics.operatingMarginPct)}%")
                }
            }

            4 -> {
                Text("Community Trust Signals", style = MaterialTheme.typography.headlineMedium, color = JetBlack)
                Spacer(Modifier.height(10.dp))
                IbosHeroCard(padding = 20.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Calculated Trust Score", style = MaterialTheme.typography.labelLarge, color = SubtleText)
                            Text("${trustSummary.communityTrustScore} / 100", style = monoNumericStyle(28f, FontWeight.Bold), color = EmeraldDarkText)
                            Text(trustSummary.standingLabel, style = MaterialTheme.typography.labelSmall, color = SubtleText)
                        }
                        Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldDarkText, modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                IbosCard(padding = 16.dp) {
                    if (trustSummary.endorsements.isEmpty()) {
                        Text("No verified activity signals yet", style = MaterialTheme.typography.titleSmall, color = JetBlack)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Record POS sales, stock items, settled customer tabs, stokvel contributions, or compliance checkpoints to build your score.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText
                        )
                    } else {
                        trustSummary.endorsements.forEachIndexed { idx, end ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(end.title, style = MaterialTheme.typography.titleSmall, color = JetBlack)
                                    Text(end.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedText)
                                }
                                EmeraldTag(end.badge)
                            }
                            if (idx < trustSummary.endorsements.lastIndex) {
                                HorizontalDivider(color = BorderHairline)
                            }
                        }
                    }
                }
            }

            5 -> {
                Text("Optional Voice Pitch", style = MaterialTheme.typography.headlineMedium, color = JetBlack)
                Spacer(Modifier.height(4.dp))
                Text("Record a 10–20 second note explaining your stock need to speed up review.", style = MaterialTheme.typography.bodySmall, color = MutedText)
                Spacer(Modifier.height(14.dp))
                IbosCard(padding = 20.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (isRecording) {
                                    try {
                                        recorder?.stop()
                                        recorder?.release()
                                    } catch (_: Exception) {}
                                    recorder = null
                                    isRecording = false
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        try {
                                            val dir = File(context.cacheDir, "captures").apply { mkdirs() }
                                            val file = File(dir, "loan_pitch_${System.currentTimeMillis()}.m4a")
                                            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                MediaRecorder(context)
                                            } else {
                                                @Suppress("DEPRECATION")
                                                MediaRecorder()
                                            }
                                            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                                            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                            mr.setOutputFile(file.absolutePath)
                                            mr.prepare()
                                            mr.start()
                                            recorder = mr
                                            recordedPath = file.absolutePath
                                            isRecording = true
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Unable to start recorder: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) Rose else Obsidian),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = if (isRecording) "Stop recording" else "Start recording",
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = when {
                                isRecording -> "Recording audio note... Tap to stop"
                                recordedPath != null -> "Audio pitch attached"
                                else -> "Tap mic to record (Optional)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (recordedPath != null && !isRecording) Emerald else JetBlack
                        )
                    }
                }
            }

            6 -> {
                Text("Review & Submit", style = MaterialTheme.typography.headlineMedium, color = JetBlack)
                Spacer(Modifier.height(10.dp))
                IbosCard(padding = 16.dp) {
                    MetricRow("Requested Amount", CurrencyUtils.formatMoney(amountZar))
                    MetricRow("Purpose", purpose)
                    MetricRow("Tenure", "$durationDays days")
                    MetricRow("Daily Installment (5% fee)", CurrencyUtils.formatMoney(dailyInstallment))
                    MetricRow("Repayment Method", repaymentType)
                    MetricRow("Trust Score", "${trustSummary.communityTrustScore} / 100")
                    MetricRow("Standing", trustSummary.standingLabel)
                    MetricRow("Voice Pitch", if (recordedPath != null) "Attached" else "None")
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Note: Figures shown are indicative estimates only and do not constitute a binding credit offer. Applications are logged locally for review.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedText
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (step > 1) {
                OutlinedButton(
                    onClick = { step -= 1 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Back") }
            }
            Button(
                onClick = {
                    if (step < 6) step += 1
                    else onSubmit(amountZar, purpose, durationDays, repaymentType, recordedPath)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (step == 6) Emerald else Obsidian),
                modifier = Modifier.weight(1.4f).height(50.dp)
            ) {
                if (step == 6) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Submit Application")
                } else {
                    Text("Next Step")
                }
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MutedText)
        Text(value, style = monoNumericStyle(13f, FontWeight.SemiBold), color = JetBlack)
    }
    HorizontalDivider(color = BorderHairline)
}
