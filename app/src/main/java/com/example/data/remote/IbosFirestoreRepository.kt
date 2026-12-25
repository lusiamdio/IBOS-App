package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.ComplianceItemEntity
import com.example.data.local.DebtorEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IbosDatabase
import com.example.data.local.InventoryEntity
import com.example.data.local.LoanEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.SaleEntity
import com.example.data.local.StokvelContributionEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore synchronization repository for Google-authenticated merchants.
 * Always targets the provisioned named database from R.string.firestore_database_id.
 * Local offline-only accounts (non-Firebase Auth UIDs) are safely skipped.
 */
class IbosFirestoreRepository(
    private val context: Context
) {
    private val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun isAuthorizedFor(userId: String): Boolean {
        val currentUid = runCatching { auth.currentUser?.uid }.getOrNull()
        return userId.isNotBlank() && currentUid != null && currentUid == userId
    }

    private fun userDoc(userId: String) = firestore.collection("users").document(userId)

    suspend fun pushProfile(profile: ProfileEntity): Result<Unit> {
        if (!isAuthorizedFor(profile.id)) return Result.success(Unit)
        val path = "users/${profile.id}"
        return try {
            val docRef = userDoc(profile.id)
            val existing = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "fullName" to profile.fullName.take(120).ifBlank { "IBOS Merchant" },
                "businessName" to profile.businessName.take(120).ifBlank { "My Store" },
                "category" to profile.category.take(80).ifBlank { "Spaza & FMCG" },
                "region" to profile.region.take(80).ifBlank { "Soweto" },
                "phone" to profile.phone.take(40),
                "email" to profile.email.take(160),
                "operatorCode" to profile.operatorCode.take(32).ifBlank { "OP-00000" },
                "openingFloatZar" to profile.openingFloatZar.coerceAtLeast(0.0).coerceAtMost(100_000_000.0),
                "monthlyTurnoverEstZar" to profile.monthlyTurnoverEstZar.coerceAtLeast(0.0).coerceAtMost(100_000_000.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.set(payload, SetOptions.merge()).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun pushInventory(item: InventoryEntity): Result<Unit> {
        if (!isAuthorizedFor(item.userId)) return Result.success(Unit)
        val path = "users/${item.userId}/inventory/${item.id}"
        return try {
            val docRef = userDoc(item.userId).collection("inventory").document(item.id)
            val existing = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "userId" to item.userId,
                "name" to item.name.take(120).ifBlank { "Item" },
                "costPriceZar" to item.costPriceZar.coerceAtLeast(0.0).coerceAtMost(10_000_000.0),
                "sellingPriceZar" to item.sellingPriceZar.coerceAtLeast(0.0).coerceAtMost(10_000_000.0),
                "quantity" to item.quantity.coerceIn(0, 10_000_000),
                "lowStockThreshold" to item.lowStockThreshold.coerceIn(0, 1_000_000),
                "unit" to item.unit.take(40).ifBlank { "unit" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.set(payload, SetOptions.merge()).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun pushSale(sale: SaleEntity): Result<Unit> {
        if (!isAuthorizedFor(sale.userId)) return Result.success(Unit)
        val path = "users/${sale.userId}/sales/${sale.id}"
        return try {
            val docRef = userDoc(sale.userId).collection("sales").document(sale.id)
            if (docRef.get().await().exists()) return Result.success(Unit)
            val method = sale.paymentMethod.uppercase().let { if (it in VALID_PAYMENTS) it else "CASH" }
            val payload = hashMapOf<String, Any>(
                "userId" to sale.userId,
                "totalZar" to sale.totalZar.coerceAtLeast(0.0).coerceAtMost(10_000_000.0),
                "itemCount" to sale.itemCount.coerceIn(0, 100_000),
                "paymentMethod" to method,
                "itemsJson" to sale.itemsJson.take(16_000).ifBlank { "[]" },
                "currencyDisplayed" to sale.currencyDisplayed.take(8).ifBlank { "ZAR" },
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path))
        }
    }

    suspend fun pushExpense(expense: ExpenseEntity): Result<Unit> {
        if (!isAuthorizedFor(expense.userId)) return Result.success(Unit)
        val path = "users/${expense.userId}/expenses/${expense.id}"
        return try {
            val docRef = userDoc(expense.userId).collection("expenses").document(expense.id)
            if (docRef.get().await().exists()) return Result.success(Unit)
            val payload = hashMapOf<String, Any>(
                "userId" to expense.userId,
                "title" to expense.title.take(140).ifBlank { "Expense" },
                "category" to expense.category.take(80).ifBlank { "Other" },
                "amountZar" to expense.amountZar.coerceAtLeast(0.0).coerceAtMost(10_000_000.0),
                "notes" to expense.notes.take(1_000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path))
        }
    }

    suspend fun pushDebtor(debtor: DebtorEntity): Result<Unit> {
        if (!isAuthorizedFor(debtor.userId)) return Result.success(Unit)
        val path = "users/${debtor.userId}/debtors/${debtor.id}"
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to debtor.userId,
                "customerName" to debtor.customerName.take(120).ifBlank { "Customer" },
                "phone" to debtor.phone.take(40),
                "amountZar" to debtor.amountZar.coerceAtLeast(0.0).coerceAtMost(10_000_000.0),
                "note" to debtor.note.take(500),
                "settled" to debtor.settled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(debtor.userId).collection("debtors").document(debtor.id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun pushStokvel(contribution: StokvelContributionEntity): Result<Unit> {
        if (!isAuthorizedFor(contribution.userId)) return Result.success(Unit)
        val path = "users/${contribution.userId}/stokvel_contributions/${contribution.id}"
        return try {
            val docRef = userDoc(contribution.userId).collection("stokvel_contributions").document(contribution.id)
            if (docRef.get().await().exists()) return Result.success(Unit)
            val status = contribution.status.uppercase().let { if (it in VALID_STOKVEL_STATUS) it else "PAID" }
            val payload = hashMapOf<String, Any>(
                "userId" to contribution.userId,
                "circleName" to contribution.circleName.take(120).ifBlank { "Savings Circle" },
                "amountZar" to contribution.amountZar.coerceAtLeast(0.0).coerceAtMost(10_000_000.0),
                "cycleMonth" to contribution.cycleMonth.take(40).ifBlank { "Current" },
                "status" to status,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path))
        }
    }

    suspend fun pushLoan(loan: LoanEntity): Result<Unit> {
        if (!isAuthorizedFor(loan.borrowerId)) return Result.success(Unit)
        val path = "users/${loan.borrowerId}/loans/${loan.loanId}"
        return try {
            val docRef = userDoc(loan.borrowerId).collection("loans").document(loan.loanId)
            if (docRef.get().await().exists()) {
                val updatePayload = hashMapOf<String, Any>(
                    "purpose" to loan.purpose.take(500).ifBlank { "Working Capital" },
                    "hasVoicePitch" to !loan.voicePitchPath.isNullOrBlank(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
                return Result.success(Unit)
            }
            val payload = hashMapOf<String, Any>(
                "borrowerId" to loan.borrowerId,
                "amountZar" to loan.amountZar.coerceAtLeast(0.0).coerceAtMost(10_000_000.0),
                "purpose" to loan.purpose.take(500).ifBlank { "Working Capital" },
                "durationDays" to loan.durationDays.coerceIn(1, 3650),
                "repaymentType" to loan.repaymentType.take(80).ifBlank { "Daily" },
                "dailyAmountZar" to loan.dailyAmountZar.coerceAtLeast(0.0).coerceAtMost(1_000_000.0),
                "avgDailySalesZar" to loan.avgDailySalesZar.coerceAtLeast(0.0).coerceAtMost(10_000_000.0),
                "inventoryValueZar" to loan.inventoryValueZar.coerceAtLeast(0.0).coerceAtMost(100_000_000.0),
                "trustScore" to loan.trustScore.coerceIn(0, 100),
                "hasVoicePitch" to !loan.voicePitchPath.isNullOrBlank(),
                "status" to "UNDER_REVIEW",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun pushCompliance(item: ComplianceItemEntity): Result<Unit> {
        if (!isAuthorizedFor(item.userId)) return Result.success(Unit)
        val path = "users/${item.userId}/compliance_items/${item.id}"
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to item.userId,
                "stageKey" to item.stageKey.take(80).ifBlank { item.id },
                "title" to item.title.take(140).ifBlank { "Milestone" },
                "description" to item.description.take(500),
                "referenceNumber" to item.referenceNumber.take(120),
                "expiryLabel" to item.expiryLabel.take(80),
                "completed" to item.completed,
                "sortOrder" to item.sortOrder.coerceIn(0, 100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(item.userId).collection("compliance_items").document(item.id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    /**
     * Pulls all merchant-scoped Firestore collections into local Room storage using
     * ServerTimestampBehavior.ESTIMATE so pending writes stay smooth offline.
     */
    suspend fun pullAllIntoRoom(
        userId: String,
        db: IbosDatabase,
        forcePreferRemoteProfile: Boolean = false
    ): Result<Unit> {
        if (!isAuthorizedFor(userId)) return Result.success(Unit)
        return try {
            val profileSnap = userDoc(userId).get().await()
            if (profileSnap.exists()) {
                val remote = profileSnap.toObject(FirestoreProfile::class.java)
                val existingLocal = db.profileDao().getProfile(userId)
                if (remote != null && existingLocal != null) {
                    val createdMs = profileSnap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                        ?: existingLocal.createdAt
                    val updatedMs = profileSnap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                        ?: existingLocal.updatedAt
                    if (forcePreferRemoteProfile || updatedMs >= existingLocal.updatedAt) {
                        db.profileDao().upsert(
                            existingLocal.copy(
                                fullName = remote.fullName.ifBlank { existingLocal.fullName },
                                businessName = remote.businessName.ifBlank { existingLocal.businessName },
                                category = remote.category.ifBlank { existingLocal.category },
                                region = remote.region.ifBlank { existingLocal.region },
                                phone = remote.phone.ifBlank { existingLocal.phone },
                                email = remote.email.ifBlank { existingLocal.email },
                                operatorCode = remote.operatorCode.ifBlank { existingLocal.operatorCode },
                                openingFloatZar = remote.openingFloatZar,
                                monthlyTurnoverEstZar = remote.monthlyTurnoverEstZar,
                                createdAt = createdMs,
                                updatedAt = updatedMs
                            )
                        )
                    }
                }
            }

            val invSnap = userDoc(userId).collection("inventory").get().await()
            val invItems = invSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(FirestoreInventoryItem::class.java) ?: return@mapNotNull null
                val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    ?: System.currentTimeMillis()
                InventoryEntity(
                    id = dto.id.ifBlank { doc.id },
                    userId = userId,
                    name = dto.name,
                    costPriceZar = dto.costPriceZar,
                    sellingPriceZar = dto.sellingPriceZar,
                    quantity = dto.quantity,
                    lowStockThreshold = dto.lowStockThreshold,
                    unit = dto.unit.ifBlank { "unit" },
                    createdAt = ts
                )
            }
            if (invItems.isNotEmpty()) db.inventoryDao().upsertAll(invItems)

            val salesSnap = userDoc(userId).collection("sales").get().await()
            val sales = salesSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(FirestoreSaleRecord::class.java) ?: return@mapNotNull null
                val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    ?: System.currentTimeMillis()
                SaleEntity(
                    id = dto.id.ifBlank { doc.id },
                    userId = userId,
                    totalZar = dto.totalZar,
                    itemCount = dto.itemCount,
                    paymentMethod = dto.paymentMethod,
                    itemsJson = dto.itemsJson,
                    currencyDisplayed = dto.currencyDisplayed,
                    createdAt = ts
                )
            }
            if (sales.isNotEmpty()) db.saleDao().upsertAll(sales)

            val expSnap = userDoc(userId).collection("expenses").get().await()
            val expenses = expSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(FirestoreExpenseRecord::class.java) ?: return@mapNotNull null
                val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    ?: System.currentTimeMillis()
                ExpenseEntity(
                    id = dto.id.ifBlank { doc.id },
                    userId = userId,
                    title = dto.title,
                    category = dto.category,
                    amountZar = dto.amountZar,
                    notes = dto.notes,
                    createdAt = ts
                )
            }
            if (expenses.isNotEmpty()) db.expenseDao().upsertAll(expenses)

            val debtorsSnap = userDoc(userId).collection("debtors").get().await()
            val debtors = debtorsSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(FirestoreDebtorRecord::class.java) ?: return@mapNotNull null
                val ts = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    ?: System.currentTimeMillis()
                DebtorEntity(
                    id = dto.id.ifBlank { doc.id },
                    userId = userId,
                    customerName = dto.customerName,
                    phone = dto.phone,
                    amountZar = dto.amountZar,
                    note = dto.note,
                    settled = dto.settled,
                    updatedAt = ts
                )
            }
            if (debtors.isNotEmpty()) db.debtorDao().upsertAll(debtors)

            val stokvelSnap = userDoc(userId).collection("stokvel_contributions").get().await()
            val stokvels = stokvelSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(FirestoreStokvelRecord::class.java) ?: return@mapNotNull null
                val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    ?: System.currentTimeMillis()
                StokvelContributionEntity(
                    id = dto.id.ifBlank { doc.id },
                    userId = userId,
                    circleName = dto.circleName,
                    amountZar = dto.amountZar,
                    cycleMonth = dto.cycleMonth,
                    status = dto.status,
                    createdAt = ts
                )
            }
            if (stokvels.isNotEmpty()) db.stokvelDao().upsertAll(stokvels)

            val loansSnap = userDoc(userId).collection("loans").get().await()
            val loans = loansSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(FirestoreLoanRecord::class.java) ?: return@mapNotNull null
                val createdMs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    ?: System.currentTimeMillis()
                val updatedMs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    ?: createdMs
                LoanEntity(
                    loanId = dto.id.ifBlank { doc.id },
                    borrowerId = userId,
                    amountZar = dto.amountZar,
                    purpose = dto.purpose,
                    durationDays = dto.durationDays,
                    repaymentType = dto.repaymentType,
                    dailyAmountZar = dto.dailyAmountZar,
                    avgDailySalesZar = dto.avgDailySalesZar,
                    inventoryValueZar = dto.inventoryValueZar,
                    trustScore = dto.trustScore,
                    status = dto.status,
                    createdAt = createdMs,
                    updatedAt = updatedMs
                )
            }
            if (loans.isNotEmpty()) db.loanDao().upsertAll(loans)

            val compSnap = userDoc(userId).collection("compliance_items").get().await()
            val compItems = compSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(FirestoreComplianceItem::class.java) ?: return@mapNotNull null
                val ts = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    ?: System.currentTimeMillis()
                ComplianceItemEntity(
                    id = dto.id.ifBlank { doc.id },
                    userId = userId,
                    stageKey = dto.stageKey,
                    title = dto.title,
                    description = dto.description,
                    referenceNumber = dto.referenceNumber,
                    expiryLabel = dto.expiryLabel,
                    completed = dto.completed,
                    sortOrder = dto.sortOrder,
                    updatedAt = ts
                )
            }
            if (compItems.isNotEmpty()) db.complianceDao().upsertAll(compItems)

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "users/$userId"))
        }
    }

    /**
     * Deletes every subcollection document and the root merchant document in Firestore.
     */
    suspend fun deleteUserData(userId: String): Result<Unit> {
        if (!isAuthorizedFor(userId)) return Result.success(Unit)
        return try {
            for (collectionName in USER_SUBCOLLECTIONS) {
                val snap = userDoc(userId).collection(collectionName).get().await()
                if (!snap.isEmpty) {
                    val chunks = snap.documents.chunked(400)
                    for (chunk in chunks) {
                        val batch = firestore.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            }
            userDoc(userId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "users/$userId"))
        }
    }

    companion object {
        private val VALID_PAYMENTS = setOf("CASH", "CARD", "QR")
        private val VALID_STOKVEL_STATUS = setOf("PAID", "PENDING")
        private val USER_SUBCOLLECTIONS = listOf(
            "inventory",
            "sales",
            "expenses",
            "debtors",
            "stokvel_contributions",
            "loans",
            "compliance_items"
        )
    }
}
