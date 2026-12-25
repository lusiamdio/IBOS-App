package com.example.sync

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.IbosDatabase
import com.example.data.local.SessionPreferences
import com.example.data.remote.IbosFirestoreRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class IbosSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = IbosDatabase.getInstance(applicationContext)
        val prefs = SessionPreferences(applicationContext)
        val firestore = IbosFirestoreRepository(applicationContext)
        val session = prefs.sessionFlow.first()
        val pending = db.syncQueueDao().getPending()
        val uid = session.userId
        val firebaseUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
        val useFirestore = !uid.isNullOrBlank() && firebaseUid != null && firebaseUid == uid

        if (!useFirestore) {
            if (pending.isNotEmpty()) {
                Log.d("IbosSyncWorker", "${pending.size} queue item(s) retained locally (offline-first mode).")
            }
            return Result.success()
        }

        var hadFailure = false

        for (entry in pending) {
            db.syncQueueDao().updateStatus(entry.queueId, "SYNCING", entry.retryCount)
            val fsResult: kotlin.Result<Unit> = when (entry.targetTable) {
                "profiles" -> {
                    val profile = db.profileDao().getProfile(entry.recordId)
                    if (profile != null && profile.id == uid) firestore.pushProfile(profile) else kotlin.Result.success(Unit)
                }
                "inventory" -> {
                    val item = db.inventoryDao().getById(entry.recordId)
                    if (item != null && item.userId == uid) firestore.pushInventory(item) else kotlin.Result.success(Unit)
                }
                "sales" -> {
                    val sale = db.saleDao().getById(entry.recordId)
                    if (sale != null && sale.userId == uid) firestore.pushSale(sale) else kotlin.Result.success(Unit)
                }
                "expenses" -> {
                    val expense = db.expenseDao().getById(entry.recordId)
                    if (expense != null && expense.userId == uid) firestore.pushExpense(expense) else kotlin.Result.success(Unit)
                }
                "debtors" -> {
                    val debtors = db.debtorDao().getAll(uid)
                    var allOk: kotlin.Result<Unit> = kotlin.Result.success(Unit)
                    for (d in debtors) {
                        val r = firestore.pushDebtor(d)
                        if (r.isFailure) allOk = r
                    }
                    allOk
                }
                "stokvel_contributions" -> {
                    val contrib = db.stokvelDao().getById(entry.recordId)
                    if (contrib != null && contrib.userId == uid) firestore.pushStokvel(contrib) else kotlin.Result.success(Unit)
                }
                "loans" -> {
                    val loan = db.loanDao().getById(entry.recordId)
                    if (loan != null && loan.borrowerId == uid) firestore.pushLoan(loan) else kotlin.Result.success(Unit)
                }
                "compliance_items" -> {
                    val item = db.complianceDao().getById(entry.recordId, uid)
                    if (item != null) firestore.pushCompliance(item) else kotlin.Result.success(Unit)
                }
                else -> kotlin.Result.success(Unit)
            }

            if (fsResult.isSuccess) {
                db.syncQueueDao().updateStatus(entry.queueId, "SYNCED", entry.retryCount)
            } else {
                hadFailure = true
                db.syncQueueDao().updateStatus(entry.queueId, "FAILED", entry.retryCount + 1)
            }
        }

        if (pending.isNotEmpty()) {
            db.syncQueueDao().pruneSynced()
        }

        if (!hadFailure) {
            firestore.pullAllIntoRoom(uid, db)
        }

        return if (hadFailure) Result.retry() else Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC = "ibos_periodic_sync"
        private const val UNIQUE_IMMEDIATE = "ibos_immediate_sync"

        fun schedulePeriodic(context: Context) {
            try {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val req = PeriodicWorkRequestBuilder<IbosSyncWorker>(15, TimeUnit.MINUTES)
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req
                )
            } catch (e: IllegalStateException) {
                Log.w("IbosSyncWorker", "WorkManager not initialized yet; skipping periodic schedule", e)
            }
        }

        fun enqueueImmediate(context: Context) {
            try {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val req = OneTimeWorkRequestBuilder<IbosSyncWorker>()
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    UNIQUE_IMMEDIATE,
                    ExistingWorkPolicy.REPLACE,
                    req
                )
            } catch (e: IllegalStateException) {
                Log.w("IbosSyncWorker", "WorkManager not initialized yet; skipping immediate sync", e)
            }
        }
    }
}
