package com.example.purritify.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.purritify.ui.models.SongData

import java.time.Instant
import java.time.format.DateTimeParseException

fun String.toInstantOrNull(): Instant? {
    return try {
        Instant.parse(this)
    } catch (e: DateTimeParseException) {
        null
    }
}

@Entity(tableName = "server_songs")
data class ServerSongEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val artist: String,
    val artworkUrl: String,
    val audioUrl: String,
    val duration: String,
    val country: String,
    val rank: Int,
    val createdAt: String,
    val updatedAt: String,
    val cachedAt: Long = System.currentTimeMillis()
)

fun parseDurationToMillis(duration: String): Long {
    val parts = duration.split(":")
    if (parts.size != 2) return 0L
    val minutes = parts[0].toLongOrNull() ?: 0L
    val seconds = parts[1].toLongOrNull() ?: 0L
    return (minutes * 60 + seconds) * 1000
}

fun ServerSongEntity.toSongData(userId: String): SongData {
    return SongData(
        id = id.toString(),
        title = title,
        artist = artist,
        imageUrl = artworkUrl,
        audioUrl = audioUrl,
        isLiked = false,
        userId = userId,
        createdAt = createdAt.toInstantOrNull()?.toEpochMilli(),
        updatedAt = updatedAt.toInstantOrNull()?.toEpochMilli(),
        lastPlayed = null,
        downloaded = false,
        isGlobal = true,
        durationMs = parseDurationToMillis(duration)
    )
}