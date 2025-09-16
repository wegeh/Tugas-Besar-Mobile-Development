package com.example.purritify.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import android.graphics.Color

fun generateQrCodeBitmap(content: String): Bitmap? {
    val writer = QRCodeWriter()
    return try {
        val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, 512, 512)
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.RGB_565)
        for (x in 0 until 512) {
            for (y in 0 until 512) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        bitmap
    } catch (e: Exception) {
        null
    }
}

fun saveQrToCacheAndGetUri(context: Context, bitmap: Bitmap?, songId: Int): Uri {
    val cachePath = File(context.cacheDir, "qr")
    cachePath.mkdirs()
    val file = File(cachePath, "song_$songId.png")
    val stream = FileOutputStream(file)
    bitmap?.compress(Bitmap.CompressFormat.PNG, 100, stream)
    stream.close()

    return FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
}

fun shareImage(context: Context, uri: Uri, packageName: String? = null) {
    val mimeType = context.contentResolver.getType(uri) ?: "image/png"

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        // 🔑 This is required for the image preview
        clipData = ClipData.newRawUri("QR Code", uri)

        if (packageName != null) {
            setPackage(packageName)
        }
    }

    try {
        if (packageName != null) {
            context.startActivity(intent)
        } else {
            context.startActivity(Intent.createChooser(intent, "Share QR Code"))
        }
    } catch (e: Exception) {
        // Fallback to chooser if app not installed
        val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri("QR Code", uri)
        }
        context.startActivity(Intent.createChooser(fallbackIntent, "Share QR Code"))
    }
}