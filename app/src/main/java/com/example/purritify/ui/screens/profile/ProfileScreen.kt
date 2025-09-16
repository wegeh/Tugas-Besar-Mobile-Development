package com.example.purritify.ui.screens.profile

import android.content.Context
import android.os.Environment
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.purritify.data.models.ProfileResponse
import com.example.purritify.network.ConnectionStatus
import com.example.purritify.ui.screens.noInternet.NoInternetScreen
import com.example.purritify.ui.components.*
import java.time.YearMonth
import com.example.purritify.ui.models.SongData as ModelSongData
import com.example.purritify.ui.components.SongData as ComponentSongData
import com.example.purritify.util.SongEventBus
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.zIndex
import com.example.purritify.data.repository.TopArtistDetail
import com.example.purritify.data.repository.TopSongDetail
import com.example.purritify.ui.dialogs.EditProfileDialog
import com.example.purritify.util.downloadImageToFile
import java.io.File
import java.io.FileWriter
import android.media.MediaScannerConnection
import android.widget.Toast

@Composable
fun ProfileScreen(
    connectionStatus: ConnectionStatus,
    viewModel: ProfileViewModel = hiltViewModel(),
    onLogout: () -> Unit = {},
    onNavigateToTimeListened: () -> Unit = {},
    onNavigateToTopArtists: () -> Unit = {},
    onNavigateToTopSongs: () -> Unit = {},
    onNavigateToStreak: () -> Unit = {},
    onShareCapsule: () -> Unit = {}
) {
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var profileForEdit by remember { mutableStateOf<ProfileResponse?>(null) }
    val baseUrl = "http://34.101.226.132:3000"

    if (connectionStatus != ConnectionStatus.Available) {
        NoInternetScreen(
            onRetryClick = { viewModel.fetchProfile() }
        )
        return
    }

    val uiState by viewModel.uiState.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val capsuleData by viewModel.capsule.collectAsState()

    val gradientColors = listOf(
        Color(0xFF1A5D7E),
        Color(0xFF000000)
    )

    LaunchedEffect(Unit) {
        SongEventBus.analyticsChanged.collect {
            viewModel.fetchCapsuleData()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = gradientColors
                )
            )
    ) {
        TopAppBar(
            modifier = Modifier.align(Alignment.TopCenter),
            onEditProfileClick = {
                val state = uiState
                if (state is ProfileUiState.Success) {
                    profileForEdit = state.profile
                    showEditProfileDialog = true
                }
            },
            onLogoutClick = onLogout
        )

        when (val state = uiState) {
            is ProfileUiState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color(0xFFFFD700) // Gold color
                )
            }
            is ProfileUiState.Error -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Error: ${state.message}",
                        color = Color.Red,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.fetchProfile() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD700)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Retry",
                            tint = Color.Black
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Retry",
                            color = Color.Black
                        )
                    }
                }
            }
            is ProfileUiState.Success -> {
                ProfileContent(
                    profile = state.profile,
                    stats = stats,
                    onEditProfileClick = {
                            profileForEdit = state.profile
                            showEditProfileDialog = true
                    },
                    onNavigateToTimeListened = onNavigateToTimeListened,
                    onNavigateToTopArtists = onNavigateToTopArtists,
                    onNavigateToTopSongs = onNavigateToTopSongs,
                    onNavigateToStreak = onNavigateToStreak,
                    capsuleData = capsuleData,
                    onShareCapsule = onShareCapsule,
                )
            }
        }
        Log.d("ProfileScreen", "profileForEdit = $profileForEdit")
        Log.d("ProfileScreen", "profilePhoto = ${profileForEdit?.profilePhoto}")

        if (showEditProfileDialog && profileForEdit != null) {
            val profile = profileForEdit!!
            val profilePhotoUrl = profile.profilePhoto
                .takeIf { it.isNotBlank() }
                ?.let { "$baseUrl/uploads/profile-picture/$it" }
                ?: "$baseUrl/uploads/profile-picture/dummy.png"

            val context = LocalContext.current
            val oldPhotoFile = remember { mutableStateOf<File?>(null) }
            LaunchedEffect(profilePhotoUrl) {
                oldPhotoFile.value = downloadImageToFile(context, profilePhotoUrl, "profile_photo_old.jpg")
            }

            EditProfileDialog(
                initialPhotoUrl = profilePhotoUrl,
                initialLocation = profileForEdit?.location ?: "",
                oldPhotoFile = oldPhotoFile.value,
                onDismiss = { showEditProfileDialog = false },
                onSave = { location, photoFile ->
                    showEditProfileDialog = false
                    viewModel.updateProfile(location, photoFile)
                }
            )
        }
    }
}

