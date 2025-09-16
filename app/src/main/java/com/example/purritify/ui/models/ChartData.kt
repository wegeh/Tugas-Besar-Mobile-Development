package com.example.purritify.ui.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ChartData(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val description: String,
    val country: String,
    val songs: List<SongData> = emptyList()
) : Parcelable