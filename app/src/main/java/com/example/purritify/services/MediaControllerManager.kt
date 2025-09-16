package com.example.purritify.services

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors

@Composable
fun rememberManagedMediaController(
    context: Context = LocalContext.current.applicationContext,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
): State<MediaController?> {
    val manager = remember(context) { MediaControllerManager(context) }
    val controllerState = remember { mutableStateOf<MediaController?>(null) }

    DisposableEffect(lifecycleOwner.lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    manager.initialize {
                        controllerState.value = it
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    manager.release()
                    controllerState.value = null
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    return controllerState
}

@Stable
class MediaControllerManager(private val context: Context) {
    private var factory: ListenableFuture<MediaController>? = null

    @OptIn(UnstableApi::class)
    fun initialize(onReady: (MediaController?) -> Unit) {
        if (factory == null || factory!!.isDone) {
            val sessionToken = SessionToken(
                context,
                ComponentName(context, PurritifyPlayerService::class.java)
            )
            factory = MediaController.Builder(context, sessionToken).buildAsync()
            factory!!.addListener({
                val controller = if (factory!!.isDone) factory!!.get() else null
                onReady(controller)
            }, MoreExecutors.directExecutor())
        }
    }

    fun release() {
        factory?.let {
            MediaController.releaseFuture(it)
        }
        factory = null
    }
}
