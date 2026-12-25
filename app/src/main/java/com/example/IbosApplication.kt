package com.example

import android.app.Application
import com.example.data.local.IbosDatabase
import com.example.data.local.SessionPreferences
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.IbosFirestoreRepository
import com.example.data.repository.IbosRepository
import com.example.sync.IbosSyncWorker
import com.example.sync.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class IbosApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: IbosDatabase by lazy { IbosDatabase.getInstance(this) }
    val firestoreRepository: IbosFirestoreRepository by lazy { IbosFirestoreRepository(this) }
    val repository: IbosRepository by lazy {
        IbosRepository(this, database, SessionPreferences(this), firestoreRepository)
    }
    val aiRepository: GeminiAiRepository by lazy { GeminiAiRepository() }
    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(this) }

    override fun onCreate() {
        super.onCreate()
        // Defer WorkManager DB initialization and periodic scheduling off the main thread
        // to avoid blocking startup frame rendering and SurfaceSyncGroup.
        appScope.launch {
            IbosSyncWorker.schedulePeriodic(this@IbosApplication)
        }
    }
}
