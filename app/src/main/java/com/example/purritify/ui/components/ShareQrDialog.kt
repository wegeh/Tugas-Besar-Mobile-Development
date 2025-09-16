package com.example.purritify.ui.components

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.purritify.R
import com.example.purritify.util.generateQrCodeBitmap
import com.example.purritify.util.saveQrToCacheAndGetUri
import com.example.purritify.util.shareImage
import com.example.purritify.ui.models.SongData
import androidx.compose.ui.window.Dialog
@OptIn(ExperimentalMaterial3Api::class)


@Composable
fun ShareQrDialog(
    song: SongData,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1E1E1E), // dark background for the modal
            tonalElevation = 8.dp
        ) {
            ShareQrDialogContent(song = song, onDismiss = onDismiss)
        }
    }
}
@Composable
fun ShareQrDialogContent(
    song: SongData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val showCopiedToast = rememberSuccessToast("Link copied to clipboard")

    // Generate a deep link for the song
    val deepLink = "purrytify://song/${song.id}"

    // Generate QR code for the deep link
    val qrBitmap = remember(deepLink) {
        generateQrCodeBitmap(deepLink)
    }
    val errorToast = rememberErrorToast(message = "Whatsapp not installed")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
    ) {
        // Draggable handle and close button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Draggable handle
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .background(Color.Gray, RoundedCornerShape(2.dp))
                    .align(Alignment.Center)
            )

            // Close button
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White
                )
            }
        }

        // Song card with QR code
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // QR code background
            qrBitmap?.let { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "QR Code",
                    modifier = Modifier
                        .size(280.dp)
                        .padding(16.dp)
                )
            }

            // Song card
//            Card(
//                modifier = Modifier
//                    .width(240.dp)
//                    .padding(top = 200.dp),
//                shape = RoundedCornerShape(8.dp),
//                colors = CardDefaults.cardColors(
//                    containerColor = Color(0xFF121212)
//                )
//            ) {
//                Column(
//                    modifier = Modifier.padding(16.dp)
//                ) {
//                    // Album art
//                    Image(
//                        painter = rememberAsyncImagePainter(
//                            model = song.imageUrl,
//                            error = rememberAsyncImagePainter(model = "https://via.placeholder.com/200")
//                        ),
//                        contentDescription = "${song.title} cover",
//                        modifier = Modifier
//                            .fillMaxWidth()
//                            .aspectRatio(1f)
//                            .clip(RoundedCornerShape(4.dp)),
//                        contentScale = ContentScale.Crop
//                    )
//
//                    Spacer(modifier = Modifier.height(16.dp))
//
//                    // Song title
//                    Text(
//                        text = song.title,
//                        color = Color.White,
//                        fontSize = 18.sp,
//                        fontWeight = FontWeight.Bold
//                    )
//
//                    // Artist name
//                    Text(
//                        text = song.artist,
//                        color = Color.Gray,
//                        fontSize = 14.sp
//                    )
//
//                    Spacer(modifier = Modifier.height(8.dp))
//
//                    // Purritify logo/text
//                    Row(
//                        verticalAlignment = Alignment.CenterVertically
//                    ) {
//                        Text(
//                            text = "Purritify",
//                            color = Color(0xFF1DB954),
//                            fontWeight = FontWeight.Bold,
//                            fontSize = 16.sp
//                        )
//                    }
//                }
//            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Share options
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Copy link
            ShareOption(
                icon = Icons.Outlined.Link,
                label = "Copy link",
                onClick = {
                    clipboardManager.setText(AnnotatedString(deepLink))
                    showCopiedToast()
                }
            )

            // Share QR
            ShareOption(
                iconResId = R.drawable.ic_qr_code,
                label = "Share QR",
                onClick = {
                    qrBitmap?.let { bitmap ->
                        val uri = saveQrToCacheAndGetUri(context, bitmap, song.id.toIntOrNull() ?: 0)
                        shareImage(context, uri)
                    }
                }
            )

            // WhatsApp
            ShareOption(
                iconResId = R.drawable.ic_whatsapp,
                label = "WhatsApp",
                onClick = {
                    qrBitmap?.let { bitmap ->
                        val uri = saveQrToCacheAndGetUri(context, bitmap, song.id.toIntOrNull() ?: 0)
                        if (isAppInstalled(context, "com.whatsapp")) {
                            shareImage(context, uri, "com.whatsapp")
                        } else {
                            // fallback or show toast
                            errorToast()
                        }
                    }
                }
            )

            // Instagram
            ShareOption(
                iconResId = R.drawable.ic_instagram,
                label = "Instagram",
                onClick = {
                    qrBitmap?.let { bitmap ->
                        val uri = saveQrToCacheAndGetUri(context, bitmap, song.id.toIntOrNull() ?: 0)
                        if (isAppInstalled(context, "com.instagram.android")) {
                            shareImage(context, uri, "com.instagram.android")
                        } else {
                            errorToast()
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun ShareOption(
    icon: ImageVector? = null,
    iconResId: Int? = null,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            } else if (iconResId != null) {
                Icon(
                    painter = painterResource(id = iconResId),
                    contentDescription = label,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp
        )
    }
}

fun isAppInstalled(context: Context, packageName: String): Boolean {
    return try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: Exception) {
        false
    }
}