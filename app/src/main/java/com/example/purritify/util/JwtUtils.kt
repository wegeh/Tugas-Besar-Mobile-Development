package com.example.purritify.util

import android.util.Base64
import android.util.Log
import org.json.JSONObject

object JwtUtils {
    fun decodeJwt(accessToken: String): JSONObject? {
        return try {
            val parts = accessToken.split(".")
            if (parts.size < 2) {
                Log.e("JwtUtils", "Token does not have enough parts: $accessToken")
                null
            } else {
                // Decode the payload (parts[1])
                val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP)
                val payloadString = String(payloadBytes, Charsets.UTF_8)
                Log.d("JwtUtils", "Decoded JWT payload: $payloadString")
                JSONObject(payloadString)
            }
        } catch (e: Exception) {
            Log.e("JwtUtils", "Error decoding token: ${e.message}", e)
            null
        }
    }

    fun getUserIdFromJwt(accessToken: String): String? {
        val payload = decodeJwt(accessToken)
        // Use the "id" field. If it's numeric, converting it to a string.
        return payload?.opt("id")?.toString()
    }
}
