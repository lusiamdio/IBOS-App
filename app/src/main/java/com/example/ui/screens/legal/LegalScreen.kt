package com.example.ui.screens.legal

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.IbosHeroCard
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite

private const val SUPPORT_EMAIL = "support@ibos.market"
private const val PRIVACY_POLICY_URL = "https://ibos.market/private-policy"

@Composable
fun LegalScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    "Privacy, Terms & Notices",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = JetBlack
                )
            }
        }

        item {
            IbosHeroCard(padding = 20.dp) {
                EmeraldTag("POPIA-Aligned Controls", darkSurface = true)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Your Business Data Stays Under Your Control",
                    style = MaterialTheme.typography.titleLarge,
                    color = SurfaceWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Records are saved offline on your device first. When you sign in with Google, your business data syncs privately to your encrypted Firebase Firestore account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SubtleText
                )
            }
        }

        item {
            LegalSectionCard(
                icon = Icons.Default.PrivacyTip,
                title = "Privacy & Data Processing",
                bullets = listOf(
                    "Local storage: Profile, POS sales, inventory, expenses, debtors, stokvel contributions, loans, and compliance milestones are stored locally on your device.",
                    "Unencrypted cloud backups are disabled so local financial ledgers and session tokens are not copied automatically.",
                    "Cloud sync (Google Sign-In): Your profile, inventory, sales, expenses, debtors, stokvel contributions, loans, and compliance milestones sync to your private user-scoped Cloud Firestore records. Your local Operator PIN is never uploaded.",
                    "Smart tools: Receipt photos, shelf frames, or prompts you submit are sent securely to the cloud advisor solely to generate the requested result."
                )
            )
        }

        item {
            LegalSectionCard(
                icon = Icons.Default.Lock,
                title = "Device Permissions",
                bullets = listOf(
                    "Camera (optional): Used only when you capture supplier receipts or shelf audit video frames.",
                    "Microphone (optional): Used only when you tap record for voice dictation or loan audio pitches.",
                    "Approximate location (optional): Used only to tailor regional wholesale sourcing queries."
                )
            )
        }

        item {
            LegalSectionCard(
                icon = Icons.Default.Gavel,
                title = "Financial & Tax Disclaimers",
                bullets = listOf(
                    "SARS figures shown in IBOS are indicative Section 12E SBC / micro-business estimates based on entries you record. They do not constitute formal tax advice or eFiling submission.",
                    "Working Capital credit scores, trust scores, and indicative limits are informational estimates based on logged ledger activity and do not represent a binding credit offer.",
                    "Always verify tax returns with a registered tax practitioner or SARS, and review credit agreements with an NCR-registered credit provider."
                )
            )
        }

        item {
            LegalSectionCard(
                icon = Icons.Default.DeleteForever,
                title = "Account & Data Deletion",
                bullets = listOf(
                    "Open Profile & Settings and tap Delete Account & Data at any time.",
                    "Deleting your account permanently removes your profile, sales, stock, expenses, debtors, loans, stokvel logs, compliance records, cached voice pitches, cloud Firestore records, and Firebase Auth sign-in account.",
                    "Local offline-only accounts are deleted directly from this device; sign-in and device backups are not retained.",
                    "For deletion requests outside the app, email $SUPPORT_EMAIL."
                )
            )
        }

        item {
            LegalSectionCard(
                icon = Icons.Default.VerifiedUser,
                title = "Terms of Use Summary",
                bullets = listOf(
                    "You are responsible for the accuracy of prices, tax categories, compliance permits, and ledger entries recorded in IBOS.",
                    "Protect your device and 4-digit Operator PIN to prevent unauthorized terminal access.",
                    "IBOS is provided as a bookkeeping and merchant operations tool; back up exported CSV or PDF statements periodically."
                )
            )
        }

        item {
            IbosCard(padding = 16.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.SupportAgent,
                        contentDescription = null,
                        tint = Obsidian,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "Support & Official Policy",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = JetBlack
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Reach our team or review the full online Privacy Policy document at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedText
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))
                        runCatching { context.startActivity(intent) }.onFailure {
                            Toast.makeText(context, "No browser available to open link.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Obsidian,
                        contentColor = SurfaceWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_privacy_policy_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Privacy Policy", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL"))
                        runCatching { context.startActivity(intent) }.onFailure {
                            Toast.makeText(context, "Contact: $SUPPORT_EMAIL", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("email_support_button")
                ) {
                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(SUPPORT_EMAIL, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun LegalSectionCard(
    icon: ImageVector,
    title: String,
    bullets: List<String>
) {
    IbosCard(padding = 16.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Obsidian, modifier = Modifier.size(20.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = JetBlack
            )
        }
        Spacer(Modifier.height(10.dp))
        bullets.forEachIndexed { idx, line ->
            Text(
                text = "• $line",
                style = MaterialTheme.typography.bodySmall,
                color = MutedText,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            if (idx < bullets.lastIndex) {
                HorizontalDivider(color = BorderHairline, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}
