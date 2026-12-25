package com.example.ui.screens.launch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.BusinessCategory
import com.example.domain.model.TownshipRegion
import com.example.domain.tax.SarsTaxEngine
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import com.example.ui.components.AmberTag
import com.example.ui.components.CoinsLogoBadge
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.IbosHeroCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingWizardScreen(
    onBackToAuth: () -> Unit,
    onCompleteSetup: (
        fullName: String,
        businessName: String,
        region: String,
        category: String,
        monthlyTurnoverZar: Double,
        openingFloatZar: Double,
        phone: String,
        pin: String
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var storeName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var region by remember { mutableStateOf(TownshipRegion.SOWETO) }
    var regionExpanded by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf(BusinessCategory.SPAZA) }
    var categoryExpanded by remember { mutableStateOf(false) }

    var monthlyTurnover by remember { mutableFloatStateOf(25000f) }
    var openingFloatText by remember { mutableStateOf("1000") }

    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    val previewOpCode = remember { CurrencyUtils.generateOperatorCode() }

    BackHandler {
        if (step > 1) step -= 1 else onBackToAuth()
    }

    val taxPreview = remember(monthlyTurnover) {
        SarsTaxEngine.calculateTurnoverTax(monthlyTurnover.toDouble())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 520.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { if (step > 1) step -= 1 else onBackToAuth() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Step $step of 3",
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (i in 1..3) {
                        val width by animateDpAsState(
                            targetValue = if (i == step) 22.dp else 7.dp,
                            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
                            label = "onboarding_dot_width"
                        )
                        val color by animateColorAsState(
                            targetValue = if (i <= step) Obsidian else BorderHairline,
                            animationSpec = tween(220),
                            label = "onboarding_dot_color"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enter = slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) {
                        if (forward) it / 6 else -it / 6
                    } + fadeIn(tween(220))
                    val exit = slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) {
                        if (forward) -it / 8 else it / 8
                    } + fadeOut(tween(150))
                    (enter togetherWith exit) using SizeTransform(clip = false)
                },
                label = "onboarding_step_transition"
            ) { currentStep ->
                Column {
                    when (currentStep) {
                1 -> {
                    Text("Business Identity", style = MaterialTheme.typography.headlineLarge, color = JetBlack)
                    Spacer(Modifier.height(4.dp))
                    Text("Configure your merchant profile for receipts and SARS filings.", style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    Spacer(Modifier.height(20.dp))

                    IbosCard(padding = 18.dp) {
                        OutlinedTextField(
                            value = storeName,
                            onValueChange = { storeName = it },
                            label = { Text("Store / Trading Name") },
                            placeholder = { Text("e.g. Mokoena Fresh Market") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text("Owner Full Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))

                        ExposedDropdownMenuBox(expanded = regionExpanded, onExpandedChange = { regionExpanded = it }) {
                            OutlinedTextField(
                                value = region.displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Township / Location") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(regionExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = regionExpanded, onDismissRequest = { regionExpanded = false }) {
                                TownshipRegion.entries.forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text(r.displayName) },
                                        onClick = {
                                            region = r
                                            regionExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = it }) {
                            OutlinedTextField(
                                value = category.displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Business Category") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoryExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                                BusinessCategory.entries.forEach { c ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(c.displayName, color = JetBlack)
                                                Text(c.description, style = MaterialTheme.typography.bodySmall, color = MutedText)
                                            }
                                        },
                                        onClick = {
                                            category = c
                                            categoryExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Text("SARS Turnover & Float", style = MaterialTheme.typography.headlineLarge, color = JetBlack)
                    Spacer(Modifier.height(4.dp))
                    Text("Estimate monthly turnover to preview Micro-Business tax thresholds.", style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    Spacer(Modifier.height(20.dp))

                    IbosCard(padding = 18.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Est. Monthly Turnover", style = MaterialTheme.typography.titleSmall, color = MutedText)
                            Text(
                                CurrencyUtils.formatMoney(monthlyTurnover.toDouble(), CurrencyCode.ZAR),
                                style = monoNumericStyle(18f, FontWeight.Bold),
                                color = JetBlack
                            )
                        }
                        Slider(
                            value = monthlyTurnover,
                            onValueChange = { monthlyTurnover = it },
                            valueRange = 5000f..85000f,
                            steps = 15,
                            colors = SliderDefaults.colors(thumbColor = Obsidian, activeTrackColor = Obsidian)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("R 5,000/mo", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            Text("R 85,000/mo", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }

                        Spacer(Modifier.height(16.dp))

                        IbosHeroCard(padding = 16.dp) {
                            AmberTag("SARS Micro-Business Turnover Tax", darkSurface = true)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Annualized: ${CurrencyUtils.formatMoney(taxPreview.annualTurnover, CurrencyCode.ZAR)}",
                                style = monoNumericStyle(13f, FontWeight.Medium),
                                color = SubtleText
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${CurrencyUtils.formatMoney(taxPreview.annualTax, CurrencyCode.ZAR)} / yr",
                                style = monoNumericStyle(24f, FontWeight.Bold),
                                color = AmberGold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = taxPreview.bracketLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = SurfaceWhite.copy(alpha = 0.8f)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        OutlinedTextField(
                            value = openingFloatText,
                            onValueChange = { openingFloatText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Starting Cash Float in Drawer (ZAR)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                3 -> {
                    Text("Terminal Security", style = MaterialTheme.typography.headlineLarge, color = JetBlack)
                    Spacer(Modifier.height(4.dp))
                    Text("Preview your digital operator pass and secure your terminal PIN.", style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    Spacer(Modifier.height(20.dp))

                    IbosHeroCard(padding = 20.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CoinsLogoBadge(size = 40.dp, iconSize = 22.dp)
                                Column {
                                    Text(
                                        text = storeName.ifBlank { "Your Trading Store" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SurfaceWhite
                                    )
                                    Text(
                                        text = "${ownerName.ifBlank { "Operator" }} · ${region.displayName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SubtleText
                                    )
                                }
                            }
                            EmeraldTag(previewOpCode, darkSurface = true)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Category: ${category.displayName}  ·  Float: ${CurrencyUtils.formatMoney(openingFloatText.toDoubleOrNull() ?: 500.0, CurrencyCode.ZAR)}",
                            style = monoNumericStyle(11f, FontWeight.Medium),
                            color = AmberGold
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    IbosCard(padding = 18.dp) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Mobile Phone (WhatsApp / Receipts)") },
                            placeholder = { Text("+27 82 000 0000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("4-Digit Terminal PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 1) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < 3) {
                            step += 1
                        } else {
                            onCompleteSetup(
                                ownerName.ifBlank { "IBOS Merchant" },
                                storeName.ifBlank { "IBOS Trading Store" },
                                region.displayName,
                                category.displayName,
                                monthlyTurnover.toDouble(),
                                openingFloatText.toDoubleOrNull() ?: 500.0,
                                phone,
                                pin.ifBlank { "1234" }
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Obsidian, contentColor = SurfaceWhite),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                ) {
                    Text(if (step < 3) "Continue" else "Complete Setup", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
