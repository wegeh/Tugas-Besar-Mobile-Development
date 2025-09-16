package com.example.purritify.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.purritify.ui.components.ToastState

val LocalToastState = staticCompositionLocalOf<ToastState> {
    error("No ToastState provided")
}
