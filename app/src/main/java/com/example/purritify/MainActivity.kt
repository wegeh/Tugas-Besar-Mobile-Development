package com.example.purritify

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.purritify.network.ConnectionStatus
import com.example.purritify.network.NetworkConnectivityObserver
import com.example.purritify.services.rememberManagedMediaController
import com.example.purritify.ui.LocalMediaController
import com.example.purritify.ui.LocalToastState
import com.example.purritify.ui.components.ToastHost
import com.example.purritify.ui.components.rememberToastState
import com.example.purritify.ui.layout.Layout
import com.example.purritify.ui.screens.library.LibraryViewModel
import com.example.purritify.ui.screens.trackplayer.PlayerViewModel
import com.example.purritify.ui.theme.PurritifyTheme
import com.google.gson.Gson
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private lateinit var navController: NavHostController
    private lateinit var libraryViewModel: LibraryViewModel
    private lateinit var playerViewModel: PlayerViewModel

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Log.w("MainActivity", "Notification permission denied")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val connectivityObserver = NetworkConnectivityObserver(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val toastState = rememberToastState()
            val connectionStatus by connectivityObserver.observe().collectAsState(
                initial = ConnectionStatus.Available
            )

            val mediaControllerState = rememberManagedMediaController()

            val nav = rememberNavController()
            navController = nav

            val libVm: LibraryViewModel = hiltViewModel()
            val playerVm: PlayerViewModel = hiltViewModel()
            libraryViewModel = libVm
            playerViewModel = playerVm

            CompositionLocalProvider(
                LocalToastState provides toastState,
                LocalMediaController provides mediaControllerState.value
            ) {
                PurritifyTheme {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        Layout(
                            navController = navController,
                            connectionStatus = connectionStatus
                        )
                        ToastHost(toastState = toastState)
                    }
                }
            }

            // Handle deeplink ONLY when MediaController is ready
            val intentData = remember { intent?.data }

            LaunchedEffect(mediaControllerState.value) {
                val controller = mediaControllerState.value
                if (controller != null) {
                    Log.d("MainActivity", "MediaController is ready")
                    playerViewModel.setMediaController(controller)

                    if (intentData != null) {
                        Log.d("MainActivity", "Handling deep link: $intentData")
                        handleDeepLink(intentData, libraryViewModel, playerViewModel, navController)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        lifecycleScope.launch {
            handleDeepLink(
                intent?.data,
                libraryViewModel,
                playerViewModel,
                navController
            )
        }
    }

    private suspend fun handleDeepLink(
        uri: Uri?,
        libraryViewModel: LibraryViewModel,
        playerViewModel: PlayerViewModel,
        navController: NavHostController
    ) {
        if (uri?.scheme == "purrytify" && uri.host == "song") {
            val songId = uri.lastPathSegment ?: return
            try {
                val song = libraryViewModel.getSongByIdSuspend(songId)
                if (song != null) {
                    playerViewModel.setPlaylist(listOf(song), song)
                    val songJson = Uri.encode(Gson().toJson(song))
                    Log.d("MainActivity", "Navigating to songDetails for songId=$songId")
                    navController.navigate("songDetails/$songJson/true")
                } else {
                    Log.w("MainActivity", "Song not found in deep link: $songId")
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Error handling deep link for songId=$songId", e)
            }
        }
    }
}
