package com.example.ui.screens.compliance

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ComplianceItemEntity
import com.example.data.local.ProfileEntity
import com.example.ui.components.AmberTag
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.IbosHeroCard
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderObsidian
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle

@Composable
fun ComplianceScreen(
    profile: ProfileEntity?,
    items: List<ComplianceItemEntity>,
    onBack: () -> Unit,
    onUpdateMilestone: (itemId: String, completed: Boolean, referenceNumber: String, expiryLabel: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var editingItem by remember { mutableStateOf<ComplianceItemEntity?>(null) }

    val completedCount = items.count { it.completed }
    val totalCount = items.size
    val rawProgress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "compliance_progress"
    )
    val percent = (rawProgress * 100f).toInt()
    val standingTitle = when {
        totalCount == 0 -> "Checklist Initializing"
        completedCount == totalCount -> "Formalization Checklist Complete"
        completedCount >= (totalCount + 1) / 2 -> "Formalization In Progress"
        else -> "Getting Started"
    }

    editingItem?.let { item ->
        var completed by remember(item.id) { mutableStateOf(item.completed) }
        var refNum by remember(item.id) { mutableStateOf(item.referenceNumber) }
        var expiry by remember(item.id) { mutableStateOf(item.expiryLabel) }

        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text(item.title, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = MutedText)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { completed = !completed }
                    ) {
                        Checkbox(
                            checked = completed,
                            onCheckedChange = { completed = it }
                        )
                        Text("Mark milestone completed", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedTextField(
                        value = refNum,
                        onValueChange = { refNum = it },
                        label = { Text("Permit / Reference Number (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = expiry,
                        onValueChange = { expiry = it },
                        label = { Text("Expiry / Renewal Date (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMilestone(item.id, completed, refNum, expiry)
                        editingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Obsidian)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Text("Regulatory Compliance", style = MaterialTheme.typography.headlineMedium, color = JetBlack)
            }
        }

        item {
            IbosHeroCard(padding = 20.dp) {
                if (completedCount == totalCount && totalCount > 0) {
                    EmeraldTag("All Self-Reported", darkSurface = true)
                } else {
                    AmberTag("Self-Tracked Checklist", darkSurface = true)
                }
                Spacer(Modifier.height(10.dp))
                Text(standingTitle, style = MaterialTheme.typography.titleLarge, color = SurfaceWhite)
                Text(
                    "${profile?.businessName ?: "IBOS Merchant"} · ${profile?.operatorCode ?: "—"}",
                    style = monoNumericStyle(12f, FontWeight.Medium),
                    color = SubtleText
                )
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Formalization Progress", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                    Text("$percent% Complete ($completedCount/$totalCount)", style = monoNumericStyle(12f, FontWeight.Bold), color = EmeraldDarkText)
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = EmeraldDarkText,
                    trackColor = BorderObsidian,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        }

        item {
            IbosCard(padding = 16.dp) {
                Text("Your Formalization Roadmap", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                Text(
                    "Tap any milestone to update completion status, permit reference, or renewal date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedText
                )
                Spacer(Modifier.height(10.dp))
                if (items.isEmpty()) {
                    Text("No milestones loaded yet.", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }
            }
        }

        itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
            IbosCard(
                padding = 14.dp,
                modifier = Modifier
                    .clickable { editingItem = item }
                    .testTag("compliance_item_${item.stageKey}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = if (item.completed) "Completed" else "Pending",
                        tint = if (item.completed) Emerald else MutedText,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = JetBlack)
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MutedText)
                        if (item.referenceNumber.isNotBlank() || item.expiryLabel.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            val meta = listOfNotNull(
                                item.referenceNumber.takeIf { it.isNotBlank() }?.let { "Ref: $it" },
                                item.expiryLabel.takeIf { it.isNotBlank() }?.let { "Renewal: $it" }
                            ).joinToString(" · ")
                            Text(meta, style = monoNumericStyle(11f, FontWeight.Medium), color = Emerald)
                        }
                    }
                    IconButton(onClick = { editingItem = item }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit milestone", tint = MutedText, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (idx == items.lastIndex) {
                Spacer(Modifier.height(4.dp))
            }
        }

        item {
            Text(
                text = "Note: IBOS tracks self-reported permit and registration milestones for convenience. It does not issue government permits or submit filings on your behalf.",
                style = MaterialTheme.typography.labelSmall,
                color = MutedText,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(36.dp))
        }
    }
}
