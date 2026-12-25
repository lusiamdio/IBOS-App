package com.example.ui.screens.launch

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.BusinessCategory
import com.example.ui.components.CoinsLogoBadge
import com.example.ui.components.IbosCard
import com.example.ui.components.RoseTag
import com.example.ui.components.SegmentedToggle
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.AuthUiState
import com.example.util.attemptSilentGoogleSignIn
import com.example.util.onGoogleSignInClicked

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    authState: AuthUiState,
    allowSilentGoogleSignIn: Boolean,
    onSignIn: (identifier: String, pin: String, keepActive: Boolean) -> Unit,
    onCreateAccount: (fullName: String, businessName: String, phone: String, pin: String, category: String) -> Unit,
    onGoogleSignInSuccess: (uid: String, email: String, displayName: String, phone: String, keepActive: Boolean) -> Unit,
    onGoogleLoadingChange: (Boolean) -> Unit,
    onGoogleAuthError: (String) -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenLegal: () -> Unit = {},
    onReplayOpening: () -> Unit,
    onClearError: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Create Account

    // Sign In fields
    var identifier by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var keepActive by remember { mutableStateOf(true) }

    // Create Account fields
    var fullName by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var mobilePhone by remember { mutableStateOf("") }
    var createPin by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(BusinessCategory.SPAZA) }
    var categoryExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(allowSilentGoogleSignIn) {
        if (allowSilentGoogleSignIn) {
            withFrameNanos { }
            delay(350L)
            val existingGoogleUser = attemptSilentGoogleSignIn(context)
            if (existingGoogleUser != null) {
                onGoogleSignInSuccess(
                    existingGoogleUser.uid,
                    existingGoogleUser.email.orEmpty(),
                    existingGoogleUser.displayName.orEmpty(),
                    existingGoogleUser.phoneNumber.orEmpty(),
                    keepActive
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .drawWithCache {
                val topHalo = Brush.radialGradient(
                    colors = listOf(Obsidian.copy(alpha = 0.055f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.14f),
                    radius = size.minDimension * 0.72f
                )
                onDrawBehind {
                    drawRect(brush = topHalo)
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))

        // Header logo + wordmark
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CoinsLogoBadge(size = 46.dp, iconSize = 26.dp, cornerRadius = 13.dp)
            Column {
                Text(
                    text = "IBOS",
                    style = MaterialTheme.typography.headlineLarge,
                    color = JetBlack
                )
                Text(
                    text = "Merchant Terminal",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedText
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        IbosCard(
            modifier = Modifier.widthIn(max = 460.dp),
            padding = 20.dp,
            cornerRadius = 20.dp
        ) {
            SegmentedToggle(
                options = listOf("Sign In", "Create Account"),
                selectedIndex = activeTab,
                onSelect = {
                    activeTab = it
                    onClearError()
                }
            )

            Spacer(Modifier.height(18.dp))

            if (authState.errorMessage != null) {
                RoseTag(text = authState.errorMessage)
                Spacer(Modifier.height(12.dp))
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                        if (forward) it / 8 else -it / 8
                    } + fadeIn(tween(200))
                    val exit = slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) {
                        if (forward) -it / 10 else it / 10
                    } + fadeOut(tween(140))
                    (enter togetherWith exit) using SizeTransform(clip = false)
                },
                label = "auth_tab_transition"
            ) { tab ->
                Column {
                    if (tab == 0) {
                OutlinedTextField(
                    value = identifier,
                    onValueChange = {
                        identifier = it
                        onClearError()
                    },
                    label = { Text("Mobile Number or Email") },
                    placeholder = { Text("name@business.co.za") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_identifier_input")
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { ch -> ch.isDigit() }.take(6)
                        onClearError()
                    },
                    label = { Text("Operator Passcode / PIN") },
                    placeholder = { Text("4-digit PIN") },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                imageVector = if (showPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPin) "Hide PIN" else "Show PIN"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_pin_input")
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { keepActive = !keepActive }
                    ) {
                        Checkbox(
                            checked = keepActive,
                            onCheckedChange = { keepActive = it },
                            colors = CheckboxDefaults.colors(checkedColor = Obsidian)
                        )
                        Text(
                            text = "Keep terminal active",
                            style = MaterialTheme.typography.bodySmall,
                            color = JetBlack
                        )
                    }

                    TextButton(onClick = onOpenOnboarding) {
                        Text(
                            text = "Need guided setup?",
                            style = MaterialTheme.typography.labelLarge,
                            color = Obsidian
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = { onSignIn(identifier, pin, keepActive) },
                    enabled = !authState.isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Obsidian, contentColor = SurfaceWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_button")
                ) {
                    if (authState.isLoading) {
                        CircularProgressIndicator(
                            color = SurfaceWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text("Sign In", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Operator Full Name") },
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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = mobilePhone,
                        onValueChange = { mobilePhone = it },
                        label = { Text("Mobile Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = createPin,
                        onValueChange = { createPin = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("4-Digit PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedCategory.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Business Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoryExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        BusinessCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(cat.displayName, style = MaterialTheme.typography.bodyMedium, color = JetBlack)
                                        Text(cat.description, style = MaterialTheme.typography.bodySmall, color = MutedText)
                                    }
                                },
                                onClick = {
                                    selectedCategory = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        onCreateAccount(
                            fullName,
                            businessName,
                            mobilePhone,
                            createPin,
                            selectedCategory.displayName
                        )
                    },
                    enabled = !authState.isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Obsidian, contentColor = SurfaceWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_account_button")
                ) {
                    if (authState.isLoading) {
                        CircularProgressIndicator(
                            color = SurfaceWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text("Create Account", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = BorderHairline)
                Text(
                    text = "OR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedText
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = BorderHairline)
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    onClearError()
                    onGoogleSignInClicked(
                        context = context,
                        coroutineScope = coroutineScope,
                        onLoadingChange = onGoogleLoadingChange,
                        onSuccess = { user ->
                            onGoogleSignInSuccess(
                                user.uid,
                                user.email.orEmpty(),
                                user.displayName.orEmpty(),
                                user.phoneNumber.orEmpty(),
                                keepActive
                            )
                        },
                        onError = onGoogleAuthError
                    )
                },
                enabled = !authState.isLoading,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = SurfaceWhite,
                    contentColor = JetBlack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("google_sign_in_button")
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_google_g),
                    contentDescription = "Google logo",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Continue with Google",
                    fontWeight = FontWeight.SemiBold,
                    color = JetBlack
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = "Informal Business Operating System · Republic of South Africa",
            style = MaterialTheme.typography.bodySmall,
            color = MutedText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onOpenLegal, modifier = Modifier.testTag("auth_legal_button")) {
            Text(
                text = "Privacy Policy, Terms & Disclosures",
                style = MaterialTheme.typography.labelMedium,
                color = Obsidian
            )
        }
        TextButton(onClick = onReplayOpening) {
            Text(
                text = "Replay Opening Animation (6s)",
                style = MaterialTheme.typography.bodySmall,
                color = MutedText
            )
        }
    }
}
