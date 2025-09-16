package com.example.purritify.data.repository

import com.example.purritify.data.remote.ApiService
import com.example.purritify.data.models.LoginRequest
import com.example.purritify.data.models.LoginResponse
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PurritifyRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun login(request: LoginRequest): Response<LoginResponse> {
        return apiService.login(request)
    }
}