@Composable
fun TopAppBar(
    modifier: Modifier = Modifier,
    onEditProfileClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .zIndex(1f)
    ) {
        // Just the 3-dot menu without background
        IconButton(
            onClick = { showMenu = true },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Menu",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        // Spotify-style dropdown menu
        if (showMenu) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 8.dp)
                    .zIndex(1f)
            ) {
                Surface(
                    color = Color(0xFF212121), // Spotify's menu background color
                    shape = RoundedCornerShape(4.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier.width(220.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        // Logout option
                        SpotifyMenuItem(
                            text = "Log out",
                            icon = Icons.AutoMirrored.Filled.Logout,
                            onClick = {
                                showMenu = false
                                showLogoutDialog = true
                            }
                        )
                    }
                }
            }

            // Invisible overlay to capture clicks outside the menu
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        onClick = { showMenu = false },
                        indication = null, // No ripple effect
                        interactionSource = remember { MutableInteractionSource() }
                    )
            )
        }
    }

    if (showLogoutDialog) {
        LogoutConfirmationDialog(
            onDismiss = { showLogoutDialog = false },
            onConfirm = {
                showLogoutDialog = false
                onLogoutClick()
            }
        )
    }
}

@Composable
fun SpotifyMenuItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    trailingIcon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = text,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )

        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun LogoutConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF212121), // Darker background to match Spotify
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Logout",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Text(
                    text = "Are you sure you want to logout?",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Cancel button - Spotify style
                    OutlinedButton(
                        onClick = onDismiss,
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = SolidColor(Color(0xFF1DB954)) // Spotify green
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF1DB954)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text(
                            text = "CANCEL",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    // Logout button - Spotify style
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE91429) // Spotify red
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text(
                            text = "LOGOUT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

fun downloadCapsuleAsCsv(
    context: Context,
    month: String,
    year: String,
    totalMinutes: Int,
    dailyAverage: Int,
    dailyData: List<Pair<Int, Int>>, // (day, minutes)
    topArtists: List<TopArtistDetail>,
    topSongs: List<TopSongDetail>,
    streakDays: Int?,
    streakTitle: String?,
    streakArtist: String?,
    streakRange: String?
): String {
    val fileName = "sound_capsule_${year}_${month}.csv"
    val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
    val file = File(dir, fileName)

    try {
        FileWriter(file).use { writer ->
            writer.appendLine("Sound Capsule Summary")
            writer.appendLine("Month,$month")
            writer.appendLine("Year,$year")
            writer.appendLine("Total Minutes,$totalMinutes")
            writer.appendLine("Daily Average,$dailyAverage")
            writer.appendLine()

            writer.appendLine("Top Artists")
            writer.appendLine("Position,Name,Plays")
            for (artist in topArtists) {
                writer.appendLine("${artist.position},${artist.name},${artist.plays}")
            }
            writer.appendLine()

            writer.appendLine("Top Songs")
            writer.appendLine("Position,Title,Artist,Plays")
            for (song in topSongs) {
                writer.appendLine("${song.position},${song.title},${song.artist},${song.plays}")
            }
            writer.appendLine()

            if (streakDays != null && streakDays >= 2) {
                writer.appendLine("Streak Info")
                writer.appendLine("Days,Song Title,Artist,Date Range")
                writer.appendLine("$streakDays,$streakTitle,$streakArtist,$streakRange")
                writer.appendLine()
            }

            writer.appendLine("Daily Listening")
            writer.appendLine("Day,Minutes Listened")
            for ((day, minutes) in dailyData) {
                writer.appendLine("$day,$minutes")
            }
        }

        MediaScannerConnection.scanFile(
            context,
            arrayOf(file.absolutePath),
            arrayOf("text/csv"),
            null
        )

        Toast.makeText(context, "CSV saved!", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to save CSV: ${e.message}", Toast.LENGTH_LONG).show()
        e.printStackTrace()
    }
    return file.absolutePath
}

@Composable
fun ProfileContent(
    profile: ProfileResponse,
    stats: ProfileStats,
    onEditProfileClick: () -> Unit,
    onNavigateToTimeListened: () -> Unit,
    onNavigateToTopArtists: () -> Unit,
    onNavigateToTopSongs: () -> Unit,
    onNavigateToStreak: () -> Unit,
    capsuleData: SoundCapsuleUiData?,
    onShareCapsule: () -> Unit,
) {
    SideEffect {
        Log.d("ProfileContent", "capsuleData from VM = $capsuleData")
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            // ← add these two lines
            .verticalScroll(rememberScrollState())
            .padding(top = 40.dp, bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        // Profile Photo
        Box(
            modifier = Modifier
                .size(120.dp)
                .padding(8.dp)
        ) {
            val baseUrl = "http://34.101.226.132:3000"
//           val fullProfilePhotoUrl = "$baseUrl/uploads/profile-picture/dummy.png"
             val fullProfilePhotoUrl = "$baseUrl/uploads/profile-picture/${profile.profilePhoto}"
            Image(
                painter = rememberAsyncImagePainter(
                    ImageRequest.Builder(LocalContext.current)
                        .data(data = fullProfilePhotoUrl)
                        .crossfade(true)
                        .build()
                ),
                contentDescription = "Profile Photo",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(2.dp, Color(0xFF1E88E5), CircleShape),
                contentScale = ContentScale.Crop
            )

            // Edit button
            IconButton(
                onClick = onEditProfileClick,
                modifier = Modifier
                    .size(36.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit Profile",
                    tint = Color.Black,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Username
        Text(
            text = profile.username,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Location
        Text(
            text = profile.location,
            color = Color.Gray,
            fontSize = 16.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Edit Profile Button
        Button(
            onClick = onEditProfileClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF333333)
            ),
            modifier = Modifier
                .width(200.dp)
                .height(48.dp)
        ) {
            Text(
                text = "Edit Profile",
                color = Color.White,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(48.dp))
        val now = YearMonth.now()
        // Stats nanti diganti (masih static)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StatItem(value = stats.songs, label = "SONGS")
            StatItem(value = stats.liked, label = "LIKED")
            StatItem(value = stats.listened, label = "LISTENED")
        }

        Spacer(modifier = Modifier.height(32.dp))
        if (capsuleData == null) {
            val now = YearMonth.now()
            Text(
                "No data available for " +
                        "${now.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${now.year}",
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.padding(16.dp)
            )
        } else {
            capsuleData.topArtist
                ?.takeIf { capsuleData.topSong != null }
                ?.let { artist ->
                    val song      = capsuleData.topSong!!
                    val streak    = capsuleData.streakData
                    val context = LocalContext.current
                    SoundCapsule(
                        capsuleData = SoundCapsuleData(
                            month         = capsuleData.month,
                            year          = capsuleData.year,
                            timeListened  = capsuleData.timeListened,
                            dailyAverage  = capsuleData.dailyAverage,
                            dailyData     = capsuleData.dailyData,
                            topArtists    = capsuleData.topArtists,
                            topSongs      = capsuleData.topSongs,
                            topArtist     = artist,
                            topSong       = ComponentSongData(
                                title    = song.title,
                                artist   = song.artist,
                                imageUrl = song.imageUrl
                            ),
                            streak        = streak
                        ),
                        onTimeListenedClick = onNavigateToTimeListened,
                        onTopArtistClick    = onNavigateToTopArtists,
                        onTopSongClick      = onNavigateToTopSongs,
                        onStreakClick       = onNavigateToStreak,
                        onDownloadClick = {
                            val csvPath = downloadCapsuleAsCsv(
                                context       = context,
                                month         = capsuleData.month,
                                year          = capsuleData.year,
                                totalMinutes  = capsuleData.timeListened,
                                dailyAverage  = capsuleData.dailyAverage,
                                dailyData     = capsuleData.dailyData,
                                topArtists    = capsuleData.topArtists,
                                topSongs      = capsuleData.topSongs,
                                streakDays    = capsuleData.streakData?.days,
                                streakTitle   = capsuleData.streakData?.songTitle,
                                streakArtist  = capsuleData.streakData?.artistName,
                                streakRange   = capsuleData.streakData?.dateRange
                            )
                            Log.d("CSV", "File saved at $csvPath")
                        },
                        onShareClick        = onShareCapsule
                    )
                }
                ?: run {
                    TimeListenedItem(
                        minutes = capsuleData.timeListened,
                        onClick = onNavigateToTimeListened
                    )
                }
        }
    }
}

@Composable
fun StatItem(value: Int, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = Color.Gray,
            fontSize = 14.sp
        )
    }
}
