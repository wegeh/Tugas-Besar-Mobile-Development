package com.example.purritify.data.models

import com.example.purritify.ui.components.*

data class MonthlySoundCapsule(
    val month: String,
    val year: String,
    val timeListened: Int,
    val topArtist: ArtistData,
    val topSong: SongData,
    val streak: StreakData?
)

fun convertToSoundCapsuleData(monthlyCapsule: MonthlySoundCapsule): SoundCapsuleData {
    return SoundCapsuleData(
        month = monthlyCapsule.month,
        year = monthlyCapsule.year,
        timeListened = monthlyCapsule.timeListened,
        topArtist = monthlyCapsule.topArtist,
        topSong = monthlyCapsule.topSong,
        streak = monthlyCapsule.streak,
        dailyAverage = 0,
        dailyData = emptyList(),
        topArtists = emptyList(),
        topSongs = emptyList()
    )
}
