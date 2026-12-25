package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.ComplianceItemEntity
import com.example.data.local.DebtorEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.InventoryEntity
import com.example.data.local.LoanEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.SaleEntity
import com.example.data.local.StokvelContributionEntity
import com.example.data.remote.GeminiAiRepository
import com.example.data.repository.IbosRepository
import com.example.domain.model.AssistantLanguage
import com.example.domain.model.AssistantMode
import com.example.domain.model.BusinessGrowthRoadmap
import com.example.domain.model.ChatMessage
import com.example.domain.model.ScannedReceiptResult
import com.example.domain.model.StockAuditItem
import com.example.domain.model.SyncStatus
import com.example.domain.model.TrustScoreEngine
import com.example.domain.model.TrustScoreSummary
import com.example.domain.tax.SarsSbcTaxResult
import com.example.domain.tax.SarsTaxEngine
import com.example.domain.util.CurrencyCode
import com.example.domain.util.CurrencyUtils
import com.example.sync.NetworkMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class IbosDashboardMetrics(
    val totalRevenueZar: Double = 0.0,
    val totalExpensesZar: Double = 0.0,
    val netOperatingMarginZar: Double = 0.0,
    val taxResult: SarsSbcTaxResult = SarsTaxEngine.calculateSbcTax(0.0),
    val operatingMarginPct: Double = 0.0,
    val inventoryValuationZar: Double = 0.0,
    val avgMarginSpreadPct: Double = 0.0,
    val lowStockCount: Int = 0,
    val totalDebtorsZar: Double = 0.0
)

