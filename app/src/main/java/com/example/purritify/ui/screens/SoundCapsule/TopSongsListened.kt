package com.example.purritify.ui.screens.soundcapsule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

data class TopSongsData(
    val month: String,
    val year: String,
    val totalSongs: Int,
    val songs: List<TopSongDetail>
)

data class TopSongDetail(
    val position: Int,
    val title: String,
    val artist: String,
    val imageUrl: String,
    val plays: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopSongsScreen(
    data: TopSongsData,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Top bar
        CenterAlignedTopAppBar(
            title = {
                Text(
                    "Top songs",
                    color = Color.White
                )
            },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = Color.Black,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White
            )
        )

        // Main content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // Month and year
            Text(
                text = "${data.month} ${data.year}",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Total songs - using annotated string for different colors
            val annotatedString = buildAnnotatedString {
                append("You played ")
                withStyle(style = SpanStyle(color = Color(0xFFFFD700))) { // Gold color
                    append("${data.totalSongs} different")
                }
                append(" songs this month.")
            }

            Text(
                text = annotatedString,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 28.sp,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Divider
            Divider(
                color = Color(0xFF333333),
                thickness = 1.dp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Songs list
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(data.songs) { song ->
                    SongListItem(song = song)

                    // Divider after each item except the last one
                    if (song != data.songs.last()) {
                        Divider(
                            color = Color(0xFF333333),
                            thickness = 1.dp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SongListItem(song: TopSongDetail) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Position number
        Text(
            text = String.format("%02d", song.position),
            color = Color(0xFFFFD700),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(32.dp)
        )

        // Song info: Title, Artist, Plays
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp) // add space before image
        ) {
            Text(
                text = song.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = song.artist,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${song.plays} ${if (song.plays == 1) "play" else "plays"}",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }

        // Song image
        AsyncImage(
            model = song.imageUrl,
            contentDescription = "Song image",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

