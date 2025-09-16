package com.example.purritify.data.remote

import com.example.purritify.data.local.parseDurationToMillis
import com.example.purritify.ui.models.SongData

data class SongGlobal(
    val id: Int,
    val title: String,
    val artist: String,
    val artwork: String,
    val url: String,
    val duration: String,
    val country: String,
    val rank: Int,
    val createdAt: String,
    val updatedAt: String
)

fun SongGlobal.toSongData(): SongData {
    return SongData(
        id = id.toString(),
        title = title,
        artist = artist,
        imageUrl = artwork,
        audioUrl = url,
        isLiked = false,
        createdAt = null,
        updatedAt = null,
        lastPlayed = null,
        userId = "",
        durationMs = parseDurationToMillis(duration)
    )
}