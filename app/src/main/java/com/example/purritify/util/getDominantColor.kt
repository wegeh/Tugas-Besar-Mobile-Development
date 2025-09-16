package com.example.purritify.util

import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import coil.ImageLoader
import coil.request.ImageRequest
import androidx.palette.graphics.Palette

@Composable
fun getDominantColor(
    imageUrl: String,
    defaultColor: Color = Color.Black
): Color {
    var dominantColor by remember { mutableStateOf(defaultColor) }
    val context = LocalContext.current

    LaunchedEffect(imageUrl) {
        val loader = ImageLoader.Builder(context)
            .allowHardware(false)
            .build()
        val request = ImageRequest.Builder(context)
            .data(imageUrl)
            .build()
        val result = loader.execute(request)
        val drawable = result.drawable
        if (drawable is BitmapDrawable) {
            val bitmap = drawable.bitmap
            Palette.from(bitmap).generate()?.let { palette ->
                dominantColor = Color(palette.getDominantColor(defaultColor.toArgb()))
            }
        }
    }
    return dominantColor
}
