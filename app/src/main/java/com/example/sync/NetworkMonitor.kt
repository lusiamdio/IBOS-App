package com.example.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class NetworkMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager by lazy {
        appContext.getSystemService(ConnectivityManager::class.java)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val callbackRegistered = AtomicBoolean(false)
    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentlyOnline()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _isOnline.value = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }

    init {
        scope.launch {
            _isOnline.value = checkCurrentlyOnline()
            if (!isActive) return@launch
            try {
                val req = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                val cm = connectivityManager
                if (cm != null && isActive) {
                    cm.registerNetworkCallback(req, callback)
                    callbackRegistered.set(true)
                }
            } catch (_: Exception) {
                // Keep initial check value
            }
        }
    }

    private fun checkCurrentlyOnline(): Boolean {
        return try {
            val cm = connectivityManager ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    fun unregister() {
        scope.cancel()
        if (callbackRegistered.compareAndSet(true, false)) {
            try {
                connectivityManager?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
                // Ignore
            }
        }
    }
}
