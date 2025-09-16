package com.example.purritify.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.example.purritify.ui.LocalToastState
import kotlinx.coroutines.launch

@Composable
fun showSuccessToast(
    message: String,
    duration: Long = 3000L
) {
    val toastState = LocalToastState.current
    toastState.show(
        ToastData(
            message = message,
            type = ToastType.SUCCESS,
            duration = duration
        )
    )
}

@Composable
fun showErrorToast(
    message: String,
    duration: Long = 3000L
) {
    val toastState = LocalToastState.current
    toastState.show(
        ToastData(
            message = message,
            type = ToastType.ERROR,
            duration = duration
        )
    )
}

@Composable
fun showInfoToast(
    message: String,
    duration: Long = 3000L
) {
    val toastState = LocalToastState.current
    toastState.show(
        ToastData(
            message = message,
            type = ToastType.INFO,
            duration = duration
        )
    )
}

@Composable
fun rememberSuccessToast(
    message: String,
    duration: Long = 3000L
): () -> Unit {
    val toastState = LocalToastState.current
    val scope = rememberCoroutineScope()
    return {
        scope.launch {
            toastState.show(
                ToastData(
                    message = message,
                    type = ToastType.SUCCESS,
                    duration = duration
                )
            )
        }
    }
}

@Composable
fun rememberErrorToast(
    message: String,
    duration: Long = 3000L
): () -> Unit {
    val toastState = LocalToastState.current
    val scope = rememberCoroutineScope()
    return {
        scope.launch {
            toastState.show(
                ToastData(
                    message = message,
                    type = ToastType.ERROR,
                    duration = duration
                )
            )
        }
    }
}

@Composable
fun rememberInfoToast(
    message: String,
    duration: Long = 3000L
): () -> Unit {
    val toastState = LocalToastState.current
    val scope = rememberCoroutineScope()
    return {
        scope.launch {
            toastState.show(
                ToastData(
                    message = message,
                    type = ToastType.INFO,
                    duration = duration
                )
            )
        }
    }
}
