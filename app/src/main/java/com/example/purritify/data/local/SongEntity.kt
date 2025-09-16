package com.example.purritify.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.purritify.ui.models.SongData

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val artist: String,
    val filePath: String,
    val artworkPath: String,
//    val liked: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
//    val lastPlayed: Long? = null,
    val userId: String,
    val listened: Boolean = false,
    val downloaded: Boolean? = false,
    val durationMs: Long
)

fun SongEntity.toSongData(): SongData {
    return SongData(
        id = this.id.toString(),
        title = this.title,
        artist = this.artist,
        audioUrl = this.filePath,
        imageUrl = this.artworkPath,
        isLiked = false,             // default
        isGlobal = false,            // local song
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        lastPlayed = null,           // not tracked directly
        userId = this.userId,
        downloaded = this.downloaded,
        durationMs = this.durationMs
    )
}

