package com.example.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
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
    NONE, ASSISTANT, TOOLS, COMPLIANCE, CAPITAL, PROFILE
}

@Composable
fun IbosAppRoot(viewModel: IbosViewModel) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val loans by viewModel.loans.collectAsStateWithLifecycle()
    val stokvel by viewModel.stokvelContributions.collectAsStateWithLifecycle()
    val debtors by viewModel.debtors.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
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

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var gate by remember { mutableStateOf(AppGate.OPENING) }
    var currentTab by remember { mutableStateOf(MainTab.OVERVIEW) }
    var secondary by remember { mutableStateOf(SecondaryScreen.NONE) }
    var openTaxModalOnLedger by remember { mutableStateOf(false) }
    var allowSilentGoogleSignIn by remember { mutableStateOf(true) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    when (gate) {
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
            Scaffold(
                containerColor = AppBackground,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = 84.dp)) },
                topBar = {
                    if (secondary == SecondaryScreen.NONE) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceWhite)
                                .statusBarsPadding()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CoinsLogoBadge(size = 32.dp, iconSize = 18.dp, cornerRadius = 9.dp)
                                    Text("IBOS", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = JetBlack)
                                    ConnectivityPill(syncStatus)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { secondary = SecondaryScreen.ASSISTANT },
                                        modifier = Modifier.testTag("topbar_assistant_button")
                                    ) {
                                        Icon(Icons.Default.Mic, contentDescription = "Voice Assistant", tint = Obsidian)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MutedSurface,
                                        border = BorderStroke(1.dp, BorderHairline),
                                        modifier = Modifier
                                            .clickable { secondary = SecondaryScreen.PROFILE }
                                            .padding(vertical = 2.dp)
                                            .testTag("topbar_operator_chip")
                                    ) {
                                        Text(
                                            text = profile?.operatorCode ?: "OP-44102",
                                            style = monoNumericStyle(11f, FontWeight.Bold),
                                            color = JetBlack,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            allowSilentGoogleSignIn = false
                                            signOutGoogleAndLocal(context, coroutineScope) {
                                                viewModel.signOut {
                                                    secondary = SecondaryScreen.NONE
                                                    gate = AppGate.AUTH
                                                }
                                            }
                                        },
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
                    when (secondary) {
                        SecondaryScreen.NONE -> {
                            when (currentTab) {
                                MainTab.OVERVIEW -> DashboardScreen(
                                    profile = profile,
                                    metrics = metrics,
                                    debtors = debtors,
                                    onNavigateTerminal = { currentTab = MainTab.TERMINAL },
                                    onNavigateStock = { currentTab = MainTab.STOCK },
                                    onNavigateLedgerTax = {
                                        openTaxModalOnLedger = true
                                        currentTab = MainTab.LEDGER
                                    },
                                    onNavigateCompliance = { secondary = SecondaryScreen.COMPLIANCE },
                                    onNavigateCapital = { secondary = SecondaryScreen.CAPITAL },
                                    onNavigateAssistant = { secondary = SecondaryScreen.ASSISTANT },
                                    onNavigateTools = { secondary = SecondaryScreen.TOOLS },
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
                                    onAddSku = viewModel::addSku
                                )

                                MainTab.LEDGER -> LedgerScreen(
                                    profile = profile,
                                    metrics = metrics,
                                    sales = sales,
                                    expenses = expenses,
                                    loans = loans,
                                    stokvelContributions = stokvel,
                                    openTaxModalInitially = openTaxModalOnLedger,
                                    onConsumeTaxModalFlag = { openTaxModalOnLedger = false },
                                    onNavigateCapital = { secondary = SecondaryScreen.CAPITAL },
                                    onLogExpense = viewModel::logExpense,
                                    onContributeStokvel = { viewModel.contributeStokvel(1250.0, "Oct 2026") }
                                )

                                MainTab.HELP -> HelpScreen()
                            }

                            // Floating Rounded Bottom Navigation Bar respecting system navigation bars
                            FloatingBottomNav(
                                currentTab = currentTab,
                                onSelectTab = { currentTab = it },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }

                        SecondaryScreen.ASSISTANT -> AssistantScreen(
                            mode = assistantMode,
                            language = assistantLang,
                            messages = chatMessages,
                            isBusy = assistantBusy,
                            errorMessage = assistantErr,
                            onBack = { secondary = SecondaryScreen.NONE },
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
                            onBack = { secondary = SecondaryScreen.NONE },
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
                            onBack = { secondary = SecondaryScreen.NONE }
                        )

                        SecondaryScreen.CAPITAL -> CapitalLoanWizardScreen(
                            metrics = metrics,
                            onBack = { secondary = SecondaryScreen.NONE },
                            onSubmit = { amt, purpose, days, repType, voicePath ->
                                viewModel.submitLoan(amt, purpose, days, repType, voicePath) {
                                    secondary = SecondaryScreen.NONE
                                    currentTab = MainTab.LEDGER
                                }
                            }
                        )

                        SecondaryScreen.PROFILE -> ProfileScreen(
                            profile = profile,
                            onBack = { secondary = SecondaryScreen.NONE },
                            onSave = viewModel::updateProfile,
                            onSignOut = {
                                allowSilentGoogleSignIn = false
                                signOutGoogleAndLocal(context, coroutineScope) {
                                    viewModel.signOut {
                                        secondary = SecondaryScreen.NONE
                                        gate = AppGate.AUTH
                                    }
                                }
                            }
                        )
                    }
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
        shape = RoundedCornerShape(22.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderHairline),
        shadowElevation = 10.dp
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) Obsidian else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 8.dp)
                        .testTag("nav_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) SurfaceWhite else MutedText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) SurfaceWhite else MutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