@OptIn(ExperimentalCoroutinesApi::class)
class IbosViewModel(
    private val repository: IbosRepository,
    private val aiRepository: GeminiAiRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    val session = repository.sessionFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        com.example.data.local.SessionState()
    )

    val activeUserId: StateFlow<String?> = session
        .combine(MutableStateFlow(Unit)) { s, _ -> s.userId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val profile: StateFlow<ProfileEntity?> = activeUserId
        .flatMapLatest { uid -> if (uid.isNullOrBlank()) flowOf(null) else repository.observeProfile(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val inventory: StateFlow<List<InventoryEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeInventory(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sales: StateFlow<List<SaleEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeSales(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeExpenses(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loans: StateFlow<List<LoanEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeLoans(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stokvelContributions: StateFlow<List<StokvelContributionEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeStokvel(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debtors: StateFlow<List<DebtorEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeDebtors(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val complianceItems: StateFlow<List<ComplianceItemEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeCompliance(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trustSummary: StateFlow<TrustScoreSummary> = combine(
        combine(sales, expenses, inventory) { s, e, i -> Triple(s, e, i) },
        combine(debtors, stokvelContributions, complianceItems) { d, st, c -> Triple(d, st, c) }
    ) { (sList, eList, iList), (dList, stList, cList) ->
        TrustScoreEngine.calculate(
            salesCount = sList.size,
            totalRevenueZar = sList.sumOf { it.totalZar },
            expenseCount = eList.size,
            inventoryCount = iList.size,
            settledDebtorsCount = dList.count { it.settled },
            totalDebtorsCount = dList.size,
            stokvelContributionCount = stList.size,
            complianceCompleted = cList.count { it.completed },
            complianceTotal = cList.size
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TrustScoreEngine.calculate(0, 0.0, 0, 0, 0, 0, 0, 0, 0)
    )

    val syncStatus: StateFlow<SyncStatus> = combine(
        networkMonitor.isOnline,
        repository.pendingSyncCount
    ) { online, pending ->
        when {
            !online -> SyncStatus.OFFLINE
            pending > 0 -> SyncStatus.SYNCING
            else -> SyncStatus.CONNECTED
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncStatus.CONNECTED)

    val metrics: StateFlow<IbosDashboardMetrics> = combine(
        sales, expenses, inventory, debtors
    ) { sList, eList, iList, dList ->
        val rev = sList.sumOf { it.totalZar }
        val exp = eList.sumOf { it.amountZar }
        val net = rev - exp
        val tax = SarsTaxEngine.calculateSbcTax(net)
        val marginPct = if (rev > 0.0) (net / rev) * 100.0 else 0.0
        val invVal = iList.sumOf { it.costPriceZar * it.quantity }
        val margins = iList.filter { it.sellingPriceZar > 0.0 }.map {
            ((it.sellingPriceZar - it.costPriceZar) / it.sellingPriceZar) * 100.0
        }
        val avgSpread = if (margins.isNotEmpty()) margins.average() else 0.0
        val lowCount = iList.count { it.lowStockThreshold > 0 && it.quantity <= it.lowStockThreshold }
        val debtTotal = dList.filter { !it.settled }.sumOf { it.amountZar }
        IbosDashboardMetrics(
            totalRevenueZar = rev,
            totalExpensesZar = exp,
            netOperatingMarginZar = net,
            taxResult = tax,
            operatingMarginPct = marginPct,
            inventoryValuationZar = invVal,
            avgMarginSpreadPct = avgSpread,
            lowStockCount = lowCount,
            totalDebtorsZar = debtTotal
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IbosDashboardMetrics())

    // Auth state
    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    // Terminal cart state
    private val _cartQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cartQuantities: StateFlow<Map<String, Int>> = _cartQuantities.asStateFlow()

    private val _customAmountZar = MutableStateFlow(0.0)
    val customAmountZar: StateFlow<Double> = _customAmountZar.asStateFlow()

    private val _currency = MutableStateFlow(CurrencyCode.ZAR)
    val currency: StateFlow<CurrencyCode> = _currency.asStateFlow()

    private val _lastCompletedSale = MutableStateFlow<SaleEntity?>(null)
    val lastCompletedSale: StateFlow<SaleEntity?> = _lastCompletedSale.asStateFlow()

    // Assistant state
    private val _assistantMode = MutableStateFlow(AssistantMode.GENERAL)
    val assistantMode: StateFlow<AssistantMode> = _assistantMode.asStateFlow()

    private val _assistantLanguage = MutableStateFlow(AssistantLanguage.EN)
    val assistantLanguage: StateFlow<AssistantLanguage> = _assistantLanguage.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _assistantBusy = MutableStateFlow(false)
    val assistantBusy: StateFlow<Boolean> = _assistantBusy.asStateFlow()

    private val _assistantError = MutableStateFlow<String?>(null)
    val assistantError: StateFlow<String?> = _assistantError.asStateFlow()

    // Tools states
    private val _translateState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val translateState: StateFlow<AiTaskState<String>> = _translateState.asStateFlow()

    private val _receiptState = MutableStateFlow<AiTaskState<ScannedReceiptResult>>(AiTaskState.Idle)
    val receiptState: StateFlow<AiTaskState<ScannedReceiptResult>> = _receiptState.asStateFlow()

    private val _stockAuditState = MutableStateFlow<AiTaskState<List<StockAuditItem>>>(AiTaskState.Idle)
    val stockAuditState: StateFlow<AiTaskState<List<StockAuditItem>>> = _stockAuditState.asStateFlow()

    private val _roadmapState = MutableStateFlow<AiTaskState<BusinessGrowthRoadmap>>(AiTaskState.Idle)
    val roadmapState: StateFlow<AiTaskState<BusinessGrowthRoadmap>> = _roadmapState.asStateFlow()

    private val _graphicState = MutableStateFlow<AiTaskState<Bitmap>>(AiTaskState.Idle)
    val graphicState: StateFlow<AiTaskState<Bitmap>> = _graphicState.asStateFlow()

    // Toast/snackbar event message
    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val uid = repository.getActiveUserId()
            if (!uid.isNullOrBlank()) {
                repository.ensureComplianceInitialized(uid)
            }
        }
    }

    fun clearBanner() { _statusBanner.value = null }
    fun postBanner(msg: String) { _statusBanner.value = msg }

    fun clearAuthError() { _authState.value = _authState.value.copy(errorMessage = null) }

    fun setAuthLoading(isLoading: Boolean) {
        _authState.value = _authState.value.copy(isLoading = isLoading)
    }

    fun setAuthError(message: String) {
        _authState.value = AuthUiState(isLoading = false, errorMessage = message)
    }

    fun signIn(identifier: String, pin: String, keepActive: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authState.value = AuthUiState(isLoading = true)
            val result = repository.signIn(identifier, pin, keepActive)
            if (result.isSuccess) {
                _authState.value = AuthUiState(isLoading = false)
                onSuccess()
            } else {
                _authState.value = AuthUiState(isLoading = false, errorMessage = result.exceptionOrNull()?.message)
            }
        }
    }

    fun createAccount(
        fullName: String,
        businessName: String,
        phone: String,
        email: String,
        pin: String,
        category: String,
        region: String = "Soweto",
        openingFloatZar: Double = 500.0,
        monthlyTurnoverEstZar: Double = 25000.0,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _authState.value = AuthUiState(isLoading = true)
            val result = repository.createAccount(
                fullName, businessName, phone, email, pin, category, region, openingFloatZar, monthlyTurnoverEstZar
            )
            if (result.isSuccess) {
                _authState.value = AuthUiState(isLoading = false)
                onSuccess()
            } else {
                _authState.value = AuthUiState(isLoading = false, errorMessage = result.exceptionOrNull()?.message)
            }
        }
    }

    fun completeGoogleSignIn(
        uid: String,
        email: String,
        displayName: String,
        phone: String,
        keepActive: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _authState.value = AuthUiState(isLoading = true)
            val result = repository.signInWithGoogle(uid, email, displayName, phone, keepActive)
            if (result.isSuccess) {
                _authState.value = AuthUiState(isLoading = false)
                onSuccess()
            } else {
                _authState.value = AuthUiState(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Could not complete Google Sign-In."
                )
            }
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            repository.signOut()
            clearCart()
            _chatMessages.value = emptyList()
            onSignedOut()
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        val uid = activeUserId.value ?: run {
            onDeleted()
            return
        }
        viewModelScope.launch {
            repository.deleteAccount(uid)
            clearCart()
            _chatMessages.value = emptyList()
            postBanner("Account and local records permanently deleted")
            onDeleted()
        }
    }

    fun updateComplianceMilestone(
        itemId: String,
        completed: Boolean,
        referenceNumber: String,
        expiryLabel: String
    ) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.updateComplianceMilestone(uid, itemId, completed, referenceNumber, expiryLabel)
        }
    }

    fun loadSampleInventory() {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.loadSampleInventory(uid)
            postBanner("Sample catalog items added — edit or remove anytime")
        }
    }

    fun updateProfile(fullName: String, businessName: String, phone: String) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.updateProfile(uid, fullName, businessName, phone)
            postBanner("Profile saved & queued for sync")
        }
    }

    // Cart operations
    fun addToCart(skuId: String) {
        val current = _cartQuantities.value.toMutableMap()
        current[skuId] = (current[skuId] ?: 0) + 1
        _cartQuantities.value = current
    }

    fun decrementFromCart(skuId: String) {
        val current = _cartQuantities.value.toMutableMap()
        val next = (current[skuId] ?: 0) - 1
        if (next <= 0) current.remove(skuId) else current[skuId] = next
        _cartQuantities.value = current
    }

    fun addQuickDenomination(amountZar: Double) {
        _customAmountZar.value = (_customAmountZar.value + amountZar).coerceAtLeast(0.0)
    }

    fun setCustomAmountZar(amountZar: Double) {
        _customAmountZar.value = amountZar.coerceAtLeast(0.0)
    }

    fun clearCart() {
        _cartQuantities.value = emptyMap()
        _customAmountZar.value = 0.0
    }

    fun toggleCurrency(code: CurrencyCode) {
        _currency.value = code
        viewModelScope.launch { repository.prefs.setCurrency(code.name) }
    }

    fun currentCartTotalZar(): Double {
        val prices = inventory.value.associate { it.id to it.sellingPriceZar }
        return CurrencyUtils.calculateCartSubtotalZar(_cartQuantities.value, prices, _customAmountZar.value)
    }

    fun currentCartUnitCount(): Int =
        CurrencyUtils.calculateCartUnitCount(_cartQuantities.value, _customAmountZar.value)

    fun settleSale(paymentMethod: String, onDone: (SaleEntity) -> Unit) {
        val uid = activeUserId.value ?: return
        val cartSnap = _cartQuantities.value
        val customSnap = _customAmountZar.value
        val invSnap = inventory.value
        val cur = _currency.value.name
        if (cartSnap.isEmpty() && customSnap <= 0.0) return
        viewModelScope.launch {
            val sale = repository.recordSale(uid, cartSnap, customSnap, invSnap, paymentMethod, cur)
            _lastCompletedSale.value = sale
            clearCart()
            onDone(sale)
        }
    }

    // Outflows, Inventory, Debtors, Stokvel, Loans
    fun logExpense(title: String, category: String, amountZar: Double, notes: String = "") {
        val uid = activeUserId.value ?: return
        if (title.isBlank() || amountZar <= 0.0) return
        viewModelScope.launch {
            repository.logExpense(uid, title, category, amountZar, notes)
            postBanner("Outflow logged to ledger")
        }
    }

    fun addSku(name: String, costZar: Double, sellZar: Double, qty: Int, threshold: Int, unit: String) {
        val uid = activeUserId.value ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addInventorySku(uid, name, costZar, sellZar, qty, threshold, unit)
            postBanner("SKU added to warehouse catalog")
        }
    }

    fun addDebtor(name: String, phone: String, amountZar: Double, note: String) {
        val uid = activeUserId.value ?: return
        if (name.isBlank() || amountZar <= 0.0) return
        viewModelScope.launch {
            repository.addDebtor(uid, name, phone, amountZar, note)
            postBanner("Customer credit recorded")
        }
    }

    fun settleDebtor(debtorId: String) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.markDebtorSettled(uid, debtorId)
            postBanner("Debtor marked settled")
        }
    }

    fun contributeStokvel(amountZar: Double = 1250.0, cycleMonth: String = "Oct 2026") {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.addStokvelContribution(uid, amountZar, cycleMonth)
            postBanner("Stokvel contribution of ${CurrencyUtils.formatMoney(amountZar)} recorded")
        }
    }

    fun submitLoan(
        amountZar: Double,
        purpose: String,
        durationDays: Int,
        repaymentType: String,
        voicePitchPath: String?,
        onSubmitted: (LoanEntity) -> Unit
    ) {
        val uid = activeUserId.value ?: return
        val totalRepay = amountZar * 1.05
        val daily = totalRepay / durationDays.coerceAtLeast(1)
        val m = metrics.value
        val avgDaily = if (sales.value.isNotEmpty()) m.totalRevenueZar / 7.0 else 450.0
        viewModelScope.launch {
            val loan = repository.submitLoanApplication(
                uid, amountZar, purpose, durationDays, repaymentType,
                daily, avgDaily, m.inventoryValuationZar, voicePitchPath
            )
            postBanner("Working capital application ${loan.loanId} submitted")
            onSubmitted(loan)
        }
    }

    // Smart Assistant
    fun setAssistantMode(mode: AssistantMode) { _assistantMode.value = mode }
    fun setAssistantLanguage(lang: AssistantLanguage) {
        _assistantLanguage.value = lang
        viewModelScope.launch { repository.prefs.setLanguage(lang.code) }
    }

    fun sendAssistantPrompt(promptText: String, locationCoords: String = "-26.2041, 28.0473") {
        val clean = promptText.trim()
        if (clean.isBlank() || _assistantBusy.value) return
        val p = profile.value
        val m = metrics.value
        val contextStr = "Store=${p?.businessName ?: "IBOS Store"}, Region=${p?.region ?: "Soweto"}, " +
            "Revenue=R${"%.2f".format(m.totalRevenueZar)}, Expenses=R${"%.2f".format(m.totalExpensesZar)}, " +
            "Margin=R${"%.2f".format(m.netOperatingMarginZar)}, LowStockCount=${m.lowStockCount}, " +
            "Skus=${inventory.value.joinToString { "${it.name}(${it.quantity})" }}"

        val userMsg = ChatMessage(UUID.randomUUID().toString(), "user", clean)
        val replyId = UUID.randomUUID().toString()
        val historySnapshot = _chatMessages.value
        _chatMessages.value = historySnapshot + userMsg
        _assistantBusy.value = true
        _assistantError.value = null

        viewModelScope.launch {
            try {
                var insertedPlaceholder = false
                val finalReply = aiRepository.streamAssistantReply(
                    history = historySnapshot,
                    userPrompt = clean,
                    mode = _assistantMode.value,
                    language = _assistantLanguage.value,
                    merchantContext = contextStr,
                    locationCoords = locationCoords,
                    onPartial = { partial ->
                        if (!insertedPlaceholder) {
                            insertedPlaceholder = true
                            _chatMessages.value = _chatMessages.value + ChatMessage(replyId, "model", partial)
                        } else {
                            _chatMessages.value = _chatMessages.value.map {
                                if (it.id == replyId) it.copy(text = partial) else it
                            }
                        }
                    }
                )
                if (!insertedPlaceholder) {
                    _chatMessages.value = _chatMessages.value + ChatMessage(replyId, "model", finalReply)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("IbosVM", "Assistant timed out", e)
                _assistantError.value = "Request timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IbosVM", "Assistant error", e)
                _assistantError.value = e.localizedMessage ?: "Unable to reach advisor service."
            } finally {
                _assistantBusy.value = false
            }
        }
    }

    // Business Tools
    fun runTranslate(text: String, dialect: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _translateState.value = AiTaskState.Loading
            try {
                val res = aiRepository.translateText(text, dialect)
                _translateState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IbosVM", "Translate failed", e)
                _translateState.value = AiTaskState.Error(e.localizedMessage ?: "Translation failed.")
            }
        }
    }

    fun runReceiptScan(bitmap: Bitmap) {
        viewModelScope.launch {
            _receiptState.value = AiTaskState.Loading
            try {
                val res = aiRepository.scanReceipt(bitmap)
                _receiptState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IbosVM", "Receipt scan failed", e)
                _receiptState.value = AiTaskState.Error(e.localizedMessage ?: "Receipt scan failed.")
            }
        }
    }

    fun runShelfVideoAudit(frames: List<Bitmap>) {
        if (frames.isEmpty()) return
        viewModelScope.launch {
            _stockAuditState.value = AiTaskState.Loading
            try {
                val res = aiRepository.analyzeShelfFrames(frames)
                _stockAuditState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IbosVM", "Shelf audit failed", e)
                _stockAuditState.value = AiTaskState.Error(e.localizedMessage ?: "Shelf video analysis failed.")
            }
        }
    }

    fun runGrowthRoadmap(situation: String) {
        if (situation.isBlank()) return
        val m = metrics.value
        val metricSummary = "Revenue R${"%.2f".format(m.totalRevenueZar)}, Expenses R${"%.2f".format(m.totalExpensesZar)}, " +
            "Stock value R${"%.2f".format(m.inventoryValuationZar)}, Margin ${"%.1f".format(m.operatingMarginPct)}%"
        viewModelScope.launch {
            _roadmapState.value = AiTaskState.Loading
            try {
                val res = aiRepository.generateGrowthRoadmap(situation, metricSummary)
                _roadmapState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IbosVM", "Roadmap failed", e)
                _roadmapState.value = AiTaskState.Error(e.localizedMessage ?: "Analysis failed.")
            }
        }
    }

    fun runStorefrontGraphic(prompt: String, aspectRatio: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _graphicState.value = AiTaskState.Loading
            try {
                val bmp = aiRepository.generateStorefrontGraphic(prompt, aspectRatio)
                _graphicState.value = AiTaskState.Success(bmp)
            } catch (e: TimeoutCancellationException) {
                _graphicState.value = AiTaskState.Error("Graphic generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IbosVM", "Graphic generation failed", e)
                _graphicState.value = AiTaskState.Error(e.localizedMessage ?: "Graphic generation failed.")
            }
        }
    }

    fun resetToolsErrors() {
        if (_receiptState.value is AiTaskState.Error) _receiptState.value = AiTaskState.Idle
        if (_stockAuditState.value is AiTaskState.Error) _stockAuditState.value = AiTaskState.Idle
        if (_roadmapState.value is AiTaskState.Error) _roadmapState.value = AiTaskState.Idle
        if (_graphicState.value is AiTaskState.Error) _graphicState.value = AiTaskState.Idle
    }

    companion object {
        fun factory(
            repository: IbosRepository,
            aiRepository: GeminiAiRepository,
            networkMonitor: NetworkMonitor
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { IbosViewModel(repository, aiRepository, networkMonitor) }
        }
    }
}
