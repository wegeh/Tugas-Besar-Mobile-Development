package com.example.purritify.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.IBinder
import android.util.Base64
import android.util.Log
import androidx.annotation.MainThread
import com.example.purritify.MainActivity
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.remote.ApiService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.nio.charset.Charset
import javax.inject.Inject
import com.example.purritify.util.AuthState


@AndroidEntryPoint
class TokenVerificationService : Service() {
    @Inject lateinit var secureStorage: SecureStorage
    @Inject lateinit var authApiService: ApiService

    private val tag = "TokenVerificationSvc"
    private val checkIntervalMs = 240_000L
    private val expiryThresholdSeconds = 120L

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        Log.d(tag, "Service onCreate called.")
    }

    private fun isNetworkConnected(): Boolean {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = connectivityManager.activeNetwork
        val networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
        return networkCapabilities != null && networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        serviceScope.launch {
            while (isActive) {
                if (isNetworkConnected()) {
                    verifyOrRefreshToken()
                    delay(checkIntervalMs)  // delay 4 menit jika koneksi tersedia
                } else {
                    Log.d(tag, "No network connectivity. Pausing token refresh check.")
                    delay(30_000L)  // delay 30 detik untuk cek ulang konektivitas
                }
            }
        }
        return START_STICKY
    }


    private suspend fun verifyOrRefreshToken() {
        try {
            val token = secureStorage.getAccessToken().orEmpty()
            if (token.isEmpty()) {
                Log.e(tag, "No token found in secure storage.")
                withContext(Dispatchers.Main) { redirectToLogin() }
                return
            }

            val verifyResponse = authApiService.verifyToken("Bearer $token")
            if (verifyResponse.code() == 401) {
                Log.d(tag, "verifyToken returned 401; trying to refresh token.")
                if (!refreshToken()) {
                    withContext(Dispatchers.Main) { redirectToLogin() }
                }
                return
            }

            Log.d(tag, "verifyToken succeeded with status ${verifyResponse.code()}")

            val nowSec = System.currentTimeMillis() / 1000L
            val expirySec = decodeJwtExpiry(token)
            val timeLeft = expirySec - nowSec

            Log.d(tag, "Token expires at $expirySec (current time: $nowSec)")
            Log.d(tag, "Time left on token: $timeLeft seconds")

            if (timeLeft < expiryThresholdSeconds) {
                Log.d(tag, "Token is near expiry; refreshing token proactively.")
                if (!refreshToken()) {
                    withContext(Dispatchers.Main) { redirectToLogin() }
                }
            }

        } catch (e: Exception) {
            Log.e(tag, "Exception verifying/refreshing token: ${e.message}", e)
            withContext(Dispatchers.Main) { redirectToLogin() }
        }
    }

    private suspend fun refreshToken(): Boolean {
        try {
            val refreshToken = secureStorage.getRefreshToken().orEmpty()
            val accessToken = secureStorage.getAccessToken()
            Log.d(tag, "refresh token : $refreshToken")
            Log.d(tag, "access token : $accessToken")

            if (refreshToken.isEmpty()) {
                Log.e(tag, "No refresh token available.")
                return false
            }

            val response = authApiService.refreshToken(mapOf("refreshToken" to refreshToken))
            if (!response.isSuccessful) {
                Log.e(tag, "Refresh call failed with code: ${response.code()}")
                return false
            }

            val loginResponse = response.body()
            if (loginResponse == null || loginResponse.accessToken.isNullOrEmpty() || loginResponse.refreshToken.isNullOrEmpty()) {
                Log.e(tag, "Received empty new accessToken or refreshToken from refresh.")
                return false
            }

            secureStorage.saveTokens(loginResponse.accessToken, loginResponse.refreshToken)
            Log.d(tag, "Token refreshed successfully.")
            Log.d(tag, "New refresh token : ${loginResponse.refreshToken}")
            Log.d(tag, "New access token : ${loginResponse.accessToken}")
            return true

        } catch (e: Exception) {
            Log.e(tag, "Error during refresh: ${e.message}", e)
            return false
        }
    }

    private fun decodeJwtExpiry(jwt: String): Long {
        return try {
            val parts = jwt.split(".")
            if (parts.size < 2) return 0L
            val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP)
            val payload = String(payloadBytes, Charset.forName("UTF-8"))
            JSONObject(payload).getLong("exp")
        } catch (e: Exception) {
            Log.e(tag, "Failed to decode JWT expiry: ${e.message}", e)
            0L
        }
    }

    @MainThread
    private fun redirectToLogin() {
        Log.e(tag, "Redirecting user to login (service).")
        AuthState.shouldNavigateToLogin.value = true
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
