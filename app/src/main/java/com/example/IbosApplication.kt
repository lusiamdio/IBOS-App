package com.example

import android.app.Application
import com.example.data.local.IbosDatabase
import com.example.data.local.SessionPreferences
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.SupabaseRestClient
import com.example.data.repository.IbosRepository
import com.example.sync.IbosSyncWorker
import com.example.sync.NetworkMonitor

class IbosApplication : Application() {
    lateinit var database: IbosDatabase
        private set
    lateinit var repository: IbosRepository
        private set
    lateinit var aiRepository: GeminiAiRepository
        private set
    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        database = IbosDatabase.getInstance(this)
        val prefs = SessionPreferences(this)
        val supabase = SupabaseRestClient()
        repository = IbosRepository(this, database, prefs, supabase)
        aiRepository = GeminiAiRepository()
        networkMonitor = NetworkMonitor(this)
        IbosSyncWorker.schedulePeriodic(this)
    }
}
