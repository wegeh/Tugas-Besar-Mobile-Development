package com.example.purritify.ui.components


import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.purritify.ui.models.SongData

@Composable
fun SongOptionsBottomSheet(
    song: SongData,
    isGlobal: Boolean,
    onAddToQueue: () -> Unit,
    onEditSong: () -> Unit,
    onDeleteSong: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.95f))
            .padding(bottom = 16.dp)
    ) {
        // Handle to indicate draggable sheet
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .background(Color.Gray, RoundedCornerShape(2.dp))
                .align(Alignment.CenterHorizontally)
                .padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Song info header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album art
            Image(
                painter = rememberAsyncImagePainter(
                    model = song.imageUrl,
                    error = rememberAsyncImagePainter(model = "https://via.placeholder.com/60")
                ),
                contentDescription = "${song.title} cover",
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(4.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(16.dp))

            // Song info
            Column {
                Text(
                    text = song.title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${song.artist}",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        }

        Divider(
            color = Color.DarkGray,
            thickness = 0.5.dp,
            modifier = Modifier.padding(vertical = 16.dp)
        )



        OptionItem(
            icon = Icons.Default.QueueMusic,
            text = "Add to Queue",
            onClick = onAddToQueue
        )

        if (!isGlobal) {
            OptionItem(
                icon = Icons.Default.Edit,
                text = "Edit Song",
                onClick = onEditSong
            )

            OptionItem(
                icon = Icons.Default.Delete,
                text = "Delete Song",
                onClick = onDeleteSong
            )
        }
    }
}

@Composable
private fun OptionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(24.dp))

        Text(
            text = text,
            color = Color.White,
            fontSize = 16.sp
        )
    }
}