package com.example.purritify.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.purritify.ui.models.SongData
import com.example.purritify.data.local.SongEntity
import kotlinx.coroutines.delay
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.purritify.ui.screens.trackplayer.PlayerViewModel
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite


@Composable
fun NowPlayingBar(
    song: SongData,
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onBarClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    val playerViewModel = hiltViewModel<PlayerViewModel>()
    val position by playerViewModel.currentPosition.collectAsState()
    val duration by playerViewModel.totalDuration.collectAsState()
    val progressState = if (duration > 0) position.toFloat() / duration else 0f
    val showLikedToast = rememberSuccessToast("Added to liked songs")
    val showUnlikedToast = rememberInfoToast("Removed from liked songs")


    var dragAccumulated by remember { mutableStateOf(0f) }
    val swipeThreshold = 100f  

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(backgroundColor)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccumulated += dragAmount
                        },
                        onDragEnd = {
                            if (dragAccumulated > swipeThreshold) {
                                onPreviousClick()
                            } else if (dragAccumulated < -swipeThreshold) {
                                onNextClick()
                            }
                            dragAccumulated = 0f
                        }
                    )
                }
                .clickable { onBarClick() }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isLiked = song.isLiked
            Image(
                painter = rememberAsyncImagePainter(
                    model = song.imageUrl,
                    error = rememberAsyncImagePainter(model = "https://via.placeholder.com/40")
                ),
                contentDescription = "${song.title} cover",
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(4.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    // flip the liked flag *without* dropping listened/lastPlayed/etc:
                    val newLiked = !song.isLiked
                    playerViewModel.toggleLike(song, newLiked)
                    if (newLiked) showLikedToast() else showUnlikedToast()
                },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (song.isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (song.isLiked) "Unlike" else "Like",
                    tint = Color.White
                )
            }
            IconButton(
                onClick = onPlayPauseClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White
                )
            }
        }

        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            progress = { progressState }
        )
    }
}
