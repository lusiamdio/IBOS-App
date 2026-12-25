package com.example.ui.screens.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfileEntity
import com.example.ui.components.CoinsLogoBadge
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.IbosHeroCard
import com.example.ui.theme.AppBackground
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.Rose
import com.example.ui.theme.RoseBorder
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle

@Composable
fun ProfileScreen(
    profile: ProfileEntity?,
    onBack: () -> Unit,
    onSave: (fullName: String, businessName: String, phone: String) -> Unit,
    onOpenLegal: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    BackHandler(onBack = onBack)

    var fullName by remember(profile?.id) { mutableStateOf(profile?.fullName.orEmpty()) }
    var businessName by remember(profile?.id) { mutableStateOf(profile?.businessName.orEmpty()) }
    var phone by remember(profile?.id) { mutableStateOf(profile?.phone.orEmpty()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Rose) },
            title = { Text("Delete Account & Data?") },
            text = {
                Text(
                    "This permanently deletes your merchant profile, sales history, inventory, expenses, debtors, loans, stokvel records, compliance milestones, cached voice notes, and linked sign-in session. This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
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
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium, color = JetBlack)
        }

        IbosHeroCard(padding = 20.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoinsLogoBadge(size = 48.dp, iconSize = 26.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(profile?.businessName ?: "IBOS Merchant", style = MaterialTheme.typography.titleMedium, color = SurfaceWhite)
                    Text("${profile?.category ?: "Spaza & FMCG"} · ${profile?.region ?: "Soweto"}", style = MaterialTheme.typography.bodySmall, color = SubtleText)
                }
                EmeraldTag(profile?.operatorCode ?: "—", darkSurface = true)
            }
        }

        IbosCard(padding = 18.dp) {
            Text("Operator Details", style = MaterialTheme.typography.titleMedium, color = JetBlack)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = businessName,
                onValueChange = { businessName = it },
                label = { Text("Trading Business Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone / WhatsApp") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onSave(fullName, businessName, phone) },
                enabled = fullName.isNotBlank() && businessName.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Obsidian),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Save Profile", fontWeight = FontWeight.SemiBold)
            }
        }

        IbosCard(
            padding = 14.dp,
            modifier = Modifier
                .clickable(onClick = onOpenLegal)
                .testTag("profile_legal_button")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Policy, contentDescription = null, tint = Obsidian, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Privacy, Terms & Disclosures", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = JetBlack)
                    Text("Permissions, SARS estimates & data controls", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MutedText)
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Obsidian),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_signout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out")
        }

        OutlinedButton(
            onClick = { showDeleteConfirm = true },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, RoseBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_delete_account_button")
        ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Delete Account & Data")
        }

        Text(
            text = "Email: ${profile?.email.orEmpty()} · Offline-First Storage",
            style = monoNumericStyle(11f, FontWeight.Normal),
            color = MutedText,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(24.dp))
    }
}
