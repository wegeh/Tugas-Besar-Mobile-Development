package com.example.purritify.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.compose.ui.Modifier
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.ui.components.rememberSuccessToast
import com.example.purritify.network.ConnectionStatus
import com.example.purritify.ui.models.SongData
import com.example.purritify.ui.screens.home.HomeScreen
import com.example.purritify.ui.screens.login.LoginScreen
import com.example.purritify.ui.screens.profile.ProfileScreen
import com.example.purritify.ui.screens.splash.SplashScreen
import com.example.purritify.ui.screens.library.LibraryScreen
import com.example.purritify.ui.screens.trackplayer.TrackPlayerScreen
import com.example.purritify.ui.screens.playlist.PlaylistScreen
import com.google.gson.Gson
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.remote.toSongData
import com.example.purritify.data.repository.SongRepository
import com.example.purritify.util.AuthState
import dagger.hilt.android.lifecycle.HiltViewModel
import com.example.purritify.ui.screens.profile.ProfileViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.runtime.getValue
import com.example.purritify.ui.screens.soundcapsule.*
import com.example.purritify.ui.screens.soundcapsule.TimeListenedViewModel
import com.example.purritify.ui.screens.soundcapsule.TopArtistsViewModel
import com.example.purritify.ui.screens.soundcapsule.TopSongsViewModel
//import com.example.purritify.ui.screens.soundcapsule.StreakShareViewModel
import androidx.navigation.navDeepLink
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment

