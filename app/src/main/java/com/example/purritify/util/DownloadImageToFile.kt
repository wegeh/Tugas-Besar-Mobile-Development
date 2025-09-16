package com.example.purritify.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

suspend fun downloadImageToFile(context: Context, imageUrl: String, filename: String): File? {
    return withContext(Dispatchers.IO) {
        try {
            val url = URL(imageUrl)
            val input = url.openStream()
            val file = File(context.cacheDir, filename)
            file.outputStream().use { output ->
                input.copyTo(output)
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
