// SplashViewModel.kt
package com.example.purritify.ui.screens.splash

import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.remote.ApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.nio.charset.Charset
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val secureStorage: SecureStorage,
    private val apiService: ApiService
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState

    init {
        viewModelScope.launch {
            checkAuthentication()
        }
    }

    private suspend fun checkAuthentication() {
        val token = secureStorage.getAccessToken().orEmpty()
        if (token.isEmpty() || isTokenExpired(token)) {
            _authState.value = AuthState.Unauthenticated
            return
        }

        try {
            val response = apiService.verifyToken("Bearer $token")
            _authState.value = if (response.isSuccessful) {
                AuthState.Authenticated
            } else {
                AuthState.Unauthenticated
            }
        } catch (e: Exception) {
            _authState.value = AuthState.Unauthenticated
        }
    }

    /**
     * Checks local token expiry by decoding the JWT.
     */
    private fun isTokenExpired(token: String): Boolean {
        return try {
            val parts = token.split(".")
            if (parts.size < 2) return true
            val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP)
            val payload = String(payloadBytes, Charset.forName("UTF-8"))
            val jsonObject = JSONObject(payload)
            val expiry = jsonObject.getLong("exp")
            System.currentTimeMillis() / 1000L > expiry
        } catch (e: Exception) {
            true
        }
    }
}

sealed class AuthState {
    object Loading : AuthState()
    object Authenticated : AuthState()
    object Unauthenticated : AuthState()
}
