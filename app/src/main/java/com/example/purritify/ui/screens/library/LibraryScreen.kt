package com.example.purritify.ui.screens.library

import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.purritify.R
import com.example.purritify.ui.models.SongData
import com.google.gson.Gson
import com.example.purritify.data.local.SongEntity
import com.example.purritify.data.local.parseDurationToMillis
import com.example.purritify.ui.screens.trackplayer.PlayerViewModel
import com.example.purritify.ui.components.SongOptionsBottomSheet
import com.example.purritify.ui.components.SongSheetMode
import com.example.purritify.ui.components.UploadOrEditSongBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    navigateToSongDetails: (String, Boolean) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val context = LocalContext.current

    val allSongsBE by viewModel.allSongs.collectAsState()
    val likedSongsBE by viewModel.likedSongs.collectAsState()
    val downloadedSongsBE by viewModel.downloadSongs.collectAsState()

    val selectedTab by viewModel.selectedTab.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }

    val playerViewModel: PlayerViewModel = viewModel(
        viewModelStoreOwner = LocalContext.current as ComponentActivity
    )
    val likedSongs by viewModel.likedSongsUi.collectAsState()

    val allSongs = allSongsBE
//    val likedSongs = likedSongsBE
    val downloadedSongs = downloadedSongsBE

    LaunchedEffect(selectedTab) {
        if (selectedTab == 1) {
            viewModel.refreshLikedSongs()
        }
    }

    LaunchedEffect(true) {
        viewModel.allSongs.collect {
            Log.d("LibraryScreen", "All songs updated, total: ${it.size}")
        }
    }

    var showOptionsSheet by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var selectedSongForOptions by remember { mutableStateOf<SongData?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    val onMoreClick: (SongData) -> Unit = { song ->
        selectedSongForOptions = song
        showOptionsSheet = true
    }


    val currentSongs = when (selectedTab) {
        0 -> allSongs
        1 -> likedSongs
        2 -> downloadedSongs
        else -> allSongs
    }

    val filteredSongs = if (searchQuery.isEmpty()) {
        currentSongs
    } else {
        currentSongs.filter { song ->
            song.title.contains(searchQuery, ignoreCase = true) ||
                    song.artist.contains(searchQuery, ignoreCase = true)
        }
    }

    val currentSongsState by rememberUpdatedState(currentSongs)

    val onSongSelected: (SongData) -> Unit = remember(currentSongsState) {
        { selectedSong ->
            Log.d("LibraryScreen", "currentSongs = ${Gson().toJson(currentSongsState)}")
            playerViewModel.setPlaylist(currentSongsState, selectedSong)
            val songJson = Uri.encode(Gson().toJson(selectedSong))
            navigateToSongDetails(songJson, false)
        }
    }

    val addSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    // Handle QR code detection
    val handleQrCodeDetected: (String) -> Unit = { qrCode ->
        showQrScanner = false

        if (qrCode.startsWith("spotify:track:") || qrCode.startsWith("purritify://song/")) {
            val songId = qrCode.substringAfterLast(":")
            val song = currentSongs.find { it.id == songId }
            if (song != null) {
                onSongSelected(song)
            } else {
                // belom
            }
        }
    }

    // QR Scanner Screen
    if (showQrScanner) {
        QrScannerScreen(
            onClose = { showQrScanner = false },
            navigateToSongDetails = navigateToSongDetails,
            playerViewModel = playerViewModel,
            libraryViewModel = viewModel
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Library",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Row {
                    // QR Scan button
                    IconButton(onClick = { showQrScanner = true }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_qr_scan),
                            contentDescription = "Scan QR Code",
                            tint = Color.White
                        )
                    }

                    // Add button
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add",
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            color = if (selectedTab == 0) Color(0xFF4CAF50) else Color(0xFF333333),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { viewModel.setSelectedTab(0) }
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "All",
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .background(
                            color = if (selectedTab == 1) Color(0xFF4CAF50) else Color(0xFF333333),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { viewModel.setSelectedTab(1) }
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Liked",
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(
                            color = if (selectedTab == 2) Color(0xFF4CAF50) else Color(0xFF333333),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { viewModel.setSelectedTab(2) }
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Text("Downloaded", color = Color.White, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search songs or artists") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = Color(0xFF333333),
                        shape = RoundedCornerShape(16.dp)
                    ),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedPlaceholderColor = Color.LightGray,
                    unfocusedPlaceholderColor = Color.LightGray,
                    focusedContainerColor = Color(0xFF333333),
                    unfocusedContainerColor = Color(0xFF333333),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )

            )

            Spacer(modifier = Modifier.height(20.dp))

            AndroidView(
                factory = { ctx ->
                    RecyclerView(ctx).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        layoutManager = LinearLayoutManager(ctx)
                        adapter = SongsAdapter(onSongClick = onSongSelected, onMoreClick = onMoreClick)
                        setPadding(0, 20, 0, 0)
                    }
                },
                update = { recyclerView ->
                    (recyclerView.adapter as? SongsAdapter)?.submitList(filteredSongs)
                },
                modifier = Modifier.fillMaxSize()
            )

            if (showOptionsSheet && selectedSongForOptions != null) {
                ModalBottomSheet(
                    onDismissRequest = { showOptionsSheet = false },
                    containerColor = Color.Black.copy(alpha = 0.95f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                ) {
                    SongOptionsBottomSheet(
                        song = selectedSongForOptions!!,
                        isGlobal = false,
                        onAddToQueue = {
                            playerViewModel.addToQueue(selectedSongForOptions!!)
                            showOptionsSheet = false
                        },
                        onEditSong = {
                            showOptionsSheet = false
                            showEditSheet = true
                        } ,
                        onDeleteSong = {
                            showOptionsSheet = false
                            selectedSongForOptions?.let { song ->
                                val songEntity = SongEntity(
                                    id = song.id.toIntOrNull() ?: return@let,
                                    title = song.title,
                                    artist = song.artist,
                                    filePath = song.audioUrl,
                                    artworkPath = song.imageUrl,
                                    createdAt = song.createdAt ?: System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis(),
                                    userId = song.userId,
                                    durationMs = song.durationMs
                                )

                                viewModel.deleteSong(songEntity)
                                playerViewModel.deleteSong(songEntity)
                            }
                        }
                    )
                }
            }

            if (showEditSheet && selectedSongForOptions != null) {
                ModalBottomSheet(
                    onDismissRequest = { showOptionsSheet = false },
                    sheetState = addSheetState,
                    containerColor = Color.Black.copy(alpha = 0.95f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                ) {
                    UploadOrEditSongBottomSheet(
                        mode = SongSheetMode.EDIT,
                        songToEdit = selectedSongForOptions!!,
                        onDismiss = { showEditSheet = false },
                        onSave = { title: String, artist: String, audioPath: String, artworkPath: String, durationMs: Long ->
                            selectedSongForOptions?.let { oldSong ->
                                val updatedSong = SongEntity(
                                    id = oldSong.id.toIntOrNull() ?: return@let,
                                    title = title,
                                    artist = artist,
                                    filePath = audioPath,
                                    artworkPath = artworkPath,
                                    createdAt = oldSong.createdAt ?: System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis(),
                                    userId = oldSong.userId,
                                    downloaded = oldSong.downloaded,
                                    durationMs = durationMs
                                )
                                viewModel.updateSong(updatedSong)
                                val current = playerViewModel.currentSong.value
                                if (current != null && current.id == oldSong.id) {
                                    playerViewModel.setSong(
                                        current.copy(
                                            title = title,
                                            artist = artist,
                                            audioUrl = audioPath,
                                            imageUrl = artworkPath
                                        ),
                                        forceUpdate = true
                                    )

                                }
                            }
                            showEditSheet = false
                        }

                    )
                }
            }
            if (showAddDialog) {
                ModalBottomSheet(
                    onDismissRequest = { showAddDialog = false },
                    sheetState = addSheetState,
                    containerColor = Color.Black.copy(alpha = 0.95f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                ) {
                    UploadOrEditSongBottomSheet(
                        mode = SongSheetMode.UPLOAD,
                        onDismiss = { showAddDialog = false },
                        onSave = { title: String, artist: String, audioPath: String, artworkPath: String, durationMs: Long ->
                            val currentTime = System.currentTimeMillis()
                            val newSong = SongEntity(
                                title = title,
                                artist = artist,
                                filePath = audioPath,
                                artworkPath = artworkPath,
                                createdAt = currentTime,
                                updatedAt = currentTime,
                                userId = viewModel.getCurrentUserId(),
                                durationMs = durationMs
                            )
                            viewModel.addSong(newSong)
                            showAddDialog = false
                        }
                    )
                }
            }
        }
    }
}

//fun SongEntity.toSongData(): SongData {
//    return SongData(
//        id = id.toString(),
//        title = title,
//        artist = artist,
//        imageUrl = artworkPath,
//        audioUrl = filePath,
//        isLiked = liked,
//        userId = userId,
//        createdAt = createdAt,
//        updatedAt = updatedAt,
//        lastPlayed = lastPlayed,
//        downloaded = downloaded
//    )
//}
