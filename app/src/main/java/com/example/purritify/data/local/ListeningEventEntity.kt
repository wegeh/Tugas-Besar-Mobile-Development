package com.example.purritify.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "listening_events")
data class ListeningEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String,
    val songId: Int,
    val artist: String,
    val startTimestamp: Long,
    val isServerSong: Boolean,
    val endTimestamp: Long
)
