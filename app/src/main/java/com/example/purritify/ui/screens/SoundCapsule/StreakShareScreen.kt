package com.example.purritify.ui.screens.soundcapsule

import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.purritify.R
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.hilt.navigation.compose.hiltViewModel

data class StreakShareData(
    val days: Int,
    val songTitle: String,
    val artistName: String,
    val albumImageUrl: String,
    val dateRange: String
)

@Composable
fun StreakShareScreen(
    viewModel: StreakShareViewModel = hiltViewModel(),
    data: StreakShareData,
    onCloseClick: () -> Unit,
    onCopyLinkClick: () -> Unit,
) {
    val activity = LocalContext.current as ComponentActivity
    val hostView = activity.findViewById<View>(android.R.id.content)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212)) // Dark background color
    ) {
        // Top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF121212))
                .padding(16.dp)
        ) {
            Text(
                text = "Share",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )

            IconButton(
                onClick = onCloseClick,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White
                )
            }
        }

        // Share card preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .wrapContentHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF7BAFD4)) // Light blue background
                .padding(16.dp)
        ) {
            // Card content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF333333))
            ) {
                // Streak header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF444444)) // Darker header background
                        .padding(16.dp)
                ) {
                    Text(
                        text = "My ${data.days}-day streak",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Album image
                AsyncImage(
                    model = data.albumImageUrl,
                    contentDescription = "Album cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .aspectRatio(1f)
                )

                // Artist and song info - left aligned
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF444444)) // Darker background for info
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = data.artistName,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Text(
                        text = data.songTitle,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Start)
                    )
                }

                // App logo and date - different background
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF222222)) // Darker background for footer
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Use actual app logo from resources
                        Image(
                            painter = painterResource(id = R.drawable.main_logo),
                            contentDescription = "Purritify Logo",
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "Purritify",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = data.dateRange,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Bottom indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.Gray.copy(alpha = 0.5f))
            )
        }

        // Share options
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Copy link
            ShareOption(
                icon = Icons.Default.Link,
                label = "Copy link",
                onClick = onCopyLinkClick
            )

            // Line - using a green circle background
            ShareOptionWithResource(
                iconResId = R.drawable.line,
                label = "Line",
                onClick = { viewModel.shareStreakAsImage(hostView, "jp.naver.line.android") }
            )

            // X/Twitter
            ShareOptionWithResource(
                iconResId = R.drawable.ic_twitter,
                label = "X",
                onClick = { viewModel.shareStreakAsImage(hostView, "com.twitter.android") }
            )

            // Instagram Stories
            ShareOptionWithResource(
                iconResId = R.drawable.ic_instagram,
                label = "Stories",
                onClick = { viewModel.shareStreakAsImage(hostView, "com.instagram.android") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ShareOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.Black,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp
        )
    }
}

@Composable
fun ShareOptionWithResource(
    iconResId: Int,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconResId),
                contentDescription = label,
                tint = Color.Unspecified, // Use the icon's original colors
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp
        )
    }
}
