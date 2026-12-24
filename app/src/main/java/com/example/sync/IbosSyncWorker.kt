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
import com.example.data.remote.SupabaseRestClient
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class IbosSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = IbosDatabase.getInstance(applicationContext)
        val prefs = SessionPreferences(applicationContext)
        val supabase = SupabaseRestClient()
        val session = prefs.sessionFlow.first()

        val pending = db.syncQueueDao().getPending()
        if (pending.isEmpty()) {
            return Result.success()
        }

        if (!supabase.isConfigured) {
            // In offline-only configuration without Supabase credentials, keep local DB authoritative.
            Log.d("IbosSyncWorker", "${pending.size} queue item(s) retained locally (Supabase placeholder config).")
            return Result.success()
        }

        var hadFailure = false
        for (entry in pending) {
            db.syncQueueDao().updateStatus(entry.queueId, "SYNCING", entry.retryCount)
            val result = supabase.upsertRecord(entry.targetTable, entry.payloadJson, session.accessToken)
            if (result.isSuccess) {
                db.syncQueueDao().updateStatus(entry.queueId, "SYNCED", entry.retryCount)
            } else {
                hadFailure = true
                db.syncQueueDao().updateStatus(entry.queueId, "FAILED", entry.retryCount + 1)
            }
        }
        db.syncQueueDao().pruneSynced()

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