@Composable
fun Navigation(
    connectionStatus: ConnectionStatus,
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = "splash"
) {
    LaunchedEffect(AuthState.shouldNavigateToLogin.value) {
        if (AuthState.shouldNavigateToLogin.value) {
            navController.navigate("login") {
                popUpTo(0) { inclusive = true }
            }
            AuthState.shouldNavigateToLogin.value = false
        }
    }

    NavHost(navController = navController, startDestination = startDestination, modifier = modifier) {
        composable("splash") {
            SplashScreen(
                navigateToLogin = { navController.navigate("login") },
                navigateToHome = { navController.navigate("home") }
            )
        }
        composable("login") {
            LoginScreen(onLoginClick = { navController.navigate("home") })
        }
        composable("home") {
            HomeScreen(
                navigateToSongDetails = { songJson, isGlobal ->
                    navController.navigate("songDetails/$songJson/$isGlobal")
                },
                navigateToPlaylist = { chartJson, isGlobal ->
                    navController.navigate("playlist/$chartJson/$isGlobal")
                },
                navigateToLibrary = { navController.navigate("library") },
                navigateToProfile = { navController.navigate("profile") }
            )
        }
        
        composable(
            route = "playlist/{chart}/{isGlobal}",
            arguments = listOf(navArgument("chart") { type = NavType.StringType }, navArgument("isGlobal") { type = NavType.BoolType })
        ) { backStackEntry ->
            val chartJson = backStackEntry.arguments?.getString("chart") ?: ""
            val isGlobal = backStackEntry.arguments?.getBoolean("isGlobal") ?: false
            PlaylistScreen(
                chartJson = chartJson,
                navigateBack = { navController.popBackStack() },
                navigateToSongDetails = { songJson ->
                    navController.navigate("songDetails/$songJson/$isGlobal")
                } ,
            )
        }
        composable("library") {
            LibraryScreen(
                navigateToSongDetails = { songJson , isGlobal ->
                    navController.navigate("songDetails/$songJson/$isGlobal")
                }
            )
        }

        composable("profile") {
            val context = LocalContext.current
            val secureStorage = remember { SecureStorage(context) }
            val showLogoutToast = rememberSuccessToast("Logged out successfully")

            val profileVm: ProfileViewModel = hiltViewModel()

            ProfileScreen(
                connectionStatus = connectionStatus,
                viewModel        = profileVm,
                onLogout = {
                    secureStorage.clearTokens()
                    showLogoutToast()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToTimeListened = {
                    navController.navigate("capsule/time_listened")
                },
                onNavigateToTopArtists   = {
                    navController.navigate("capsule/top_artists")
                },
                onNavigateToTopSongs     = {
                    navController.navigate("capsule/top_songs")
                },
                onNavigateToStreak = {
                    val key = YearMonth.now().toString()
                    navController.navigate("capsule/streak/share/$key")
                },
                onShareCapsule = {
                    val key = YearMonth.now().toString()
                    navController.navigate("capsule/share/$key")
                }
            )
        }

        composable(
            route = "songDetails/{song}/{isGlobal}",
            arguments = listOf(navArgument("song") { type = NavType.StringType },
                navArgument("isGlobal") { type = NavType.BoolType })
        ) { backStackEntry ->
            val songJson = backStackEntry.arguments?.getString("song") ?: ""
            val song = Gson().fromJson(Uri.decode(songJson), SongData::class.java)
            val isGlobal = backStackEntry.arguments?.getBoolean("isGlobal") ?: false

            TrackPlayerScreen(
                song = song,
                isGlobal = isGlobal,
                navigateToHome = { navController.navigate("home") },
                navigateToLibrary = { navController.navigate("library") },
                navigateToProfile = { navController.navigate("profile") },
                onBackClick = { navController.popBackStack() }
            )
        }


//        composable(
//            route = "trackPlayer/{songId}",
//            arguments = listOf(navArgument("songId") { type = NavType.StringType })
//        ) { backStackEntry ->
//
//            val songId = backStackEntry.arguments?.getString("songId") ?: ""
//            val viewModel: SongFetchViewModel = hiltViewModel()
//            val song by viewModel.song.collectAsState()
//
//            LaunchedEffect(songId) {
//                viewModel.fetchSongById(songId.toIntOrNull() ?: return@LaunchedEffect)
//            }
//
//            song?.let {
//                TrackPlayerScreen(
//                    song = it,
//                    navigateToHome = { navController.navigate("home") },
//                    navigateToLibrary = { navController.navigate("library") },
//                    navigateToProfile = { navController.navigate("profile") },
//                    onBackClick = { navController.popBackStack() }
//                )
//            }
//        }

        composable("capsule/time_listened") {
            val vm: TimeListenedViewModel = hiltViewModel()
            val uiState by vm.uiState.collectAsState()

            when {
                uiState.loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                uiState.error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Oops: ${uiState.error}", color = Color.Red)
                    }
                }
                else -> {
                    val repo = uiState.data!!
                    val now       = YearMonth.now()
                    val monthName = now.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                    val yearStr   = now.year.toString()

                    val uiData = TimeListenedUiModel(
                        month        = monthName,
                        year         = yearStr,
                        totalMinutes = repo.totalMinutes,
                        dailyAverage = repo.dailyAverage,
                        dailyData    = repo.dailyData.map { d ->
                            DailyListeningUiData(day = d.day, minutes = d.minutes)
                        }
                    )

                    TimeListenedScreen(
                        data        = uiData,
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }
        }

        composable("capsule/top_artists") {
            val vm: TopArtistsViewModel = hiltViewModel()
            val uiState by vm.uiState.collectAsState()

            when {
                uiState.loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                uiState.error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Oops: ${uiState.error}", color = Color.Red)
                    }
                }
                else -> {
                    val repo = uiState.data!!
                    val now       = YearMonth.now()
                    val monthName = now.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                    val yearStr   = now.year.toString()

                    val uiData = TopArtistsData(
                        month        = monthName,
                        year         = yearStr,
                        totalArtists = repo.totalArtists,
                        artists      = repo.artists.map { a ->
                            TopArtistDetail(
                                position = a.position,
                                name     = a.name,
                                imageUrl = a.imageUrl,
                            )
                        }
                    )

                    TopArtistsScreen(
                        data        = uiData,
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }
        }

        composable("capsule/top_songs") {
            val vm: TopSongsViewModel = hiltViewModel()
            val uiState by vm.uiState.collectAsState()

            when {
                uiState.loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                uiState.error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Oops: ${uiState.error}", color = Color.Red)
                    }
                }
                else -> {
                    val repo = uiState.data!!
                    val now       = YearMonth.now()
                    val monthName = now.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                    val yearStr   = now.year.toString()

                    val uiData = TopSongsData(
                        month      = monthName,
                        year       = yearStr,
                        totalSongs = repo.totalSongs,
                        songs      = repo.songs.map { s ->
                            TopSongDetail(
                                position = s.position,
                                title    = s.title,
                                artist   = s.artist,
                                imageUrl = s.imageUrl,
                                plays    = s.plays
                            )
                        }
                    )

                    TopSongsScreen(
                        data        = uiData,
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }
        }
        composable(
            route = "capsule/share/{monthKey}",
            arguments = listOf(navArgument("monthKey") { type = NavType.StringType }),
            deepLinks = listOf(
                navDeepLink { uriPattern = "purritify://capsule/{monthKey}" }
            )
        ) { backStackEntry ->
            val monthKey = backStackEntry.arguments!!.getString("monthKey")!!
            val vm: SoundCapsuleShareViewModel = hiltViewModel()
            val data by vm.uiState.collectAsState()

            data?.let {
                SoundCapsuleShareScreen(
                    data = it,
                    onCloseClick            = { navController.popBackStack() },
                    onCopyLinkClick         = { vm.copyLinkToClipboard(monthKey) },
//                    onShareToLineClick      = { vm.shareCardAsImage("jp.naver.line.android") },
//                    onShareToXClick         = { vm.shareCardAsImage("com.twitter.android") },
//                    onShareToInstagramClick = { vm.shareCardAsImage("com.instagram.android") }
                )
            }
        }
        composable(
            route     = "capsule/streak/share/{monthKey}",
            arguments = listOf(navArgument("monthKey") { type = NavType.StringType }),
            deepLinks = listOf(
                navDeepLink { uriPattern = "purritify://capsule/streak/{monthKey}" }
            )
        ) { backStackEntry ->
            val monthKey = backStackEntry.arguments!!.getString("monthKey")!!
            val vm: StreakShareViewModel = hiltViewModel()

            // kick off load exactly once
            LaunchedEffect(Unit) {
                vm.loadStreakData()
            }

            // collect entire UI state
            val uiState by vm.uiState.collectAsState()

            // pull `data` into a local val so Kotlin can smart-cast it
            val streakData = uiState.data

            when {
                uiState.loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                uiState.error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Oops: ${uiState.error}", color = Color.Red)
                    }
                }
                streakData != null -> {
                    // now `streakData` is smart-cast to non-null StreakShareData
                    StreakShareScreen(
                        data                    = streakData,
                        onCloseClick            = { navController.popBackStack() },
                        onCopyLinkClick         = { vm.copyLinkToClipboard(monthKey) },
                    )
                }
            }
        }
    }
}


@HiltViewModel
class SongFetchViewModel @Inject constructor(
    private val songRepository: SongRepository
) : ViewModel() {

    private val _song = MutableStateFlow<SongData?>(null)
    val song: StateFlow<SongData?> = _song

    fun fetchSongById(songId: Int) {
        viewModelScope.launch {
            try {
                val response = songRepository.getSongFromServer(songId)
                _song.value = response.toSongData()
            } catch (e: Exception) {
                // Handle error
            }
        }
    }
}