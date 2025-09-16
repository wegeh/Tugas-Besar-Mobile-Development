package com.example.purritify.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.purritify.ui.models.ChartData
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import com.example.purritify.R
import com.example.purritify.util.getCountryName

@Composable
fun ChartCard(
    chart: ChartData,
    onClick: () -> Unit
) {
    val gradientColors = if (chart.country == "GLOBAL") {
        listOf(Color(0xFF2A9D8F), Color(0xFF264653)) 
    } else {
        listOf(Color(0xFFF15B67), Color(0xFFD6242D)) 
    }

    Card(
        modifier = Modifier
            .width(180.dp)
            .aspectRatio(1f)
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = gradientColors
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .padding(12.dp)
                    .align(Alignment.TopStart)
                    .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.main_logo),
                    contentDescription = "Spotify Logo",
                    modifier = Modifier.size(30.dp) 
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp)
            ) {
                Text(
                    text = chart.title,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(80.dp)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.4f))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (chart.country == "GLOBAL") "GLOBAL" else getCountryName(chart.country),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}