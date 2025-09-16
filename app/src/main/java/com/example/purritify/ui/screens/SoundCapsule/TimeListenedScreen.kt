package com.example.purritify.ui.screens.soundcapsule

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlin.math.max
import kotlin.math.roundToInt

data class TimeListenedUiModel(
    val month: String,
    val year: String,
    val totalMinutes: Int,
    val dailyAverage: Int,
    val dailyData: List<DailyListeningUiData>
)

data class DailyListeningUiData(
    val day: Int,
    val minutes: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeListenedScreen(
    data: TimeListenedUiModel,
    onBackClick: () -> Unit,
    viewModel: TimeListenedViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Updated Material3 TopAppBar
        CenterAlignedTopAppBar(
            title = {
                Text(
                    "Time listened",
                    color = Color.White
                )
            },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = Color.Black,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White
            )
        )

        when {
            uiState.loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF1DB954))
                }
            }
            uiState.error != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Error: ${uiState.error}",
                        color = Color.Red,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            uiState.data != null -> {
                TimeListenedContent(
                    data = TimeListenedUiModel(
                        month = data.month,
                        year = data.year,
                        totalMinutes = uiState.data!!.totalMinutes,
                        dailyAverage = uiState.data!!.dailyAverage,
                        dailyData = uiState.data!!.dailyData.map {
                            DailyListeningUiData(
                                day = it.day,
                                minutes = it.minutes
                            )
                        }
                    )
                )
            }
        }
    }
}

@Composable
fun TimeListenedContent(data: TimeListenedUiModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Month and year
        Text(
            text = "${data.month} ${data.year}",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        val annotatedString = buildAnnotatedString {
            append("You listened to music for ")
            withStyle(style = SpanStyle(color = Color(0xFF1DB954))) {
                append("${data.totalMinutes} minutes")
            }
            append(" this month.")
        }

        Text(
            text = annotatedString,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 28.sp,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily average:",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "${data.dailyAverage} min",
                color = Color(0xFF1DB954),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF282828)
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Daily listening",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (data.dailyData.isNotEmpty()) {
                        ListeningChart(dailyData = data.dailyData)
                    } else {
                        Text(
                            text = "No listening data available for this month",
                            color = Color.White.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.Center)
                        )
                    }
                }
            }
        }

        // Peak listening day
        val peakDay = data.dailyData.maxByOrNull { it.minutes }
        if (peakDay != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF282828)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Peak listening day",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Day ${peakDay.day}",
                            color = Color.White,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = "${peakDay.minutes} minutes",
                            color = Color(0xFF1DB954),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ListeningChart(dailyData: List<DailyListeningUiData>) {
    val sortedData = dailyData.sortedBy { it.day }

    val maxMinutes = sortedData.maxOfOrNull { it.minutes }?.toFloat() ?: 1f
    val roundedMaxMinutes = (((maxMinutes * 1.2f).roundToInt() + 9) / 10) * 10

    val daysInMonth = sortedData.maxOfOrNull { it.day } ?: 30

    val yLabels = listOf(
        0,
        (roundedMaxMinutes / 2.0).roundToInt(),
        roundedMaxMinutes
    )

    val xLabels = listOf(
        1,
        (daysInMonth   / 2.0).roundToInt(),
        daysInMonth
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 40.dp, end = 8.dp, top = 8.dp, bottom = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(40.dp)
                .align(Alignment.CenterStart)
                .offset(x = (-40).dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            yLabels.reversed().forEach { value ->
                Text(
                    text = "$value",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .align(Alignment.BottomCenter)
                .offset(y = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            xLabels.forEach { value ->
                Text(
                    text = "$value",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(24.dp)
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            val strokeWidth = 1f
            val gridColor = Color.White.copy(alpha = 0.1f)

            yLabels.forEach { value ->
                val y = height - (height * value / roundedMaxMinutes)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = strokeWidth
                )
            }

            xLabels.forEach { value ->
                val x = width * (value - 1) / (daysInMonth - 1)
                drawLine(
                    color = gridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, height),
                    strokeWidth = strokeWidth
                )
            }

            val barWidth = (width / daysInMonth) * 0.6f
            val spotifyGreen = Color(0xFF1DB954)

            sortedData.forEach { dayData ->
                val x = width * (dayData.day - 1) / max(daysInMonth - 1, 1)
                val barHeight = height * dayData.minutes / roundedMaxMinutes

                drawRect(
                    color = spotifyGreen,
                    topLeft = Offset(x - barWidth / 2, height - barHeight),
                    size = Size(barWidth, barHeight)
                )
            }

            if (sortedData.size > 1) {
                val path = Path()
                var isFirst = true

                sortedData.forEach { dayData ->
                    val x = width * (dayData.day - 1) / max(daysInMonth - 1, 1)
                    val y = height - (height * dayData.minutes / roundedMaxMinutes)

                    if (isFirst) {
                        path.moveTo(x, y)
                        isFirst = false
                    } else {
                        path.lineTo(x, y)
                    }
                }

                drawPath(
                    path = path,
                    color = spotifyGreen.copy(alpha = 0.5f),
                    style = Stroke(width = 2f)
                )
            }
        }
    }
}
