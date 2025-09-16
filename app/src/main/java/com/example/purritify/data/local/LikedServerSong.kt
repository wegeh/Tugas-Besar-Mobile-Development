package com.example.purritify.data.local

import androidx.room.Entity

@Entity(tableName = "liked_songs", primaryKeys = ["songId", "userId", "isGlobal"])
data class LikedSongEntity(
    val songId: Int,
    val userId: String,
    val isGlobal: Boolean,
    val likedAt: Long = System.currentTimeMillis()
)
