package com.example.purritify.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class ConnectionStatus {
    Available,
    Unavailable,
    Losing,
    Lost
}

interface ConnectivityObserver {
    fun observe(): Flow<ConnectionStatus>
}

class NetworkConnectivityObserver(context: Context) : ConnectivityObserver {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    // Fungsi untuk cek koneksi saat ini berdasarkan validasi
    private fun isNetworkAvailable(): Boolean {
        val network = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)
        return capabilities?.let {
            it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    it.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } ?: false
    }

    private fun isAnyNetworkValidated(): Boolean {
        return connectivityManager.allNetworks.any { network ->
            connectivityManager.getNetworkCapabilities(network)?.let { capabilities ->
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            } ?: false
        }
    }

    override fun observe(): Flow<ConnectionStatus> = callbackFlow {
        // Kirim status awal berdasarkan koneksi saat ini
        val initialStatus =
            if (isNetworkAvailable()) ConnectionStatus.Available else ConnectionStatus.Lost
        trySend(initialStatus)

        // Callback untuk perubahan koneksi
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                Log.d("NetworkConnectivity", "Network available")
                val capabilities = connectivityManager.getNetworkCapabilities(network)
                if (capabilities != null &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                ) {
                    trySend(ConnectionStatus.Available)
                } else {
                    trySend(ConnectionStatus.Unavailable)
                }
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                Log.d("NetworkConnectivity", "Network capabilities changed")
                if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                ) {
                    trySend(ConnectionStatus.Available)
                } else {
                    trySend(ConnectionStatus.Unavailable)
                }
            }

            override fun onLosing(network: Network, maxMsToLive: Int) {
                Log.d("NetworkConnectivity", "Network losing")
                trySend(ConnectionStatus.Losing)
            }

            override fun onLost(network: Network) {
                Log.d("NetworkConnectivity", "Network lost")
                // Cek jaringan lain yang aktif sebelum mengirim status Lost
                if (isAnyNetworkValidated()) {
                    trySend(ConnectionStatus.Available)
                } else {
                    trySend(ConnectionStatus.Lost)
                }
            }

            override fun onUnavailable() {
                Log.d("NetworkConnectivity", "Network unavailable")
                trySend(ConnectionStatus.Unavailable)
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
            .build()

        connectivityManager.registerNetworkCallback(request, callback)

        awaitClose {
            connectivityManager.unregisterNetworkCallback(callback)
        }
    }.distinctUntilChanged()
}
