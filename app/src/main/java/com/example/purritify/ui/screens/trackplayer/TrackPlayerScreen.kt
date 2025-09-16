package com.example.purritify.ui.screens.trackplayer

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.purritify.ui.models.SongData
import com.example.purritify.util.getDominantColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import org.burnoutcrew.reorderable.*
import com.example.purritify.ui.components.SongOptionsBottomSheet
import com.example.purritify.ui.components.SongSheetMode
import com.example.purritify.ui.components.UploadOrEditSongBottomSheet
import com.example.purritify.data.local.SongEntity
import com.example.purritify.ui.components.rememberSuccessToast
import com.example.purritify.ui.components.rememberInfoToast
import androidx.compose.foundation.basicMarquee
import androidx.concurrent.futures.await
import com.example.purritify.ui.components.ShareQrDialog
import com.example.purritify.ui.screens.device.DeviceViewModel
import com.example.purritify.ui.screens.device.DevicesBottomSheet
import androidx.compose.foundation.border
import kotlinx.coroutines.isActive
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import android.content.ComponentName
import com.example.purritify.services.PurritifyPlayerService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackPlayerScreen(
    song: SongData,
    isGlobal: Boolean,
    navigateToHome: () -> Unit,
    navigateToLibrary: () -> Unit,
    navigateToProfile: () -> Unit,
    onBackClick: () -> Unit
) {
    // Get the shared PlayerViewModel
    val playerViewModel: PlayerViewModel = viewModel(
        viewModelStoreOwner = LocalContext.current as ComponentActivity
    )

    // Get the DeviceViewModel
    val deviceViewModel: DeviceViewModel = viewModel()

    LaunchedEffect(song) {
        if (playerViewModel.currentSong.value?.id != song.id) {
            playerViewModel.setSong(song)
        }
//        else {
//            playerViewModel.play()
//        }
    }
    val showLikedToast = rememberSuccessToast("Added to liked songs")
    val showUnlikedToast = rememberInfoToast("Removed from liked songs")

    // Collect UI state from the ViewModel.
    val currentSong = playerViewModel.currentSong.collectAsState().value ?: song
    val isPlaying = playerViewModel.isPlaying.collectAsState().value
    val queueSongs = playerViewModel.queue.collectAsState().value
    val shuffleEnabled = playerViewModel.shuffleEnabled.collectAsState().value
    val repeatMode = playerViewModel.repeatMode.collectAsState().value
    val currentDevice = deviceViewModel.currentDevice.collectAsState().value

    val isFavorite = currentSong.isLiked
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showDevicesSheet by remember { mutableStateOf(false) }

    var currentPosition by remember { mutableStateOf(0L) }
    var totalDuration by remember { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()
    val editSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    LaunchedEffect(playerViewModel.getMediaController()) {
        while (true) {
            playerViewModel.getMediaController()?.let { ctrl ->
                currentPosition = ctrl.currentPosition
                totalDuration  = ctrl.duration
            }
            delay(500)
        }
    }

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val token = SessionToken(
            context,
            ComponentName(context, PurritifyPlayerService::class.java)
        )
        val controller = MediaController.Builder(context, token)
            .buildAsync()
            .await()  // require kotlinx-coroutines-play-services
        playerViewModel.setMediaController(controller)
    }

    val dynamicBackground = getDominantColor(currentSong.imageUrl, defaultColor = Color.Black)
    var dragAccumulated by remember { mutableStateOf(0f) }
    val swipeThreshold = 100f
    var showQrDialog by remember { mutableStateOf(false) }

    // Main UI container.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(dynamicBackground)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                    onDragEnd = {
                        if (dragAccumulated > swipeThreshold)
                            playerViewModel.playPrevious()
                        else if (dragAccumulated < -swipeThreshold)
                            playerViewModel.playNext()
                        dragAccumulated = 0f
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(onClick = { showOptionsSheet = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = rememberAsyncImagePainter(
                        model = currentSong.imageUrl,
                        error = rememberAsyncImagePainter(model = "https://via.placeholder.com/400")
                    ),
                    contentDescription = "${currentSong.title} cover",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentSong.title,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier
                            .width(220.dp)
                            .basicMarquee()
                    )

                    Text(
                        text = currentSong.artist,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 16.sp
                    )
                }

                // Queue button opens queue bottom sheet.
                IconButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QueueMusic,
                        contentDescription = "Queue",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Favorite button.
                IconButton(
                    onClick = {
                        val newLiked = !isFavorite
                        playerViewModel.toggleLike(currentSong, newLiked)
                        if (newLiked) showLikedToast() else showUnlikedToast()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
//                Slider(
//                    value = currentPosition / 1000f,
//                    onValueChange = {
//                        currentPosition = (it * 1000).toLong()
//                        playerViewModel.exoPlayer.seekTo(currentPosition)
//                    },
//                    valueRange = 0f..(if (totalDuration > 0) totalDuration / 1000f else 210f),
//                    colors = SliderDefaults.colors(
//                        thumbColor = Color.Transparent,
//                        activeTrackColor = Color.White,
//                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
//                    ),
//                    thumb = {
//                        Box(
//                            modifier = Modifier
//                                .size(20.dp) // size of thumb
//                                .clip(CircleShape)
//                                .background(Color.White)
//                        )
//                    },
//                    modifier = Modifier.fillMaxWidth()
//                )

                Slider(
                    value = currentPosition / 1000f,
                    onValueChange = {
                        currentPosition = (it * 1000).toLong()
                        playerViewModel.seekTo(currentPosition)
                    },
                    valueRange = 0f..(if (totalDuration > 0) totalDuration / 1000f else 210f),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.Transparent, // Make default thumb transparent
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    ),
                    thumb = {
                        // Custom thumb with no default styling interference
                        Box(
                            modifier = Modifier
                                .size(14.dp) // Slightly smaller for better proportion
                                .background(
                                    color = Color.White,
                                    shape = CircleShape
                                )
                                .border(
                                    width = 0.dp,
                                    color = Color.Transparent,
                                    shape = CircleShape
                                )
                        )
                    },
                    track = { sliderState ->
                        // Custom track to ensure no interference
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                        ) {
                            // Inactive track (background)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        color = Color.White.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(2.dp)
                                    )
                            )
                            // Active track (progress)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(sliderState.value / (sliderState.valueRange.endInclusive - sliderState.valueRange.start))
                                    .background(
                                        color = Color.White,
                                        shape = RoundedCornerShape(2.dp)
                                    )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration((currentPosition / 1000).toInt()),
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    Text(
                        text = formatDuration((if (totalDuration > 0) totalDuration else 210_000L).toInt() / 1000),
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle button
                IconButton(
                    onClick = { playerViewModel.toggleShuffle() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) Color(0xFF1DB954) else Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Previous button
                IconButton(
                    onClick = { playerViewModel.playPrevious() },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }

                // Play/Pause button
                IconButton(
                    onClick = {
                        if (isPlaying) playerViewModel.pause() else playerViewModel.play()
                    },
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color.White, CircleShape)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color(0xFFC1184E),
                        modifier = Modifier.size(40.dp)
                    )
                }

                // Next button
                IconButton(
                    onClick = { playerViewModel.playNext() },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }

                // Repeat button
                IconButton(
                    onClick = { playerViewModel.cycleRepeatMode() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = when (repeatMode) {
                            RepeatMode.OFF -> Icons.Default.Repeat
                            RepeatMode.REPEAT_ALL -> Icons.Default.Repeat
                            RepeatMode.REPEAT_ONE -> Icons.Default.RepeatOne
                        },
                        contentDescription = when (repeatMode) {
                            RepeatMode.OFF -> "Repeat Off"
                            RepeatMode.REPEAT_ALL -> "Repeat All"
                            RepeatMode.REPEAT_ONE -> "Repeat One"
                        },
                        tint = when (repeatMode) {
                            RepeatMode.OFF -> Color.White
                            else -> Color(0xFF1DB954)
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Add bottom row with device connection and share buttons
            Spacer(modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Device connection button
                IconButton(
                    onClick = { showDevicesSheet = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DevicesOther,
                        contentDescription = "Connect to a device",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (isGlobal) {
                    IconButton(
                        onClick = {
                            val deepLink = "purrytify://song/${currentSong.id}"
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, deepLink)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share Song")
                            context.startActivity(shareIntent)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = { showQrDialog = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode,
                            contentDescription = "Share via QR",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // Options Bottom Sheet.
        if (showOptionsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showOptionsSheet = false },
                containerColor = Color.Black.copy(alpha = 0.95f),
                contentColor = Color.White,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            ) {
                SongOptionsBottomSheet(
                    song = currentSong,
                    isGlobal = isGlobal,
                    onAddToQueue = {
                        showOptionsSheet = false
                        playerViewModel.addToQueue(currentSong)
                    },
                    onEditSong = {
                        showOptionsSheet = false
                        showEditSheet = true
                    },
                    onDeleteSong = {
                        showOptionsSheet = false
                        scope.launch {
                            val songEntity = SongEntity(
                                id = currentSong.id.toIntOrNull() ?: return@launch,
                                title = currentSong.title,
                                artist = currentSong.artist,
                                filePath = currentSong.audioUrl,
                                artworkPath = currentSong.imageUrl,
                                createdAt = currentSong.createdAt ?: System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis(),
                                userId = currentSong.userId,
                                durationMs = currentSong.durationMs
                            )
                            playerViewModel.deleteSong(songEntity)
                            onBackClick()
                        }
                    }
                )
            }
        }

        // Edit Song Bottom Sheet.
        if (showEditSheet) {
            LaunchedEffect(Unit) {
                editSheetState.expand()
            }
            ModalBottomSheet(
                onDismissRequest = { showEditSheet = false },
                sheetState = editSheetState,
                containerColor = Color(0xFF121212),
                contentColor = Color.White,
//                windowInsets = WindowInsets(0, 0, 0, 0),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            ) {
                UploadOrEditSongBottomSheet(
                    mode = SongSheetMode.EDIT,
                    songToEdit = currentSong,
                    onDismiss = { showEditSheet = false },
                    onSave = { newTitle, newArtist, newAudioPath, newArtworkPath, durationMs ->
                        showEditSheet = false

                        val oldSong = currentSong
                        if (oldSong.id.isBlank()) {
                            return@UploadOrEditSongBottomSheet
                        }

                        scope.launch {
                            val updatedSongEntity = SongEntity(
                                id = oldSong.id.toIntOrNull() ?: return@launch,
                                title = newTitle,
                                artist = newArtist,
                                filePath = newAudioPath,
                                artworkPath = newArtworkPath,
                                createdAt = oldSong.createdAt ?: System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis(),
                                userId = playerViewModel.getCurrentUserId(),
                                durationMs = durationMs
                            )

                            playerViewModel.updateSong(updatedSongEntity)
                        }
                    }
                )
            }
        }

        // Queue Bottom Sheet.
        if (showQueueSheet) {
            ModalBottomSheet(
                onDismissRequest = { showQueueSheet = false },
                containerColor = Color.Black.copy(alpha = 0.95f),
                contentColor = Color.White,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            ) {
                QueueBottomSheet(
                    currentSong = currentSong,
                    queueSongs = queueSongs.toMutableList(),
                    onSongClick = { selectedSong ->
                        playerViewModel.playSong(selectedSong)
                        showQueueSheet = false
                    },
                    onClearQueue = { playerViewModel.clearQueue() },
                    onRemoveFromQueue = { index -> playerViewModel.removeFromQueueAt(index) },
                    onAddToQueue = { playerViewModel.addToQueue(it) },
                    onReorderQueue = { fromIndex, toIndex ->
                        val mutableQueue = queueSongs.toMutableList()
                        val item = mutableQueue.removeAt(fromIndex)
                        mutableQueue.add(toIndex, item)
                        playerViewModel.updateQueueOrder(mutableQueue)
                    },
                    toggleShuffle = { playerViewModel.toggleShuffle() },
                    cycleRepeatMode = { playerViewModel.cycleRepeatMode() },
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode
                )
            }
        }

        // Devices Connection Bottom Sheet
        if (showDevicesSheet) {
            ModalBottomSheet(
                onDismissRequest = { showDevicesSheet = false },
                modifier = Modifier.wrapContentHeight(),
                containerColor = Color(0xFF121212),
                contentColor = Color.White,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
//                windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                DevicesBottomSheet(
                    onDismiss = { showDevicesSheet = false },
                    onDeviceSelected = { deviceId ->
                        // Handle device selection
                        showDevicesSheet = false
                    },
                    onAddBluetoothDevice = {
                        val intent = Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
                        context.startActivity(intent)
                    }
                )
            }
        }

        if (showQrDialog) {
            ShareQrDialog(
                song = currentSong,
                onDismiss = { showQrDialog = false }
            )
        }

    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    currentSong: SongData,
    queueSongs: MutableList<SongData>,
    onSongClick: (SongData) -> Unit,
    onClearQueue: () -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onAddToQueue: (SongData) -> Unit,
    onReorderQueue: (Int, Int) -> Unit,
    toggleShuffle: () -> Unit,
    cycleRepeatMode: () -> Unit,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode
) {
    val reorderableState = rememberReorderableLazyListState(
        onMove = { from, to -> onReorderQueue(from.index, to.index) }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // Draggable handle.
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .background(Color.Gray, RoundedCornerShape(2.dp))
                .align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Header row.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Queue",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            TextButton(onClick = onClearQueue) {
                Text(text = "Clear", color = Color.White)
            }
        }

        // Currently playing section.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Playing",
                fontSize = 16.sp,
                color = Color.Gray,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = currentSong.title,
                fontSize = 16.sp,
                color = Color(0xFF1DB954),
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Queue list with reordering.
        LazyColumn(
            state = reorderableState.listState,
            modifier = Modifier
                .reorderable(reorderableState)
                .detectReorderAfterLongPress(reorderableState)
                .weight(1f) // Take available space
        ) {
            itemsIndexed(
                items = queueSongs,
                key = { index, _ -> index }
            ) { index, song ->
                ReorderableItem(
                    reorderableState = reorderableState,
                    key = index
                ) { isDragging ->
                    val scale = animateFloatAsState(if (isDragging) 1.05f else 1.0f)

                    SwipeableQueueItem(
                        song = song,
                        onClick = { onSongClick(song) },
                        onRemove = { onRemoveFromQueue(index) },
                        onAddAgain = { onAddToQueue(song) },
                        modifier = Modifier.scale(scale.value)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableQueueItem(
    song: SongData,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onAddAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showOptions by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { it * 0.5f },
        confirmValueChange = { dismissValue ->
            when (dismissValue) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    // Swiped right - Add to queue again
                    onAddAgain()
                    false // Don't dismiss, just trigger the action
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    // Swiped left - Remove from queue
                    onRemove()
                    true // Allow dismissal
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val color by animateColorAsState(
                when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> Color(0xFF1DB954) // Green for add
                    SwipeToDismissBoxValue.EndToStart -> Color(0xFFE91E63) // Red for delete
                    else -> Color.Transparent
                }
            )
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                else -> Alignment.Center
            }
            val icon = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Icons.Outlined.QueueMusic
                SwipeToDismissBoxValue.EndToStart -> Icons.Default.Delete
                else -> Icons.Default.Clear
            }
            val scale by animateFloatAsState(
                if (dismissState.targetValue == SwipeToDismissBoxValue.Settled) 0.75f else 1f
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.scale(scale),
                    tint = Color.White
                )
            }
        },
        content = {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .padding(vertical = 8.dp, horizontal = 8.dp)
                    .clickable { onClick() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = "Drag to reorder",
                    tint = Color.Gray,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Image(
                    painter = rememberAsyncImagePainter(
                        model = song.imageUrl,
                        error = rememberAsyncImagePainter(model = "https://via.placeholder.com/60")
                    ),
                    contentDescription = "${song.title} cover",
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Album,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = song.artist,
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }

                Box {
                    IconButton(onClick = { showOptions = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = Color.White
                        )
                    }

                    DropdownMenu(
                        expanded = showOptions,
                        onDismissRequest = { showOptions = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add to Queue Again") },
                            onClick = {
                                showOptions = false
                                onAddAgain()
                            },
                            leadingIcon = { Icon(Icons.Outlined.QueueMusic, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Remove from Queue") },
                            onClick = {
                                showOptions = false
                                onRemove()
                            },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) }
                        )
                    }
                }
            }
        }
    )
}

private fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return "$minutes:${remainingSeconds.toString().padStart(2, '0')}"
}