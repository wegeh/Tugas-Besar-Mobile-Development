package com.example.purritify.data.remote

import com.example.purritify.data.models.LoginRequest
import com.example.purritify.data.models.LoginResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.Header

interface ApiService {
    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/refresh-token")
    suspend fun refreshToken(@Body request: Map<String, String>): Response<LoginResponse>

    @GET("api/verify-token")
    suspend fun verifyToken(@Header("Authorization") authHeader: String): Response<Unit>
}
