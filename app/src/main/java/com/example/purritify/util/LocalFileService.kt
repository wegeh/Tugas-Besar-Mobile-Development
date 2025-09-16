package com.example.purritify.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import android.database.Cursor

object LocalFileService {
    fun copyFileToLocalStorage(context: Context, fileUri: Uri, subDir: String = "songs"): String? {
        return try {
            val contentResolver = context.contentResolver

            val inputStream = contentResolver.openInputStream(fileUri)
                ?: throw IllegalStateException("Unable to open input stream for URI: $fileUri")

            val fileName = queryFileName(context, fileUri)
                ?: "${System.currentTimeMillis()}_${fileUri.lastPathSegment ?: "file"}"

            val directory = File(context.filesDir, subDir)
            if (!directory.exists()) {
                directory.mkdirs()
            }

            val destFile = File(directory, fileName)
            FileOutputStream(destFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }

            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        val returnCursor = context.contentResolver.query(uri, null, null, null, null)
        returnCursor?.use {
            val nameIndex = it.getColumnIndexOpenable(android.provider.OpenableColumns.DISPLAY_NAME)
            if (it.moveToFirst() && nameIndex != -1) {
                return it.getString(nameIndex)
            }
        }
        return null
    }

    private fun Cursor.getColumnIndexOpenable(columnName: String): Int {
        return try {
            getColumnIndexOrThrow(columnName)
        } catch (e: IllegalArgumentException) {
            -1
        }
    }
}
