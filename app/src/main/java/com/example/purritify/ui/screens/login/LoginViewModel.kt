package com.example.purritify.ui.screens.login

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.models.LoginRequest
import com.example.purritify.data.models.LoginResponse
import com.example.purritify.data.repository.PurritifyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.Response
import javax.inject.Inject
import android.util.Log

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: PurritifyRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _loginState = MutableStateFlow<Response<LoginResponse>?>(null)
    val loginState: StateFlow<Response<LoginResponse>?> = _loginState

    // Initialize secure storage
    private val secureStorage = SecureStorage(context)

    fun login(email: String, password: String) {
        viewModelScope.launch {
            Log.d("LoginViewModel", "login() started with email: $email")
            try {
                val request = LoginRequest(email, password)
                val response = repository.login(request)
                Log.d("LoginViewModel", "Received API response with code: ${response.code()}")
                _loginState.value = response
            } catch (e: Exception) {
                Log.e("LoginViewModel", "Exception during login: ${e.message}")
                _loginState.value = null
            }
        }
    }

    fun saveTokens(accessToken: String, refreshToken: String) {
        Log.d("LoginViewModel", "saving access token: ${accessToken}")
        secureStorage.saveTokens(accessToken, refreshToken)
    }
}