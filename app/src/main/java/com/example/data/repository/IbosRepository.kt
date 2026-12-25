package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.DebtorEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IbosDatabase
import com.example.data.local.InventoryEntity
import com.example.data.local.LoanEndorsementEntity
import com.example.data.local.LoanEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.SessionState
import com.example.data.local.StarterSeeds
import com.example.data.local.StokvelContributionEntity
import com.example.data.local.SyncQueueEntity
import com.example.data.remote.SupabaseRestClient
import com.example.domain.util.CurrencyUtils
import com.example.sync.IbosSyncWorker
import com.example.sync.SyncPayloadSerializer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class IbosRepository(
    private val context: Context,
    private val db: IbosDatabase,
    val prefs: SessionPreferences,
    private val supabase: SupabaseRestClient
) {
    val sessionFlow: Flow<SessionState> = prefs.sessionFlow
    val pendingSyncCount: Flow<Int> = db.syncQueueDao().observePendingCount()

    fun observeProfile(userId: String): Flow<ProfileEntity?> =
        if (userId.isBlank()) emptyFlow() else db.profileDao().observeProfile(userId)

    fun observeInventory(userId: String): Flow<List<InventoryEntity>> =
        if (userId.isBlank()) emptyFlow() else db.inventoryDao().observeAll(userId)

    fun observeSales(userId: String): Flow<List<SaleEntity>> =
        if (userId.isBlank()) emptyFlow() else db.saleDao().observeAll(userId)

    fun observeExpenses(userId: String): Flow<List<ExpenseEntity>> =
        if (userId.isBlank()) emptyFlow() else db.expenseDao().observeAll(userId)

    fun observeLoans(userId: String): Flow<List<LoanEntity>> =
        if (userId.isBlank()) emptyFlow() else db.loanDao().observeAll(userId)

    fun observeStokvel(userId: String): Flow<List<StokvelContributionEntity>> =
        if (userId.isBlank()) emptyFlow() else db.stokvelDao().observeAll(userId)

    fun observeDebtors(userId: String): Flow<List<DebtorEntity>> =
        if (userId.isBlank()) emptyFlow() else db.debtorDao().observeAll(userId)

    suspend fun ensureDemoSeeded() {
        val existing = db.profileDao().getProfile(StarterSeeds.DEMO_USER_ID)
        if (existing == null) {
            db.withTransaction {
                db.profileDao().upsert(StarterSeeds.demoProfile())
                db.inventoryDao().upsertAll(StarterSeeds.starterInventory(StarterSeeds.DEMO_USER_ID))
                db.debtorDao().upsertAll(StarterSeeds.starterDebtors(StarterSeeds.DEMO_USER_ID))
                db.saleDao().upsertAll(StarterSeeds.starterSales(StarterSeeds.DEMO_USER_ID))
                db.expenseDao().upsertAll(StarterSeeds.starterExpenses(StarterSeeds.DEMO_USER_ID))
            }
        }
    }

    private suspend fun seedNewMerchant(userId: String) {
        if (db.inventoryDao().getAll(userId).isEmpty()) {
            db.inventoryDao().upsertAll(StarterSeeds.starterInventory(userId))
        }
        if (db.debtorDao().getAll(userId).isEmpty()) {
            db.debtorDao().upsertAll(StarterSeeds.starterDebtors(userId))
        }
    }

    suspend fun signIn(identifier: String, pin: String, keepActive: Boolean): Result<ProfileEntity> {
        val cleanId = identifier.trim()
        val cleanPin = pin.trim()
        if (cleanId.isBlank() || cleanPin.length < 4) {
            return Result.failure(IllegalArgumentException("Enter your mobile/email and 4-digit PIN."))
        }

        ensureDemoSeeded()

        // Try Supabase Auth first if configured
        val supabaseAttempt = if (supabase.isConfigured && cleanId.contains("@")) {
            supabase.signInWithPassword(cleanId, "IBOS_$cleanPin!")
        } else {
            null
        }

        if (supabaseAttempt != null && supabaseAttempt.isSuccess) {
            val auth = supabaseAttempt.getOrThrow()
            var profile = db.profileDao().getProfile(auth.userId)
            if (profile == null) {
                profile = ProfileEntity(
                    id = auth.userId,
                    fullName = cleanId.substringBefore("@"),
                    businessName = "My IBOS Store",
                    category = "Spaza & FMCG",
                    region = "Soweto",
                    phone = "",
                    email = cleanId,
                    pinHash = StarterSeeds.hashPin(cleanPin),
                    operatorCode = CurrencyUtils.generateOperatorCode()
                )
                db.profileDao().upsert(profile)
                seedNewMerchant(profile.id)
            }
            prefs.saveSession(profile.id, auth.accessToken, keepActive)
            hydrateFromRemote(profile.id, auth.accessToken)
            IbosSyncWorker.enqueueImmediate(context)
            return Result.success(profile)
        }

        // Offline local profile lookup
        val local = db.profileDao().findByIdentifier(cleanId)
        if (local != null) {
            if (local.pinHash == StarterSeeds.hashPin(cleanPin) || (cleanId.equals(StarterSeeds.DEMO_EMAIL, true) && cleanPin == StarterSeeds.DEMO_PIN)) {
                prefs.saveSession(local.id, null, keepActive)
                return Result.success(local)
            }
            return Result.failure(IllegalArgumentException("Incorrect Operator PIN. Try again."))
        }

        // Demo credentials shortcut safeguard
        if (cleanId.equals(StarterSeeds.DEMO_EMAIL, true) && cleanPin == StarterSeeds.DEMO_PIN) {
            val demo = StarterSeeds.demoProfile()
            db.profileDao().upsert(demo)
            seedNewMerchant(demo.id)
            prefs.saveSession(demo.id, null, keepActive)
            return Result.success(demo)
        }

        return Result.failure(IllegalArgumentException("No local terminal found for $cleanId. Use Create Account or Sign in with Google."))
    }

    suspend fun createAccount(
        fullName: String,
        businessName: String,
        phone: String,
        email: String,
        pin: String,
        category: String,
        region: String = "Soweto",
        openingFloatZar: Double = 500.0,
        monthlyTurnoverEstZar: Double = 25000.0
    ): Result<ProfileEntity> {
        if (fullName.isBlank() || businessName.isBlank() || pin.length < 4) {
            return Result.failure(IllegalArgumentException("Complete name, business name, and a 4-digit PIN."))
        }
        val cleanEmail = email.trim().ifBlank { "${phone.filter { it.isDigit() }.ifBlank { UUID.randomUUID().toString().take(6) }}@merchant.ibos.africa" }
        val opCode = CurrencyUtils.generateOperatorCode()

        var userId = "local-${UUID.randomUUID()}"
        var accessToken: String? = null

        if (supabase.isConfigured) {
            val metadata = JSONObject().apply {
                put("full_name", fullName.trim())
                put("business_name", businessName.trim())
                put("category", category)
                put("region", region)
                put("phone", phone.trim())
                put("operator_code", opCode)
            }
            val remote = supabase.signUp(cleanEmail, "IBOS_$pin!", metadata)
            if (remote.isSuccess) {
                val res = remote.getOrThrow()
                userId = res.userId
                accessToken = res.accessToken
            }
        }

        val profile = ProfileEntity(
            id = userId,
            fullName = fullName.trim(),
            businessName = businessName.trim(),
            category = category,
            region = region,
            phone = phone.trim(),
            email = cleanEmail,
            pinHash = StarterSeeds.hashPin(pin.trim()),
            operatorCode = opCode,
            openingFloatZar = openingFloatZar,
            monthlyTurnoverEstZar = monthlyTurnoverEstZar
        )

        db.withTransaction {
            db.profileDao().upsert(profile)
            seedNewMerchant(userId)
            val env = SyncPayloadSerializer.serializeProfile(profile)
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = env.actionType.name,
                    targetTable = env.targetTable,
                    recordId = env.recordId,
                    payloadJson = env.payloadJson
                )
            )
        }
        prefs.saveSession(userId, accessToken, keepActive = true)
        IbosSyncWorker.enqueueImmediate(context)
        return Result.success(profile)
    }

    suspend fun signInWithGoogle(
        uid: String,
        email: String,
        displayName: String,
        phone: String,
        keepActive: Boolean
    ): Result<ProfileEntity> {
        if (uid.isBlank()) {
            return Result.failure(IllegalArgumentException("Google account ID was missing."))
        }
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank {
            cleanEmail.substringBefore("@").ifBlank { "IBOS Merchant" }
        }
        val existing = db.profileDao().getProfile(uid)
        val profile = if (existing != null) {
            val refreshed = existing.copy(
                fullName = existing.fullName.ifBlank { cleanName },
                email = existing.email.ifBlank { cleanEmail },
                phone = existing.phone.ifBlank { phone.trim() },
                updatedAt = System.currentTimeMillis()
            )
            db.profileDao().upsert(refreshed)
            refreshed
        } else {
            val storeLabel = cleanName.substringBefore(" ").let { first ->
                if (first.isNotBlank()) "$first's Store" else "My IBOS Store"
            }
            val created = ProfileEntity(
                id = uid,
                fullName = cleanName,
                businessName = storeLabel,
                category = "Spaza & FMCG",
                region = "Soweto",
                phone = phone.trim(),
                email = cleanEmail,
                pinHash = StarterSeeds.hashPin(UUID.randomUUID().toString()),
                operatorCode = CurrencyUtils.generateOperatorCode(),
                openingFloatZar = 500.0,
                monthlyTurnoverEstZar = 25000.0
            )
            db.withTransaction {
                db.profileDao().upsert(created)
                seedNewMerchant(uid)
                val env = SyncPayloadSerializer.serializeProfile(created)
                db.syncQueueDao().enqueue(
                    SyncQueueEntity(
                        actionType = env.actionType.name,
                        targetTable = env.targetTable,
                        recordId = env.recordId,
                        payloadJson = env.payloadJson
                    )
                )
            }
            created
        }
        prefs.saveSession(profile.id, accessToken = null, keepActive = keepActive)
        IbosSyncWorker.enqueueImmediate(context)
        return Result.success(profile)
    }

    suspend fun signOut() {
        prefs.clearSession()
    }

    suspend fun updateProfile(userId: String, fullName: String, businessName: String, phone: String) {
        val current = db.profileDao().getProfile(userId) ?: return
        val updated = current.copy(
            fullName = fullName.trim(),
            businessName = businessName.trim(),
            phone = phone.trim(),
            updatedAt = System.currentTimeMillis()
        )
        db.withTransaction {
            db.profileDao().upsert(updated)
            val env = SyncPayloadSerializer.serializeProfile(updated)
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = env.actionType.name,
                    targetTable = env.targetTable,
                    recordId = env.recordId,
                    payloadJson = env.payloadJson
                )
            )
        }
        IbosSyncWorker.enqueueImmediate(context)
    }

    suspend fun recordSale(
        userId: String,
        cart: Map<String, Int>,
        customAmountZar: Double,
        inventory: List<InventoryEntity>,
        paymentMethod: String,
        currencyDisplayed: String
    ): SaleEntity {
        val itemsArr = JSONArray()
        var total = 0.0
        var count = 0
        val byId = inventory.associateBy { it.id }

        cart.forEach { (skuId, qty) ->
            val item = byId[skuId]
            if (item != null && qty > 0) {
                total += item.sellingPriceZar * qty
                count += qty
                itemsArr.put(JSONObject().apply {
                    put("skuId", item.id)
                    put("name", item.name)
                    put("qty", qty)
                    put("price", item.sellingPriceZar)
                })
            }
        }
        if (customAmountZar > 0.0) {
            total += customAmountZar
            count += 1
            itemsArr.put(JSONObject().apply {
                put("name", "Quick Cash Item")
                put("qty", 1)
                put("price", customAmountZar)
            })
        }

        val sale = SaleEntity(
            id = "sale_${UUID.randomUUID().toString().take(12)}",
            userId = userId,
            totalZar = total,
            itemCount = count,
            paymentMethod = paymentMethod,
            itemsJson = itemsArr.toString(),
            currencyDisplayed = currencyDisplayed
        )

        db.withTransaction {
            db.saleDao().insert(sale)
            cart.forEach { (skuId, qty) ->
                if (qty > 0) {
                    db.inventoryDao().decrementStock(skuId, qty)
                    db.inventoryDao().getById(skuId)?.let { updated ->
                        val invEnv = SyncPayloadSerializer.serializeInventory(updated, isNew = false)
                        db.syncQueueDao().enqueue(
                            SyncQueueEntity(
                                actionType = invEnv.actionType.name,
                                targetTable = invEnv.targetTable,
                                recordId = invEnv.recordId,
                                payloadJson = invEnv.payloadJson
                            )
                        )
                    }
                }
            }
            val env = SyncPayloadSerializer.serializeSale(sale)
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = env.actionType.name,
                    targetTable = env.targetTable,
                    recordId = env.recordId,
                    payloadJson = env.payloadJson
                )
            )
        }
        IbosSyncWorker.enqueueImmediate(context)
        return sale
    }

    suspend fun logExpense(userId: String, title: String, category: String, amountZar: Double, notes: String = "") {
        val expense = ExpenseEntity(
            id = "exp_${UUID.randomUUID().toString().take(12)}",
            userId = userId,
            title = title.trim(),
            category = category,
            amountZar = amountZar,
            notes = notes.trim()
        )
        db.withTransaction {
            db.expenseDao().insert(expense)
            val env = SyncPayloadSerializer.serializeExpense(expense)
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = env.actionType.name,
                    targetTable = env.targetTable,
                    recordId = env.recordId,
                    payloadJson = env.payloadJson
                )
            )
        }
        IbosSyncWorker.enqueueImmediate(context)
    }

    suspend fun addInventorySku(
        userId: String,
        name: String,
        costPriceZar: Double,
        sellingPriceZar: Double,
        quantity: Int,
        threshold: Int,
        unit: String = "unit"
    ) {
        val item = InventoryEntity(
            id = "sku_${UUID.randomUUID().toString().take(10)}",
            userId = userId,
            name = name.trim(),
            costPriceZar = costPriceZar,
            sellingPriceZar = sellingPriceZar,
            quantity = quantity.coerceAtLeast(0),
            lowStockThreshold = threshold.coerceAtLeast(0),
            unit = unit.trim().ifBlank { "unit" }
        )
        db.withTransaction {
            db.inventoryDao().upsert(item)
            val env = SyncPayloadSerializer.serializeInventory(item, isNew = true)
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = env.actionType.name,
                    targetTable = env.targetTable,
                    recordId = env.recordId,
                    payloadJson = env.payloadJson
                )
            )
        }
        IbosSyncWorker.enqueueImmediate(context)
    }

    suspend fun addDebtor(userId: String, name: String, phone: String, amountZar: Double, note: String) {
        val debtor = DebtorEntity(
            id = "debt_${UUID.randomUUID().toString().take(10)}",
            userId = userId,
            customerName = name.trim(),
            phone = phone.trim(),
            amountZar = amountZar,
            note = note.trim(),
            settled = false
        )
        db.withTransaction {
            db.debtorDao().upsert(debtor)
            val all = db.debtorDao().getAll(userId)
            val env = SyncPayloadSerializer.serializeDebtors(userId, all)
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = env.actionType.name,
                    targetTable = env.targetTable,
                    recordId = env.recordId,
                    payloadJson = env.payloadJson
                )
            )
        }
        IbosSyncWorker.enqueueImmediate(context)
    }

    suspend fun markDebtorSettled(userId: String, debtorId: String) {
        db.withTransaction {
            db.debtorDao().markSettled(debtorId)
            val all = db.debtorDao().getAll(userId)
            val env = SyncPayloadSerializer.serializeDebtors(userId, all)
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = env.actionType.name,
                    targetTable = env.targetTable,
                    recordId = env.recordId,
                    payloadJson = env.payloadJson
                )
            )
        }
        IbosSyncWorker.enqueueImmediate(context)
    }

    suspend fun addStokvelContribution(userId: String, amountZar: Double, cycleMonth: String) {
        val contrib = StokvelContributionEntity(
            id = "stk_${UUID.randomUUID().toString().take(10)}",
            userId = userId,
            circleName = "Gauteng Traders Circle #4",
            amountZar = amountZar,
            cycleMonth = cycleMonth,
            status = "PAID"
        )
        db.withTransaction {
            db.stokvelDao().insert(contrib)
            val env = SyncPayloadSerializer.serializeStokvelContribution(contrib)
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = env.actionType.name,
                    targetTable = env.targetTable,
                    recordId = env.recordId,
                    payloadJson = env.payloadJson
                )
            )
        }
        IbosSyncWorker.enqueueImmediate(context)
    }

    suspend fun submitLoanApplication(
        userId: String,
        amountZar: Double,
        purpose: String,
        durationDays: Int,
        repaymentType: String,
        dailyAmountZar: Double,
        avgDailySalesZar: Double,
        inventoryValueZar: Double,
        voicePitchPath: String?
    ): LoanEntity {
        val loan = LoanEntity(
            loanId = "LN-${(100000..999999).random()}",
            borrowerId = userId,
            amountZar = amountZar,
            purpose = purpose,
            durationDays = durationDays,
            repaymentType = repaymentType,
            dailyAmountZar = dailyAmountZar,
            avgDailySalesZar = avgDailySalesZar,
            inventoryValueZar = inventoryValueZar,
            trustScore = 84,
            voicePitchPath = voicePitchPath,
            status = "UNDER_REVIEW"
        )
        db.withTransaction {
            db.loanDao().insert(loan)
            db.loanDao().insertEndorsement(
                LoanEndorsementEntity("end_1_${loan.loanId}", loan.loanId, "Mama Dlamini Wholesalers")
            )
            db.loanDao().insertEndorsement(
                LoanEndorsementEntity("end_2_${loan.loanId}", loan.loanId, "Gauteng Traders Circle #4")
            )
            val env = SyncPayloadSerializer.serializeLoan(loan)
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = env.actionType.name,
                    targetTable = env.targetTable,
                    recordId = env.recordId,
                    payloadJson = env.payloadJson
                )
            )
        }
        IbosSyncWorker.enqueueImmediate(context)
        return loan
    }

    private suspend fun hydrateFromRemote(userId: String, accessToken: String?) {
        if (!supabase.isConfigured) return
        val remoteInventory = supabase.fetchTable("inventory", accessToken, "user_id", userId).getOrNull()
        if (remoteInventory != null && remoteInventory.length() > 0) {
            val list = buildList {
                for (i in 0 until remoteInventory.length()) {
                    val row = remoteInventory.getJSONObject(i)
                    val data = row.optJSONObject("data") ?: continue
                    add(
                        InventoryEntity(
                            id = row.getString("id"),
                            userId = userId,
                            name = data.optString("name", "Item"),
                            costPriceZar = data.optDouble("cost_price_zar", 0.0),
                            sellingPriceZar = data.optDouble("selling_price_zar", 0.0),
                            quantity = data.optInt("quantity", 0),
                            lowStockThreshold = data.optInt("low_stock_threshold", 5),
                            unit = data.optString("unit", "unit")
                        )
                    )
                }
            }
            if (list.isNotEmpty()) db.inventoryDao().upsertAll(list)
        }
    }

    suspend fun getActiveUserId(): String? = prefs.sessionFlow.first().userId
}
