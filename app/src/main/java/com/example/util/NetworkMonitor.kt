package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetworkMonitor(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(checkInitialConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = checkNetworkCapabilities(network)
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkInitialConnectivity()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _isOnline.value = evaluateCapabilities(networkCapabilities)
        }
    }

    init {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            connectivityManager.registerNetworkCallback(request, networkCallback)
        } catch (_: Exception) {
            // Fallback gracefully
        }
    }

    private fun evaluateCapabilities(capabilities: NetworkCapabilities): Boolean {
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } else {
            true
        }
    }

    private fun checkNetworkCapabilities(network: Network?): Boolean {
        if (network == null) return false
        return try {
            val capabilities = connectivityManager.getNetworkCapabilities(network)
                ?: return checkLegacyConnected()
            evaluateCapabilities(capabilities)
        } catch (_: Exception) {
            true
        }
    }

    @Suppress("DEPRECATION")
    private fun checkLegacyConnected(): Boolean {
        return try {
            connectivityManager.activeNetworkInfo?.isConnected == true
        } catch (_: Exception) {
            false
        }
    }

    fun checkInitialConnectivity(): Boolean {
        return try {
            val activeNetwork = connectivityManager.activeNetwork
            if (activeNetwork == null) {
                return checkLegacyConnected()
            }
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
                ?: return checkLegacyConnected()
            evaluateCapabilities(capabilities)
        } catch (_: Exception) {
            true // Allow proceed if security policy restricts checking
        }
    }

    fun refresh() {
        _isOnline.value = checkInitialConnectivity()
    }
}
