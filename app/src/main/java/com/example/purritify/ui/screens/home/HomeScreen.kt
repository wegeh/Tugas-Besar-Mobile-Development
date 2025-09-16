package com.example.purritify.ui.screens.home

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.purritify.ui.components.ChartsSection
import com.example.purritify.ui.components.NewSongsSection
import com.example.purritify.ui.components.RecentlyPlayedCard
import com.example.purritify.ui.components.RecommendationsSection
import com.example.purritify.ui.models.SongData
import com.example.purritify.ui.models.ChartData
import com.google.gson.Gson
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.purritify.ui.screens.trackplayer.PlayerViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState


@Composable
fun HomeScreen(
    navigateToSongDetails: (String, Boolean) -> Unit,
    navigateToPlaylist: (String, Boolean) -> Unit,
    navigateToLibrary: () -> Unit,
    navigateToProfile: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val newSongs      by viewModel.newSongs.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val charts                 by viewModel.charts.collectAsState()
    val isLoadingCharts        by viewModel.isLoadingCharts.collectAsState()




    val playerVM: PlayerViewModel = viewModel(
        viewModelStoreOwner = LocalContext.current as ComponentActivity
    )
    val currentSong by playerVM.currentSong.collectAsState()
    val isPlaying   by playerVM.isPlaying.collectAsState()

    val recommendations by viewModel.recommendations.collectAsState()

    val bottomBarHeight = 80.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentPadding = PaddingValues(bottom = bottomBarHeight),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(40.dp))
            Text(
                text = "Charts",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
            ChartsSection(
                charts = charts,
                isLoading = isLoadingCharts,
                onChartClick = { chart ->
                    val chartJson = Uri.encode(Gson().toJson(chart))
                    navigateToPlaylist(chartJson,true)
                }
            )
        }

        item {
            NewSongsSection(
                songs = newSongs,
                onSongClick = { song ->
                    playerVM.setPlaylist(newSongs, song)
                    val json = Uri.encode(Gson().toJson(song))
                    navigateToSongDetails(json, false)
                }
            )
        }

        item {
            RecommendationsSection(
                songs = recommendations,
                onSongClick = { song ->
                    playerVM.setPlaylist(recommendations, song)
                    val json = Uri.encode(Gson().toJson(song))
                    navigateToSongDetails(json, false)
                }
            )
        }

        if (recentlyPlayed.isNotEmpty()) {
            item {
                Text(
                    text = "Recently played",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            items(recentlyPlayed) { song ->
                RecentlyPlayedCard(
                    song = song,
                    onClick = {
                        playerVM.setPlaylist(recentlyPlayed, song)
                        val json = Uri.encode(Gson().toJson(song))
                        navigateToSongDetails(json, false)
                    }
                )
            }
        }
    }
}
