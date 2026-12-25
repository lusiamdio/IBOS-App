package com.example.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CoinsLogoBadge
import com.example.ui.components.ConnectivityPill
import com.example.ui.screens.assistant.AssistantScreen
import com.example.ui.screens.capital.CapitalLoanWizardScreen
import com.example.ui.screens.compliance.ComplianceScreen
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.help.HelpScreen
import com.example.ui.screens.launch.AuthScreen
import com.example.ui.screens.launch.OnboardingWizardScreen
import com.example.ui.screens.launch.OpeningScreen
import com.example.ui.screens.ledger.LedgerScreen
import com.example.ui.screens.legal.LegalScreen
import com.example.ui.screens.pos.PosTerminalScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.stock.StockScreen
import com.example.ui.screens.tools.BusinessToolsScreen
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.monoNumericStyle
import com.example.ui.viewmodel.IbosViewModel
import com.example.util.deleteFirebaseAccountAndClearCredentials
import com.example.util.signOutGoogleAndLocal

private enum class AppGate {
    OPENING, AUTH, ONBOARDING, MAIN
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Default.Dashboard),
    TERMINAL("Terminal", Icons.Default.PointOfSale),
    STOCK("Stock", Icons.Default.Inventory2),
    LEDGER("Ledger", Icons.Default.AccountBalance),
    HELP("Help", Icons.AutoMirrored.Filled.HelpOutline)
}

private enum class SecondaryScreen {
    NONE, ASSISTANT, TOOLS, COMPLIANCE, CAPITAL, PROFILE, LEGAL
}

