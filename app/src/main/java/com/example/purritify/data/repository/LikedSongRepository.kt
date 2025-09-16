package com.example.purritify.data.repository

import com.example.purritify.data.local.LikedSongDao
import com.example.purritify.data.local.ServerSongDao
import com.example.purritify.data.local.SongDao
import com.example.purritify.data.local.LikedSongEntity
import com.example.purritify.data.local.parseDurationToMillis
import com.example.purritify.data.local.toInstantOrNull
import com.example.purritify.data.local.toSongData
import com.example.purritify.ui.models.SongData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LikedSongRepository @Inject constructor(
    private val likedSongDao: LikedSongDao,
    private val songDao: SongDao,
    private val serverDao: ServerSongDao
) {
    fun getLikedSongs(userId: String): Flow<List<SongData>> = flow {
        val likedEntries = likedSongDao.getAllLikedSongs(userId)

        val localSongs = likedEntries.filter { !it.isGlobal }.mapNotNull { entry ->
            songDao.getSongById(entry.songId.toString())?.let { song ->
                SongData(
                    id         = song.id.toString(),
                    title      = song.title,
                    artist     = song.artist,
                    imageUrl   = song.artworkPath,
                    audioUrl   = song.filePath,
                    isLiked    = true,
                    userId     = song.userId,
                    createdAt  = song.createdAt,
                    updatedAt  = song.updatedAt,
                    lastPlayed = null,
                    downloaded = song.downloaded,
                    isGlobal   = false,
                    durationMs = song.durationMs
                )
            }
        }

        val serverSongs = likedEntries.filter { it.isGlobal }.mapNotNull { entry ->
            serverDao.getSongById(entry.songId)?.let { song ->
                SongData(
                    id         = song.id.toString(),
                    title      = song.title,
                    artist     = song.artist,
                    imageUrl   = song.artworkUrl,
                    audioUrl   = song.audioUrl,
                    isLiked    = true,
                    userId     = userId,
                    createdAt  = song.createdAt.toInstantOrNull()?.toEpochMilli(),
                    updatedAt  = song.updatedAt.toInstantOrNull()?.toEpochMilli(),
                    lastPlayed = null,
                    downloaded = false,
                    isGlobal   = true,
                    durationMs = parseDurationToMillis(song.duration)
                )
            }
        }

        emit(localSongs + serverSongs)
    }

    suspend fun updateLikedState(songId: Int, userId: String, isGlobal: Boolean, isLiked: Boolean) {
        if (isLiked) {
            likedSongDao.insert(LikedSongEntity(songId, userId, isGlobal))
        } else {
            likedSongDao.delete(songId, userId, isGlobal)
        }
    }

    suspend fun isSongLiked(songId: Int, userId: String, isGlobal: Boolean): Boolean {
        return likedSongDao.isSongLiked(songId, userId, isGlobal)
    }


}
