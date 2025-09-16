package com.example.purritify.data.repository

import com.example.purritify.data.models.ProfileResponse
import com.example.purritify.data.remote.ProfileService
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

@Singleton
class ProfileRepository @Inject constructor(
    private val profileService: ProfileService
) {
    suspend fun getProfile(): ProfileResponse {
        return profileService.getProfile()
    }

   suspend fun updateProfile(
        location: String?,
        photoFile: File?
    ): ProfileResponse {
        val locationPart = location
            ?.toRequestBody("text/plain".toMediaType())
            
        val photoPart = photoFile?.let {
            val requestFile = it
                .asRequestBody("image/*".toMediaType())
            MultipartBody.Part.createFormData(
                "profilePhoto",
                it.name,
                requestFile
            )
        }

        return profileService.updateProfile(locationPart, photoPart)
    }
}