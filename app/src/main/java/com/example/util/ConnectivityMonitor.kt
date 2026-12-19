package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.ui.map.isRobolectricRuntime

/**
 * Shared connectivity helper requiring both [NetworkCapabilities.NET_CAPABILITY_INTERNET]
 * and [NetworkCapabilities.NET_CAPABILITY_VALIDATED] (captive portals and dead Wi-Fi return false).
 */
class ConnectivityMonitor(
    context: Context,
    private val onConnectivityChanged: (Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var callback: ConnectivityManager.NetworkCallback? = null

    fun start() {
        if (isRobolectricRuntime()) return
        val manager = cm ?: return
        if (callback != null) return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onConnectivityChanged(isNetworkValidatedOnline(appContext))
            }

            override fun onLost(network: Network) {
                onConnectivityChanged(isNetworkValidatedOnline(appContext))
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                onConnectivityChanged(online)
            }
        }
        val registered = runCatching {
            manager.registerDefaultNetworkCallback(cb)
            true
        }.getOrDefault(false)
        if (registered) {
            callback = cb
        }
    }

    fun stop() {
        val manager = cm
        val cb = callback
        if (manager != null && cb != null) {
            runCatching { manager.unregisterNetworkCallback(cb) }
        }
        callback = null
    }

    companion object {
        fun isNetworkValidatedOnline(context: Context): Boolean {
            if (isRobolectricRuntime()) return true
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            return runCatching {
                val active = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(active) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }.getOrDefault(false)
        }
    }
}
