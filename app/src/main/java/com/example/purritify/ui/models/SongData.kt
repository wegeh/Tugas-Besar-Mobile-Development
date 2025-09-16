package com.example.purritify.ui.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class SongData(
    val id: String,
    val title: String,
    val artist: String,
    val imageUrl: String,
    val audioUrl: String,
    val isLiked: Boolean = false,
    val userId: String,
    val createdAt: Long?,
    val updatedAt: Long?,
    val lastPlayed: Long?,
    val downloaded: Boolean? = false,
    val isGlobal : Boolean = false,
    val durationMs: Long
) : Parcelable
