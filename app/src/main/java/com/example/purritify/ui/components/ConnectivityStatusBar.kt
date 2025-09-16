package com.example.purritify.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.purritify.network.ConnectionStatus

@Composable
fun ConnectivityStatusBar(connectionStatus: ConnectionStatus) {
    if (connectionStatus == ConnectionStatus.Lost ||
        connectionStatus == ConnectionStatus.Unavailable
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                contentAlignment = Alignment.Center // Agar konten berada di tengah
            ) {
                Text(
                    text = "You are offline",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Red, // Teks berwarna merah
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
