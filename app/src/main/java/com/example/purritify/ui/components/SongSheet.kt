package com.example.purritify.ui.components

import android.content.Context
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.purritify.ui.dialogs.UploadContainerFigma
import com.example.purritify.ui.models.SongData
import com.example.purritify.util.LocalFileService
import com.example.purritify.util.retrieveMetadata
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadOrEditSongBottomSheet(
    mode: SongSheetMode,
    songToEdit: SongData? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, artist: String, audioPath: String, artworkPath: String, durationMs: Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var durationMs by remember { mutableStateOf<Long?>(null) }

    // Sanitizer
    fun sanitizeInput(input: String): String {
        return input
            .replace(Regex("[^\\p{Print}\\p{Space}]"), "") 
            .take(100) 
    }
    fun isValidImageHeader(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                // Baca 12 byte pertama (cukup untuk banyak format gambar)
                val header = ByteArray(12)
                val bytesRead = inputStream.read(header, 0, header.size)
                if (bytesRead < 3) return false  

                // JPEG/JPG: Header harus dimulai dengan FF D8 FF.
                if (header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) {
 
                    if (bytesRead >= 10) {
                        val marker = header.copyOfRange(6, 10).toString(Charsets.US_ASCII)

                    }
                    return true
                }

                // PNG: Header 8 byte harus sama dengan 89 50 4E 47 0D 0A 1A 0A
                if (bytesRead >= 8) {
                    if (header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
                        header[2] == 0x4E.toByte() && header[3] == 0x47.toByte() &&
                        header[4] == 0x0D.toByte() && header[5] == 0x0A.toByte() &&
                        header[6] == 0x1A.toByte() && header[7] == 0x0A.toByte()) {
                        return true
                    }
                }

                // GIF: Header 6 byte harus "GIF87a" atau "GIF89a"
                if (bytesRead >= 6) {
                    val headerStr = header.copyOfRange(0, 6).toString(Charsets.US_ASCII)
                    if (headerStr == "GIF87a" || headerStr == "GIF89a") {
                        return true
                    }
                }

                // BMP: Header 2 byte harus dimulai dengan "BM"
                if (bytesRead >= 2) {
                    if (header[0] == 'B'.toByte() && header[1] == 'M'.toByte()) {
                        return true
                    }
                }

                false
            } ?: false
        } catch (e: Exception) {
            false
        }
    }

    fun isValidAudioHeader(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                
                val header = ByteArray(12)
                val bytesRead = inputStream.read(header, 0, header.size)
                if (bytesRead < 3) return false // Need at least 3 bytes for a basic check


                val headerStr = header.copyOfRange(0, 3).toString(Charsets.US_ASCII)
                if (headerStr == "ID3") return true


                if (bytesRead >= 2) {
                    if (header[0] == 0xFF.toByte() && (header[1].toInt() and 0xE0) == 0xE0) {
                        return true
                    }
                }


                // WAV files (RIFF format) start with "RIFF" (ASCII: 52 49 46 46) and have "WAVE" at offset 8.
                if (bytesRead >= 12) {
                    val riff = header.copyOfRange(0, 4).toString(Charsets.US_ASCII)
                    val wave = header.copyOfRange(8, 12).toString(Charsets.US_ASCII)
                    if (riff == "RIFF" && wave == "WAVE") {
                        return true
                    }
                }

      
                // M4A files are usually in an MP4 container. They often contain an "ftyp" box at offset 4.
                if (bytesRead >= 8) {
                    val ftyp = header.copyOfRange(4, 8).toString(Charsets.US_ASCII)
                    if (ftyp == "ftyp") return true
                }

                false
            } ?: false
        } catch (e: Exception) {
            false
        }
    }


    var title by remember { mutableStateOf(sanitizeInput(songToEdit?.title ?: "")) }
    var artist by remember { mutableStateOf(sanitizeInput(songToEdit?.artist ?: "")) }
    var errorMessage by remember { mutableStateOf("") }

    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var fileUri by remember { mutableStateOf<Uri?>(null) }

    var localPhotoPath by remember { mutableStateOf(songToEdit?.imageUrl) }
    var localAudioPath by remember { mutableStateOf(songToEdit?.audioUrl) }
    val editSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            photoUri = uri
            uri?.let {
                // Pertama, pastikan file itu gambar dengan memeriksa header
                if (!isValidImageHeader(context, it)) {
                    errorMessage = "File is not a valid image."
                    return@let
                }

                val mimeType = context.contentResolver.getType(it)
                if (mimeType?.startsWith("image/") == true) {
                    val path = LocalFileService.copyFileToLocalStorage(context, it, subDir = "photos")
                    if (path != null) {
                        localPhotoPath = path
                        errorMessage = ""
                    } else {
                        errorMessage = "Failed to copy image file."
                    }
                } else {
                    errorMessage = "Invalid image file type."
                }
            }
        }
    )

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            fileUri = uri
            uri?.let {
                val mimeType = context.contentResolver.getType(it)
                if (mimeType?.startsWith("audio/") == true) {
                    if (!isValidAudioHeader(context, it)) {
                        errorMessage = "The selected file is not a valid audio file."
                        return@let
                    }
                    val path = LocalFileService.copyFileToLocalStorage(context, it)
                    if (path != null) {
                        localAudioPath = path
                        val (autoTitle, autoArtist) = retrieveMetadata(path)
                        if (title.isBlank()) title = sanitizeInput(autoTitle ?: "")
                        if (artist.isBlank()) artist = sanitizeInput(autoArtist ?: "")
                        try {
                            val retriever = android.media.MediaMetadataRetriever()
                            retriever.setDataSource(path)
                            val durStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                            retriever.release()
                            durationMs = durStr?.toLongOrNull()
                            Log.d("UploadSheet", "Extracted durationMs = $durationMs")
                        } catch (e: Exception) {
                            Log.e("UploadSheet", "Failed to extract duration", e)
                            durationMs = null
                        }
                        errorMessage = ""
                    } else {
                        errorMessage = "Failed to copy audio file."
                    }
                } else {
                    errorMessage = "Invalid audio file type."
                }
            }
        }
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.Black,
        sheetState = editSheetState,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.ime)
                .imePadding(),
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                text = if (mode == SongSheetMode.UPLOAD) "Upload Song" else "Edit Song",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                UploadContainerFigma(
                    title = "Upload Photo",
                    icon = Icons.Default.Image,
                    isUploaded = localPhotoPath != null,
                    onClick = { photoPickerLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f)
                )
                UploadContainerFigma(
                    title = "Upload File",
                    icon = Icons.Default.MusicNote,
                    isUploaded = localAudioPath != null,
                    onClick = { filePickerLauncher.launch("audio/*") },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("Title", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            TextField(
                value = title,
                onValueChange = { title = sanitizeInput(it) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFF1DB954),
                    focusedContainerColor = Color(0xFF2A2A2A),
                    unfocusedContainerColor = Color(0xFF2A2A2A),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Artist", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            TextField(
                value = artist,
                onValueChange = { artist = sanitizeInput(it) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFF1DB954),
                    focusedContainerColor = Color(0xFF2A2A2A),
                    unfocusedContainerColor = Color(0xFF2A2A2A),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            if (errorMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorMessage, color = Color.Red, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF535353)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", color = Color.White)
                }

                Button(
                    onClick = {
                        localAudioPath?.let { audio ->
                            localPhotoPath?.let { photo ->
                                val finalDuration = durationMs ?: songToEdit?.durationMs
                                if (finalDuration != null) {
                                    onSave(title.trim(), artist.trim(), audio, photo, finalDuration)
                                    onDismiss()
                                } else {
                                    errorMessage = "Missing audio duration."
                                    Log.e("UploadSheet", "durationMs is null even after fallback")
                                }
                            } ?: run {
                                errorMessage = "Please upload a valid photo."
                            }
                        } ?: run {
                            errorMessage = "Please upload a valid audio file."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f),
                    enabled = title.isNotBlank() && artist.isNotBlank()
                            && localPhotoPath != null && localAudioPath != null
                ) {
                    Text("Save", color = Color.Black)
                }
            }
        }
    }
}

