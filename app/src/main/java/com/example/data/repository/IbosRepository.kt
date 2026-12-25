package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.ComplianceItemEntity
import com.example.data.local.ComplianceMilestones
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
import com.example.data.remote.IbosFirestoreRepository
import com.example.domain.model.TrustScoreEngine
import com.example.domain.util.CurrencyUtils
import com.example.sync.IbosSyncWorker
import com.example.sync.SyncPayloadSerializer
import com.example.util.PinHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class IbosRepository(
    private val context: Context,
    private val db: IbosDatabase,
    val prefs: SessionPreferences,
    private val firestore: IbosFirestoreRepository? = null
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

    fun observeCompliance(userId: String): Flow<List<ComplianceItemEntity>> =
        if (userId.isBlank()) emptyFlow() else db.complianceDao().observeAll(userId)

    suspend fun ensureComplianceInitialized(userId: String) {
        if (userId.isBlank()) return
        if (db.complianceDao().getAll(userId).isEmpty()) {
            db.complianceDao().upsertAll(ComplianceMilestones.defaultsForUser(userId))
        }
    }

    suspend fun loadSampleInventory(userId: String) {
        if (userId.isBlank()) return
        if (db.inventoryDao().getAll(userId).isEmpty()) {
            val items = StarterSeeds.sampleInventory(userId)
            db.withTransaction {
                db.inventoryDao().upsertAll(items)
                items.forEach { item ->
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
            }
            IbosSyncWorker.enqueueImmediate(context)
        }
    }

    suspend fun signIn(identifier: String, pin: String, keepActive: Boolean): Result<ProfileEntity> {
        val cleanId = identifier.trim()
        val cleanPin = pin.trim()
        if (cleanId.isBlank() || cleanPin.length < 4) {
            return Result.failure(IllegalArgumentException("Enter your mobile/email and 4-digit PIN."))
        }

        // Local terminal profile authentication verified with salted PBKDF2 hash
        val local = db.profileDao().findByIdentifier(cleanId)
        if (local != null) {
            if (PinHasher.verifyPin(cleanPin, local.pinHash)) {
                if (PinHasher.needsRehash(local.pinHash)) {
                    db.profileDao().upsert(local.copy(pinHash = PinHasher.hashPin(cleanPin)))
                }
                ensureComplianceInitialized(local.id)
                prefs.saveSession(local.id, keepActive)
                return Result.success(local)
            }
            return Result.failure(IllegalArgumentException("Incorrect Operator PIN. Try again."))
        }

        return Result.failure(
            IllegalArgumentException("No account found for $cleanId on this device. Use Create Account or Continue with Google.")
        )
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
        val cleanEmail = email.trim().ifBlank {
            "${phone.filter { it.isDigit() }.ifBlank { UUID.randomUUID().toString().take(6) }}@merchant.ibos.africa"
        }
        val opCode = CurrencyUtils.generateOperatorCode()
        val userId = "local-${UUID.randomUUID()}"

        val profile = ProfileEntity(
            id = userId,
            fullName = fullName.trim(),
            businessName = businessName.trim(),
            category = category,
            region = region,
            phone = phone.trim(),
            email = cleanEmail,
            pinHash = PinHasher.hashPin(pin.trim()),
            operatorCode = opCode,
            openingFloatZar = openingFloatZar,
            monthlyTurnoverEstZar = monthlyTurnoverEstZar
        )

        db.withTransaction {
            db.profileDao().upsert(profile)
            db.complianceDao().upsertAll(ComplianceMilestones.defaultsForUser(userId))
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
        prefs.saveSession(userId, keepActive = true)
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
            ensureComplianceInitialized(uid)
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
                pinHash = PinHasher.hashPin(UUID.randomUUID().toString()),
                operatorCode = CurrencyUtils.generateOperatorCode(),
                openingFloatZar = 0.0,
                monthlyTurnoverEstZar = 0.0
            )
            db.withTransaction {
                db.profileDao().upsert(created)
                db.complianceDao().upsertAll(ComplianceMilestones.defaultsForUser(uid))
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
        prefs.saveSession(profile.id, keepActive = keepActive)
        // Sync Google-authenticated merchant data with Cloud Firestore
        firestore?.pullAllIntoRoom(uid, db, forcePreferRemoteProfile = (existing == null))
        val syncedProfile = db.profileDao().getProfile(uid) ?: profile
        firestore?.pushProfile(syncedProfile)
        IbosSyncWorker.enqueueImmediate(context)
        return Result.success(syncedProfile)
    }

    suspend fun signOut() {
        prefs.clearSession()
    }

    /**
     * Permanently deletes the merchant's local profile, business records, queued sync items,
     * cached voice pitches, session state, and cloud Firestore documents (for Google accounts).
     */
    suspend fun deleteAccount(userId: String) {
        // Attempt Firestore cleanup when signed in with Firebase Auth
        firestore?.deleteUserData(userId)

        // Clean up any locally recorded loan audio pitch files
        val loans = db.loanDao().observeAll(userId).first()
        loans.mapNotNull { it.voicePitchPath }.forEach { path ->
            runCatching {
                val file = File(path)
                val cacheRoot = context.cacheDir.canonicalPath + File.separator
                if (file.canonicalPath.startsWith(cacheRoot) && file.exists()) {
                    file.delete()
                }
            }
        }

        db.withTransaction {
            db.loanDao().deleteEndorsementsForUser(userId)
            db.loanDao().deleteAllForUser(userId)
            db.inventoryDao().deleteAllForUser(userId)
            db.saleDao().deleteAllForUser(userId)
            db.expenseDao().deleteAllForUser(userId)
            db.stokvelDao().deleteAllForUser(userId)
            db.debtorDao().deleteAllForUser(userId)
            db.complianceDao().deleteAllForUser(userId)
            db.syncQueueDao().deleteForUser(userId)
            db.profileDao().deleteById(userId)
        }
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

    suspend fun updateComplianceMilestone(
        userId: String,
        itemId: String,
        completed: Boolean,
        referenceNumber: String,
        expiryLabel: String
    ) {
        db.withTransaction {
            db.complianceDao().updateMilestone(
                id = itemId,
                userId = userId,
                completed = completed,
                referenceNumber = referenceNumber.trim(),
                expiryLabel = expiryLabel.trim()
            )
            db.syncQueueDao().enqueue(
                SyncQueueEntity(
                    actionType = "COMPLIANCE_UPDATE",
                    targetTable = "compliance_items",
                    recordId = itemId,
                    payloadJson = JSONObject().apply {
                        put("id", itemId)
                        put("user_id", userId)
                    }.toString()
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
        val salesSnap = db.saleDao().observeAll(userId).first()
        val expensesSnap = db.expenseDao().observeAll(userId).first()
        val invSnap = db.inventoryDao().getAll(userId)
        val debtorsSnap = db.debtorDao().getAll(userId)
        val stokvelSnap = db.stokvelDao().observeAll(userId).first()
        val compSnap = db.complianceDao().getAll(userId)

        val trust = TrustScoreEngine.calculate(
            salesCount = salesSnap.size,
            totalRevenueZar = salesSnap.sumOf { it.totalZar },
            expenseCount = expensesSnap.size,
            inventoryCount = invSnap.size,
            settledDebtorsCount = debtorsSnap.count { it.settled },
            totalDebtorsCount = debtorsSnap.size,
            stokvelContributionCount = stokvelSnap.size,
            complianceCompleted = compSnap.count { it.completed },
            complianceTotal = compSnap.size
        )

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
            trustScore = trust.communityTrustScore,
            voicePitchPath = voicePitchPath,
            status = "UNDER_REVIEW"
        )
        db.withTransaction {
            db.loanDao().insert(loan)
            trust.endorsements.forEachIndexed { idx, end ->
                db.loanDao().insertEndorsement(
                    LoanEndorsementEntity("end_${idx}_${loan.loanId}", loan.loanId, end.title, end.badge.uppercase())
                )
            }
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

    suspend fun getActiveUserId(): String? = prefs.sessionFlow.first().userId
}
