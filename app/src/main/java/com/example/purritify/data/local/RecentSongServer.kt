package com.example.purritify.data.local

import androidx.room.Entity

@Entity(tableName = "recent_songs", primaryKeys = ["songId", "userId", "isGlobal"])
data class RecentSongEntity(
    val songId: Int,
    val userId: String,
    val isGlobal: Boolean,
    val lastPlayed: Long = System.currentTimeMillis()
)