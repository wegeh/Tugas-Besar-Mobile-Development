package com.example.purritify.ui.layout

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.purritify.network.ConnectionStatus
import com.example.purritify.ui.components.ConnectivityStatusBar
import com.example.purritify.ui.components.NavigationBar
import com.example.purritify.ui.components.SidebarNavigation
import com.example.purritify.ui.components.NowPlayingBar
import com.example.purritify.ui.navigation.Navigation
import com.example.purritify.util.getDominantColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.purritify.ui.screens.trackplayer.PlayerViewModel
import com.google.gson.Gson
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun Layout(
    navController: NavHostController,
    connectionStatus: ConnectionStatus,
    startDestination: String = "splash"
) {
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val nowPlayingSong by playerViewModel.currentSong.collectAsState()
    val isPlaying by playerViewModel.isPlaying.collectAsState()

    val currentUserId: String = playerViewModel.getCurrentUserId()

    val nowPlayingBarColor =
        getDominantColor(nowPlayingSong?.imageUrl ?: "", defaultColor = Color(0xFF4A0635))

    val currentBackStackEntry = navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry.value?.destination?.route ?: startDestination
    val routesWithNavBar = listOf("home", "library", "profile", "playlist")
    val showNavigation = routesWithNavBar.any { currentRoute.startsWith(it) }

    val displayNowPlayingBar = nowPlayingSong?.userId == currentUserId

    val configuration = LocalConfiguration.current
    val isTabletOrDesktop = configuration.screenWidthDp >= 600

    if (isTabletOrDesktop) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (showNavigation) {
                Column(
                    modifier = Modifier.width(280.dp)
                ) {
                    SidebarNavigation(
                        currentRoute = currentRoute,
                        onHomeClick = { navController.navigate("home") },
                        onLibraryClick = { navController.navigate("library") },
                        onProfileClick = { navController.navigate("profile") },
                        modifier = Modifier.weight(1f)
                    )

                    // Now Playing Bar at Bottom of Sidebar
                    if (displayNowPlayingBar) {
                        nowPlayingSong?.let { song ->
                            NowPlayingBar(
                                song = song,
                                isPlaying = isPlaying,
                                onPlayPauseClick = {
                                    if (isPlaying) playerViewModel.pause() else playerViewModel.play()
                                },
                                onAddToPlaylistClick = { /* TODO: Add to library or playlist logic */ },
                                onBarClick = {
                                    val songJson = Uri.encode(Gson().toJson(song))
                                    val isGlobal = song.isGlobal
                                    navController.navigate("songDetails/$songJson/$isGlobal")
                                },
                                onPreviousClick = { playerViewModel.playPrevious() },
                                onNextClick = { playerViewModel.playNext() },
                                backgroundColor = nowPlayingBarColor
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                ConnectivityStatusBar(connectionStatus = connectionStatus)

                Box(modifier = Modifier.weight(1f)) {
                    Navigation(
                        connectionStatus = connectionStatus,
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    } else {
        Scaffold(
            topBar = { ConnectivityStatusBar(connectionStatus = connectionStatus) },
            bottomBar = {
                if (showNavigation) {
                    Column {
                        if (displayNowPlayingBar) {
                            nowPlayingSong?.let { song ->
                                NowPlayingBar(
                                    song = song,
                                    isPlaying = isPlaying,
                                    onPlayPauseClick = {
                                        if (isPlaying) playerViewModel.pause() else playerViewModel.play()
                                    },
                                    onAddToPlaylistClick = { /* TODO: Add to library or playlist logic */ },
                                    onBarClick = {
                                        val songJson = Uri.encode(Gson().toJson(song))
                                        val isGlobal = song.isGlobal
                                        navController.navigate("songDetails/$songJson/$isGlobal")
                                    },
                                    onPreviousClick = { playerViewModel.playPrevious() },
                                    onNextClick = { playerViewModel.playNext() },
                                    backgroundColor = nowPlayingBarColor
                                )
                            }
                        }
                        NavigationBar(
                            currentRoute = currentRoute,
                            onHomeClick = { navController.navigate("home") },
                            onLibraryClick = { navController.navigate("library") },
                            onProfileClick = { navController.navigate("profile") }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Navigation(
                connectionStatus = connectionStatus,
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
