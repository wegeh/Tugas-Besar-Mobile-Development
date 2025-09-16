package com.example.purritify.ui.dialogs

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.purritify.data.local.SongEntity
import com.example.purritify.ui.components.rememberSuccessToast
import com.example.purritify.util.LocalFileService
import com.example.purritify.util.retrieveMetadata
import com.example.purritify.ui.screens.library.LibraryViewModel
import com.example.purritify.ui.components.rememberSuccessToast
import kotlinx.coroutines.launch
//
//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun AddSongDialog(
//    onDismiss: () -> Unit,
//    viewModel: LibraryViewModel = hiltViewModel()
//) {
//    var title by remember { mutableStateOf("") }
//    var artist by remember { mutableStateOf("") }
//    // Raw URIs picked by the user.
//    var photoUri by remember { mutableStateOf<Uri?>(null) }
//    var fileUri by remember { mutableStateOf<Uri?>(null) }
//    // Local file paths after copying the files into internal storage.
//    var localPhotoPath by remember { mutableStateOf<String?>(null) }
//    var localAudioPath by remember { mutableStateOf<String?>(null) }
//    var errorMessage by remember { mutableStateOf("") }
//    val context = LocalContext.current
//    val scope = rememberCoroutineScope()
//    val successToast = rememberSuccessToast("Song uploaded successfully!")
//
//    // Launchers for real file pickers.
//    val photoPickerLauncher = rememberLauncherForActivityResult(
//        contract = ActivityResultContracts.GetContent(),
//        onResult = { uri: Uri? ->
//            photoUri = uri
//            if (uri != null) {
//                Log.d("AddSongDialog", "Photo selected: $uri")
//                // Copy the photo to local storage.
//                val path = LocalFileService.copyFileToLocalStorage(context, uri, subDir = "photos")
//                if (path != null) {
//                    localPhotoPath = path
//                    errorMessage = ""
//                } else {
//                    errorMessage = "Failed to copy photo file"
//                    localPhotoPath = null
//                }
//            } else {
//                Log.e("AddSongDialog", "No photo selected")
//                localPhotoPath = null
//            }
//        }
//    )
//    val filePickerLauncher = rememberLauncherForActivityResult(
//        contract = ActivityResultContracts.GetContent(),
//        onResult = { uri: Uri? ->
//            fileUri = uri
//            if (uri != null) {
//                Log.d("AddSongDialog", "Audio file selected: $uri")
//                // Copy the audio file to local storage.
//                val path = LocalFileService.copyFileToLocalStorage(context, uri)
//                if (path != null) {
//                    localAudioPath = path
//                    Log.d("AddSongDialog", "Local audio path: $localAudioPath")
//                    // Immediately retrieve metadata to auto-fill text fields.
//                    val (autoTitle, autoArtist) = retrieveMetadata(path)
//                    Log.d("AddSongDialog", "Retrieved metadata: title=$autoTitle, artist=$autoArtist")
//                    if (!autoTitle.isNullOrBlank()) title = autoTitle
//                    if (!autoArtist.isNullOrBlank()) artist = autoArtist
//                    errorMessage = ""
//                } else {
//                    errorMessage = "Failed to copy audio file to local storage"
//                    Log.e("AddSongDialog", errorMessage)
//                    localAudioPath = null
//                }
//            } else {
//                Log.e("AddSongDialog", "No audio file selected")
//                localAudioPath = null
//            }
//        }
//    )
//
//    Dialog(
//        onDismissRequest = onDismiss,
//        properties = DialogProperties(
//            dismissOnBackPress = true,
//            dismissOnClickOutside = true,
//            usePlatformDefaultWidth = false
//        )
//    ) {
//        Box(
//            modifier = Modifier
//                .fillMaxWidth(0.92f)
//                .wrapContentHeight()
//                .clip(RoundedCornerShape(12.dp))
//                .background(Color(0xFF121212))
//                .padding(24.dp)
//        ) {
//            Column(modifier = Modifier.fillMaxWidth()) {
//                // Header
//                Text(
//                    text = "Upload Song",
//                    color = Color.White,
//                    fontSize = 20.sp,
//                    fontWeight = FontWeight.Bold,
//                    modifier = Modifier.padding(bottom = 24.dp)
//                )
//                // Upload containers for Photo and Audio File
//                Row(
//                    modifier = Modifier.fillMaxWidth(),
//                    horizontalArrangement = Arrangement.spacedBy(16.dp)
//                ) {
//                    UploadContainerFigma(
//                        title = "Upload Photo",
//                        icon = Icons.Filled.Image,
//                        isUploaded = localPhotoPath != null,
//                        onClick = { photoPickerLauncher.launch("image/*") },
//                        modifier = Modifier.weight(1f)
//                    )
//                    UploadContainerFigma(
//                        title = "Upload File",
//                        icon = Icons.Filled.MusicNote,
//                        isUploaded = localAudioPath != null,
//                        onClick = { filePickerLauncher.launch("audio/*") },
//                        modifier = Modifier.weight(1f)
//                    )
//                }
//                Spacer(modifier = Modifier.height(24.dp))
//                // Title field
//                Text(
//                    text = "Title",
//                    color = Color.White,
//                    fontSize = 16.sp,
//                    fontWeight = FontWeight.Medium,
//                    modifier = Modifier.padding(bottom = 8.dp)
//                )
//                TextField(
//                    value = title,
//                    onValueChange = { title = it },
//                    placeholder = { Text("Title", color = Color.Gray) },
//                    textStyle = LocalTextStyle.current.copy(color = Color.White),
//                    colors = TextFieldDefaults.colors(
//                        focusedIndicatorColor = Color(0xFF1DB955),
//                        unfocusedIndicatorColor = Color.Gray,
//                        cursorColor = Color(0xFF1DB955),
//                        focusedLabelColor = Color(0xFF1DB955),
//                        unfocusedLabelColor = Color.Gray
//                    ),
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .clip(RoundedCornerShape(4.dp)),
//                    singleLine = true
//                )
//                Spacer(modifier = Modifier.height(16.dp))
//                // Artist field
//                Text(
//                    text = "Artist",
//                    color = Color.White,
//                    fontSize = 16.sp,
//                    fontWeight = FontWeight.Medium,
//                    modifier = Modifier.padding(bottom = 8.dp)
//                )
//                TextField(
//                    value = artist,
//                    onValueChange = { artist = it },
//                    placeholder = { Text("Artist", color = Color.Gray) },
//                    textStyle = LocalTextStyle.current.copy(color = Color.White),
//                    colors = TextFieldDefaults.colors(
//                        focusedIndicatorColor = Color(0xFF1DB955),
//                        unfocusedIndicatorColor = Color.Gray,
//                        cursorColor = Color(0xFF1DB955),
//                        focusedLabelColor = Color(0xFF1DB955),
//                        unfocusedLabelColor = Color.Gray
//                    ),
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .clip(RoundedCornerShape(4.dp)),
//                    singleLine = true
//                )
//                // Display error message if any.
//                if (errorMessage.isNotEmpty()) {
//                    Spacer(modifier = Modifier.height(8.dp))
//                    Text(
//                        text = errorMessage,
//                        color = Color.Red,
//                        fontSize = 14.sp,
//                        modifier = Modifier.align(Alignment.CenterHorizontally)
//                    )
//                }
//                Spacer(modifier = Modifier.height(32.dp))
//                // Buttons row
//                Row(
//                    modifier = Modifier.fillMaxWidth(),
//                    horizontalArrangement = Arrangement.spacedBy(16.dp)
//                ) {
//                    // Cancel Button
//                    Button(
//                        onClick = onDismiss,
//                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333)),
//                        shape = RoundedCornerShape(50),
//                        modifier = Modifier
//                            .weight(1f)
//                            .height(50.dp)
//                    ) {
//                        Text(
//                            text = "Cancel",
//                            fontSize = 16.sp,
//                            fontWeight = FontWeight.Medium,
//                            color = Color.White
//                        )
//                    }
//                    // Save Button
//                    Button(
//                        onClick = {
//                            scope.launch {
//                                val audioPath = localAudioPath
//                                val photoPath = localPhotoPath
//
//                                if (photoPath != null && audioPath != null) {
//                                    Log.d("AddSongDialog", "Local photo path: $photoPath")
//                                    Log.d("AddSongDialog", "Local audio path: $audioPath")
//
//                                    val (autoTitle, autoArtist) = retrieveMetadata(audioPath)
//                                    Log.d("AddSongDialog", "Retrieved metadata: title=$autoTitle, artist=$autoArtist")
//
//                                    val finalTitle = if (title.isNotBlank()) title else autoTitle ?: ""
//                                    val finalArtist = if (artist.isNotBlank()) artist else autoArtist ?: ""
//                                    val currentTime = System.currentTimeMillis()
//
//                                    val newSongEntity = SongEntity(
//                                        title = finalTitle,
//                                        artist = finalArtist,
//                                        filePath = audioPath,
//                                        artworkPath = photoPath,
//                                        createdAt = currentTime,
//                                        updatedAt = currentTime,
//                                        userId = viewModel.getCurrentUserId(),
//                                        durationMs =
//                                    )
//                                    viewModel.addSong(newSongEntity)
//                                    Log.d("AddSongDialog", "Song saved: $newSongEntity")
//                                    successToast()
//                                    onDismiss()
//                                }
//                            }
//                        },
//                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB955)),
//                        shape = RoundedCornerShape(50),
//                        modifier = Modifier
//                            .weight(1f)
//                            .height(50.dp),
//                        enabled = title.isNotBlank() && artist.isNotBlank() && localPhotoPath != null && localAudioPath != null
//                    ) {
//                        Text(
//                            text = "Save",
//                            fontSize = 16.sp,
//                            fontWeight = FontWeight.Medium,
//                            color = Color.White
//                        )
//                    }
//                }
//            }
//        }
//    }
//}
//
@Composable
fun UploadContainerFigma(
    title: String,
    icon: ImageVector,
    isUploaded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .border(
                width = 1.dp,
                color = Color.Gray,
                shape = RoundedCornerShape(8.dp)
            )
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF212121))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (title == "Upload Photo") {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = title,
                    tint = Color.Gray,
                    modifier = Modifier.size(32.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        for (i in 1..5) {
                            val height = when (i) {
                                1, 5 -> 8.dp
                                2, 4 -> 16.dp
                                else -> 24.dp
                            }
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(height)
                                    .background(Color.Gray)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                color = Color.Gray,
                fontSize = 12.sp
            )
            if (isUploaded) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓",
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