@Composable
fun IbosAppRoot(viewModel: IbosViewModel) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var gate by remember { mutableStateOf(AppGate.OPENING) }
    var currentTab by remember { mutableStateOf(MainTab.OVERVIEW) }
    var secondary by remember { mutableStateOf(SecondaryScreen.NONE) }
    var openTaxModalOnLedger by remember { mutableStateOf(false) }
    var allowSilentGoogleSignIn by remember { mutableStateOf(true) }
    var showPreAuthLegal by remember { mutableStateOf(false) }

    if (showPreAuthLegal) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            LegalScreen(onBack = { showPreAuthLegal = false })
        }
        return
    }

    AnimatedContent(
        targetState = gate,
        transitionSpec = {
            if (initialState == AppGate.AUTH && targetState == AppGate.ONBOARDING) {
                (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 6 } + fadeOut(tween(180)))
            } else if (initialState == AppGate.ONBOARDING && targetState == AppGate.AUTH) {
                (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 5 } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(180)))
            } else {
                (fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(300, easing = FastOutSlowInEasing))) togetherWith
                    fadeOut(tween(200))
            }
        },
        label = "app_gate_transition"
    ) { targetGate ->
        when (targetGate) {
            AppGate.OPENING -> {
                OpeningScreen(
                    onFinished = {
                        gate = if (!session.userId.isNullOrBlank() && session.keepActive) {
                            AppGate.MAIN
                        } else {
                            AppGate.AUTH
                        }
                    }
                )
            }

            AppGate.AUTH -> {
                AuthScreen(
                    authState = authState,
                    allowSilentGoogleSignIn = allowSilentGoogleSignIn,
                    onSignIn = { id, pin, keep ->
                        viewModel.signIn(id, pin, keep) {
                            allowSilentGoogleSignIn = true
                            currentTab = MainTab.OVERVIEW
                            secondary = SecondaryScreen.NONE
                            gate = AppGate.MAIN
                        }
                    },
                    onCreateAccount = { name, biz, phone, pin, cat ->
                        viewModel.createAccount(
                            fullName = name,
                            businessName = biz,
                            phone = phone,
                            email = "",
                            pin = pin,
                            category = cat,
                            onSuccess = {
                                allowSilentGoogleSignIn = true
                                currentTab = MainTab.OVERVIEW
                                secondary = SecondaryScreen.NONE
                                gate = AppGate.MAIN
                            }
                        )
                    },
                    onGoogleSignInSuccess = { uid, email, displayName, phone, keep ->
                        viewModel.completeGoogleSignIn(
                            uid = uid,
                            email = email,
                            displayName = displayName,
                            phone = phone,
                            keepActive = keep,
                            onSuccess = {
                                allowSilentGoogleSignIn = true
                                currentTab = MainTab.OVERVIEW
                                secondary = SecondaryScreen.NONE
                                gate = AppGate.MAIN
                            }
                        )
                    },
                    onGoogleLoadingChange = viewModel::setAuthLoading,
                    onGoogleAuthError = viewModel::setAuthError,
                    onOpenOnboarding = { gate = AppGate.ONBOARDING },
                    onOpenLegal = { showPreAuthLegal = true },
                    onReplayOpening = { gate = AppGate.OPENING },
                    onClearError = { viewModel.clearAuthError() }
                )
            }

            AppGate.ONBOARDING -> {
                OnboardingWizardScreen(
                    onBackToAuth = { gate = AppGate.AUTH },
                    onCompleteSetup = { owner, store, region, cat, turnover, floatZar, phone, pin ->
                        viewModel.createAccount(
                            fullName = owner,
                            businessName = store,
                            phone = phone,
                            email = "",
                            pin = pin,
                            category = cat,
                            region = region,
                            openingFloatZar = floatZar,
                            monthlyTurnoverEstZar = turnover,
                            onSuccess = {
                                currentTab = MainTab.OVERVIEW
                                secondary = SecondaryScreen.NONE
                                gate = AppGate.MAIN
                            }
                        )
                    }
                )
            }

            AppGate.MAIN -> {
                MainWorkspace(
                    viewModel = viewModel,
                    currentTab = currentTab,
                    secondary = secondary,
                    openTaxModalOnLedger = openTaxModalOnLedger,
                    onSelectTab = { currentTab = it },
                    onSelectSecondary = { secondary = it },
                    onOpenTaxModal = {
                        openTaxModalOnLedger = true
                        currentTab = MainTab.LEDGER
                    },
                    onConsumeTaxModalFlag = { openTaxModalOnLedger = false },
                    onSignOut = {
                        allowSilentGoogleSignIn = false
                        signOutGoogleAndLocal(context, coroutineScope) {
                            viewModel.signOut {
                                secondary = SecondaryScreen.NONE
                                gate = AppGate.AUTH
                            }
                        }
                    },
                    onDeleteAccount = {
                        allowSilentGoogleSignIn = false
                        deleteFirebaseAccountAndClearCredentials(context, coroutineScope) { error ->
                            if (error != null) {
                                viewModel.postBanner(error)
                            } else {
                                viewModel.deleteAccount {
                                    secondary = SecondaryScreen.NONE
                                    gate = AppGate.AUTH
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MainWorkspace(
    viewModel: IbosViewModel,
    currentTab: MainTab,
    secondary: SecondaryScreen,
    openTaxModalOnLedger: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onSelectSecondary: (SecondaryScreen) -> Unit,
    onOpenTaxModal: () -> Unit,
    onConsumeTaxModalFlag: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val loans by viewModel.loans.collectAsStateWithLifecycle()
    val stokvel by viewModel.stokvelContributions.collectAsStateWithLifecycle()
    val debtors by viewModel.debtors.collectAsStateWithLifecycle()
    val complianceItems by viewModel.complianceItems.collectAsStateWithLifecycle()
    val trustSummary by viewModel.trustSummary.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val cart by viewModel.cartQuantities.collectAsStateWithLifecycle()
    val customAmt by viewModel.customAmountZar.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val assistantMode by viewModel.assistantMode.collectAsStateWithLifecycle()
    val assistantLang by viewModel.assistantLanguage.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val assistantBusy by viewModel.assistantBusy.collectAsStateWithLifecycle()
    val assistantErr by viewModel.assistantError.collectAsStateWithLifecycle()

    val translateState by viewModel.translateState.collectAsStateWithLifecycle()
    val receiptState by viewModel.receiptState.collectAsStateWithLifecycle()
    val stockAuditState by viewModel.stockAuditState.collectAsStateWithLifecycle()
    val roadmapState by viewModel.roadmapState.collectAsStateWithLifecycle()
    val graphicState by viewModel.graphicState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    Scaffold(
        containerColor = AppBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = 86.dp)) },
        topBar = {
            AnimatedVisibility(
                visible = secondary == SecondaryScreen.NONE,
                enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { -it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { -it / 2 }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceWhite)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            CoinsLogoBadge(size = 34.dp, iconSize = 19.dp, cornerRadius = 10.dp)
                            Text(
                                "IBOS",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = JetBlack
                            )
                            ConnectivityPill(syncStatus)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSelectSecondary(SecondaryScreen.ASSISTANT) },
                                modifier = Modifier.testTag("topbar_assistant_button")
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = "Voice Assistant", tint = Obsidian)
                            }

                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = MutedSurface,
                                border = BorderStroke(1.dp, BorderHairline),
                                modifier = Modifier
                                    .clickable { onSelectSecondary(SecondaryScreen.PROFILE) }
                                    .padding(vertical = 2.dp)
                                    .testTag("topbar_operator_chip")
                            ) {
                                Text(
                                    text = profile?.operatorCode ?: "OP-44102",
                                    style = monoNumericStyle(11f, FontWeight.Bold),
                                    color = JetBlack,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }

                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("topbar_signout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = Obsidian)
                            }
                        }
                    }
                    HorizontalDivider(color = BorderHairline)
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .let { m -> if (secondary != SecondaryScreen.NONE) m.statusBarsPadding().navigationBarsPadding() else m }
        ) {
            AnimatedContent(
                targetState = secondary,
                transitionSpec = {
                    if (targetState != SecondaryScreen.NONE && initialState == SecondaryScreen.NONE) {
                        (slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 12 } + fadeIn(tween(220))) togetherWith
                            fadeOut(tween(160))
                    } else if (targetState == SecondaryScreen.NONE && initialState != SecondaryScreen.NONE) {
                        fadeIn(tween(220)) togetherWith
                            (slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 12 } + fadeOut(tween(160)))
                    } else {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                    }
                },
                label = "secondary_screen_transition"
            ) { targetSecondary ->
                when (targetSecondary) {
                    SecondaryScreen.NONE -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    val forward = targetState.ordinal >= initialState.ordinal
                                    val enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                                        if (forward) it / 8 else -it / 8
                                    } + fadeIn(tween(200))
                                    val exit = slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) {
                                        if (forward) -it / 10 else it / 10
                                    } + fadeOut(tween(140))
                                    enter togetherWith exit
                                },
                                label = "main_tab_transition"
                            ) { tab ->
                                when (tab) {
                                    MainTab.OVERVIEW -> DashboardScreen(
                                        profile = profile,
                                        metrics = metrics,
                                        debtors = debtors,
                                        onNavigateTerminal = { onSelectTab(MainTab.TERMINAL) },
                                        onNavigateStock = { onSelectTab(MainTab.STOCK) },
                                        onNavigateLedgerTax = onOpenTaxModal,
                                        onNavigateCompliance = { onSelectSecondary(SecondaryScreen.COMPLIANCE) },
                                        onNavigateCapital = { onSelectSecondary(SecondaryScreen.CAPITAL) },
                                        onNavigateAssistant = { onSelectSecondary(SecondaryScreen.ASSISTANT) },
                                        onNavigateTools = { onSelectSecondary(SecondaryScreen.TOOLS) },
                                        onLogExpense = viewModel::logExpense,
                                        onAddDebtor = viewModel::addDebtor,
                                        onSettleDebtor = viewModel::settleDebtor
                                    )

                                    MainTab.TERMINAL -> PosTerminalScreen(
                                        profile = profile,
                                        inventory = inventory,
                                        cartQuantities = cart,
                                        customAmountZar = customAmt,
                                        currency = currency,
                                        onCurrencyChange = viewModel::toggleCurrency,
                                        onAddToCart = viewModel::addToCart,
                                        onDecrementFromCart = viewModel::decrementFromCart,
                                        onAddQuickDenomination = viewModel::addQuickDenomination,
                                        onSetCustomAmountZar = viewModel::setCustomAmountZar,
                                        onClearCart = viewModel::clearCart,
                                        onSettleSale = viewModel::settleSale
                                    )

                                    MainTab.STOCK -> StockScreen(
                                        profile = profile,
                                        inventory = inventory,
                                        metrics = metrics,
                                        onAddSku = viewModel::addSku,
                                        onLoadSampleInventory = viewModel::loadSampleInventory
                                    )

                                    MainTab.LEDGER -> LedgerScreen(
                                        profile = profile,
                                        metrics = metrics,
                                        trustSummary = trustSummary,
                                        sales = sales,
                                        expenses = expenses,
                                        loans = loans,
                                        stokvelContributions = stokvel,
                                        openTaxModalInitially = openTaxModalOnLedger,
                                        onConsumeTaxModalFlag = onConsumeTaxModalFlag,
                                        onNavigateCapital = { onSelectSecondary(SecondaryScreen.CAPITAL) },
                                        onLogExpense = viewModel::logExpense,
                                        onContributeStokvel = { viewModel.contributeStokvel(1250.0, "Oct 2026") }
                                    )

                                    MainTab.HELP -> HelpScreen()
                                }
                            }

                            // Floating Rounded Bottom Navigation Bar pinned independently of tab slides
                            FloatingBottomNav(
                                currentTab = currentTab,
                                onSelectTab = onSelectTab,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }

                    SecondaryScreen.ASSISTANT -> AssistantScreen(
                        mode = assistantMode,
                        language = assistantLang,
                        messages = chatMessages,
                        isBusy = assistantBusy,
                        errorMessage = assistantErr,
                        onBack = { onSelectSecondary(SecondaryScreen.NONE) },
                        onModeChange = viewModel::setAssistantMode,
                        onLanguageChange = viewModel::setAssistantLanguage,
                        onSendPrompt = viewModel::sendAssistantPrompt
                    )

                    SecondaryScreen.TOOLS -> BusinessToolsScreen(
                        translateState = translateState,
                        receiptState = receiptState,
                        stockAuditState = stockAuditState,
                        roadmapState = roadmapState,
                        graphicState = graphicState,
                        onBack = { onSelectSecondary(SecondaryScreen.NONE) },
                        onTranslate = viewModel::runTranslate,
                        onScanReceipt = viewModel::runReceiptScan,
                        onSaveReceiptExpense = { vendor, total, notes ->
                            viewModel.logExpense("Invoice: $vendor", "Stock Restock", total, notes)
                        },
                        onAnalyzeShelfFrames = viewModel::runShelfVideoAudit,
                        onGenerateRoadmap = viewModel::runGrowthRoadmap,
                        onGenerateGraphic = viewModel::runStorefrontGraphic
                    )

                    SecondaryScreen.COMPLIANCE -> ComplianceScreen(
                        profile = profile,
                        items = complianceItems,
                        onBack = { onSelectSecondary(SecondaryScreen.NONE) },
                        onUpdateMilestone = viewModel::updateComplianceMilestone
                    )

                    SecondaryScreen.CAPITAL -> CapitalLoanWizardScreen(
                        metrics = metrics,
                        trustSummary = trustSummary,
                        onBack = { onSelectSecondary(SecondaryScreen.NONE) },
                        onSubmit = { amt, purpose, days, repType, voicePath ->
                            viewModel.submitLoan(amt, purpose, days, repType, voicePath) {
                                onSelectSecondary(SecondaryScreen.NONE)
                                onSelectTab(MainTab.LEDGER)
                            }
                        }
                    )

                    SecondaryScreen.PROFILE -> ProfileScreen(
                        profile = profile,
                        onBack = { onSelectSecondary(SecondaryScreen.NONE) },
                        onSave = viewModel::updateProfile,
                        onOpenLegal = { onSelectSecondary(SecondaryScreen.LEGAL) },
                        onSignOut = onSignOut,
                        onDeleteAccount = onDeleteAccount
                    )

                    SecondaryScreen.LEGAL -> LegalScreen(
                        onBack = { onSelectSecondary(SecondaryScreen.PROFILE) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomNav(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderHairline),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val bgColor by animateColorAsState(
                    targetValue = if (selected) Obsidian else Color.Transparent,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    label = "nav_pill_bg"
                )
                val contentTint by animateColorAsState(
                    targetValue = if (selected) SurfaceWhite else MutedText,
                    animationSpec = tween(180),
                    label = "nav_pill_tint"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "nav_icon_scale"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bgColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(vertical = 9.dp)
                        .testTag("nav_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = contentTint,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = contentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
