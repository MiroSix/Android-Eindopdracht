package be.vives.optijd.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Tells whether the device currently has a working internet connection, so ViewModels can show
 * the offline banner and skip network calls.
 */
class ConnectivityObserver(context: Context) {

    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    /** Emits the current state right away, then every change. */
    val isOnline: Flow<Boolean> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                trySend(capabilities.isOnline())
            }

            override fun onLost(network: Network) {
                trySend(false)
            }
        }
        // The callback only fires on changes, so send the state of the current network first.
        trySend(connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)?.isOnline() == true)
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()

    // VALIDATED: Android has checked that this network really reaches the internet
    // (not e.g. a Wi-Fi with a login page).
    private fun NetworkCapabilities.isOnline() =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
