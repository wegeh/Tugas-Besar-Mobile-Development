package com.example.purritify.network

import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.remote.ApiService
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Named
import com.example.purritify.util.AuthExpiredCallback
import android.util.Log
import com.example.purritify.util.AuthState

class AuthInterceptor @Inject constructor(
    private val secureStorage: SecureStorage,
    @Named("authApiService") private val authApiService: ApiService
) : Interceptor {
    companion object {
        var authExpiredCallback: AuthExpiredCallback? = null
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val currentAccessToken = secureStorage.getAccessToken()

        // Attach the current access token, if available.
        val requestBuilder = originalRequest.newBuilder()
        if (!currentAccessToken.isNullOrEmpty()) {
            requestBuilder.header("Authorization", "Bearer $currentAccessToken")
        }
        val request = requestBuilder.build()
        var response = chain.proceed(request)

        if (response.code == 401) {
            Log.d("AuthInterceptor", "Token expired, invoking callback...")
            AuthState.shouldNavigateToLogin.value = true
        }

        // If the token is expired (indicated by a 403 Forbidden response)
        if (response.code == 403) {
            synchronized(this) {
                val latestToken = secureStorage.getAccessToken()
                if (!latestToken.isNullOrEmpty() && latestToken != currentAccessToken) {
                    response.close()
                    val newRequest = originalRequest.newBuilder()
                        .header("Authorization", "Bearer $latestToken")
                        .build()
                    return chain.proceed(newRequest)
                }

                val refreshToken = secureStorage.getRefreshToken()
                if (!refreshToken.isNullOrEmpty()) {
                    val refreshResponse = runBlocking {
                        authApiService.refreshToken(mapOf("refreshToken" to refreshToken))
                    }
                    if (refreshResponse.isSuccessful) {
                        val newAccessToken = refreshResponse.body()?.accessToken
                        if (!newAccessToken.isNullOrEmpty()) {
                            secureStorage.saveTokens(newAccessToken, refreshToken)
                            response.close()
                            val newRequest = originalRequest.newBuilder()
                                .header("Authorization", "Bearer $newAccessToken")
                                .build()
                            return chain.proceed(newRequest)
                        }
                    }
                }
            }
        }
        return response
    }
}
