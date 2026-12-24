package com.example.ui.screens.compliance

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle

@Composable
fun ComplianceScreen(
    profile: ProfileEntity?,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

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
                EmeraldTag("Active Standing", darkSurface = true)
                Spacer(Modifier.height(10.dp))
                Text("Level 2 Municipal Recognition", style = MaterialTheme.typography.titleLarge, color = SurfaceWhite)
                Text("${profile?.businessName ?: "IBOS Merchant"} · ${profile?.operatorCode ?: "OP-44102"}", style = monoNumericStyle(12f, FontWeight.Medium), color = SubtleText)
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Formalization Progress", style = MaterialTheme.typography.labelSmall, color = SubtleText)
                    Text("92% Complete", style = monoNumericStyle(12f, FontWeight.Bold), color = EmeraldDarkText)
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { 0.92f },
                    color = EmeraldDarkText,
                    trackColor = BorderObsidian,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        }

        item {
            IbosCard(padding = 16.dp) {
                Text("Legal Filings", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hawker & Informal Trader Permit", style = MaterialTheme.typography.titleSmall, color = JetBlack)
                        Text("City of Johannesburg LED · Valid through Dec 2027", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                    EmeraldTag("Verified")
                }
                HorizontalDivider(color = BorderHairline, modifier = Modifier.padding(vertical = 10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SARS Turnover Exemption Status", style = MaterialTheme.typography.titleSmall, color = JetBlack)
                        Text("Section 12E SBC / Micro-Business band monitored", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                    AmberTag("Exempt Band")
                }
            }
        }

        item {
            IbosCard(padding = 16.dp) {
                Text("Commercial Formalization Roadmap", style = MaterialTheme.typography.titleMedium, color = JetBlack)
                Spacer(Modifier.height(10.dp))
                val stages = listOf(
                    Triple("1. Municipal LED Street Permit", "Trading stall registration complete", true),
                    Triple("2. SARS Micro-Business Tax Filing", "Automated ledger schedule enabled", true),
                    Triple("3. Commercial Bank Account Separation", "Business cash flow isolated from household", true),
                    Triple("4. CIPC Enterprise Incorporation", "Optional Pty (Ltd) registration for wholesale tenders", false)
                )
                stages.forEach { (title, sub, done) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (done) Emerald else MutedText,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = JetBlack)
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                    }
                    HorizontalDivider(color = BorderHairline)
                }
            }
        }

        item { Spacer(Modifier.height(40.dp)) }
    }
}
