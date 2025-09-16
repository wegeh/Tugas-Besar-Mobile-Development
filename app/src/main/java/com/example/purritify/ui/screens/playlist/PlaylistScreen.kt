package com.example.purritify.ui.screens.playlist

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.example.purritify.ui.components.ChartSongCard
import com.example.purritify.ui.models.ChartData
import com.example.purritify.ui.screens.trackplayer.PlayerViewModel
import com.example.purritify.util.downloadAndSaveSong
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.purritify.data.models.TopSongResponse
import com.google.gson.Gson
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.purritify.R
import androidx.compose.material3.pulltorefresh.*
import com.example.purritify.util.getCountryName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    chartJson: String,
    navigateBack: () -> Unit,
    navigateToSongDetails: (String) -> Unit,
    viewModel: PlaylistViewModel = hiltViewModel(),
) {
    val userId = viewModel.getCurrentUserId()
    LaunchedEffect(userId) {
        viewModel.loadDownloadedSongs(userId)
    }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val initialChart = remember {
        val decoded = Uri.decode(chartJson)
        Gson().fromJson(decoded, ChartData::class.java)
    }

    LaunchedEffect(initialChart.id) {
        viewModel.loadChartData(initialChart)
    }

    val chartData by viewModel.chartData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val playerViewModel: PlayerViewModel = viewModel(
        viewModelStoreOwner = LocalContext.current as ComponentActivity
    )

    val bgGradientColors = chartData?.let { getBackgroundGradient(it.country) }
        ?: listOf(Color(0xFF1C8075), Color(0xFF1D4569), Color(0xFF121212)) // fallback

    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = bgGradientColors
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            TopAppBar(
                title = { Text("") },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White
                )
            )

            chartData?.let { chart ->
                val gradientColors = if (chart.country == "GLOBAL") {
                    listOf(Color(0xFF2A9D8F), Color(0xFF264653))
                } else {
                    listOf(Color(0xFFF15B67), Color(0xFFD6242D))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(200.dp)
                            .height(190.dp)
                            .background(
                                brush = Brush.verticalGradient(colors = gradientColors),
                                shape = RoundedCornerShape(18.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .padding(12.dp)
                                .align(Alignment.TopStart)
                                .background(Color.White.copy(alpha = 0.13f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.main_logo),
                                contentDescription = "Spotify Logo",
                                modifier = Modifier.size(200.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = chart.title,
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .width(80.dp)
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.4f))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (chart.country == "GLOBAL") "GLOBAL" else getCountryName(chart.country),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = chart.description,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(250.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.main_logo),
                                contentDescription = "Spotify Logo",
                                modifier = Modifier.size(200.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Puritify",
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (chart.songs.isNotEmpty()) {
                        val totalMinutes = chart.songs.size * 3
                        val hours = totalMinutes / 60
                        val minutes = totalMinutes % 60
                        Text(
                            text = if (hours > 0) {
                                "Approx. ${hours}h ${minutes}min"
                            } else {
                                "Approx. ${minutes}min"
                            },
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { if (chart.songs.isNotEmpty()) {
                                playerViewModel.setPlaylist(chart.songs, chart.songs.first())
                            } },
                            modifier = Modifier
                                .size(46.dp)
                                .background(Color(0xFF1DB954), shape = CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play All",
                                tint = Color.Black,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                } else {
                    chart.songs.forEachIndexed { index, song ->
                        val isDownloaded = viewModel.downloadedMap[song.title to song.artist] == true
                        ChartSongCard(
                            song = song,
                            rank = index + 1,
                            showDownloadButton = !isDownloaded,
                            onClick = {
                                playerViewModel.setPlaylist(chart.songs, song)
                                val songJson = Uri.encode(Gson().toJson(song))
                                navigateToSongDetails(songJson)
                            },
                            onDownload = {
                                val topSongResponse = TopSongResponse(
                                    id = song.id.toIntOrNull() ?: 0,
                                    title = song.title,
                                    artist = song.artist,
                                    artwork = song.imageUrl,
                                    url = song.audioUrl,
                                    duration = song.durationMs.toString(),
                                    country = "",
                                    rank = 0,
                                    createdAt = song.createdAt?.let { java.time.Instant.ofEpochMilli(it).toString() } ?: "",
                                    updatedAt = song.updatedAt?.let { java.time.Instant.ofEpochMilli(it).toString() } ?: ""
                                )
                                coroutineScope.launch {
                                    val success = downloadAndSaveSong(
                                        context = context,
                                        song = topSongResponse,
                                        userId = userId,
                                        songDao = viewModel.songDao
                                    )
                                    if (success) {
                                        viewModel.loadDownloadedSongs(userId)
                                    }
                                }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

private fun getBackgroundGradient(country: String): List<Color> {
    return if (country == "GLOBAL") {
        listOf(
            Color(0xFF1C8075),
            Color(0xFF1D4569),
            Color(0xFF121212)
        )
    } else {
        listOf(
            Color(0xFFF15B67),
            Color(0xFFD6242D),
            Color(0xFF121212)
        )
    }
}
