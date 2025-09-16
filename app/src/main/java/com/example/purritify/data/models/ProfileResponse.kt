package com.example.purritify.data.models

import com.google.gson.annotations.SerializedName

data class ProfileResponse(
    val id: Int,
    val username: String,
    val email: String,

    @SerializedName("profilePhoto")
    val profilePhoto: String,
    val location: String,    
    val createdAt: String,
    val updatedAt: String
)
