package com.example.purritify.data.remote

import com.example.purritify.data.models.ProfileResponse
import retrofit2.http.GET
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.Part  

interface ProfileService {
    @GET("api/profile")
    suspend fun getProfile(): ProfileResponse

    @Multipart
    @PATCH("api/profile")
    suspend fun updateProfile(
        @Part("location") location: RequestBody?,
        @Part profilePhoto: MultipartBody.Part?
    ): ProfileResponse
}