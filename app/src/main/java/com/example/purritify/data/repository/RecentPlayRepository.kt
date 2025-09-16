package com.example.purritify.data.repository

import android.util.Log
import com.example.purritify.data.local.RecentPlayDao
import com.example.purritify.data.local.ServerSongDao
import com.example.purritify.data.local.SongDao
import com.example.purritify.data.local.RecentSongEntity
import com.example.purritify.data.local.toSongData
import com.example.purritify.ui.models.SongData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecentPlayRepository @Inject constructor(
    private val recentPlayDao: RecentPlayDao,
    private val songDao: SongDao,
    private val serverDao: ServerSongDao
) {
    fun getRecentlyPlayed(userId: String): Flow<List<SongData>> =

        recentPlayDao.observeRecentPlayedSongs(userId)  // <- pakai observe (Flow)
            .map { entries ->
                val localSongs = entries.filter { !it.isGlobal }.mapNotNull { entry ->
                    val entity = songDao.getSongById(entry.songId.toString())
                    entity?.toSongData()?.copy(
                        lastPlayed = entry.lastPlayed,
                        isGlobal = false
                    )
                }

                val serverSongs = entries.filter { it.isGlobal }.mapNotNull { entry ->
                    Log.d("RecentPlayRepository", "Recent entries = ${entry}")
                    val server = serverDao.getSongById(entry.songId)
                    Log.d("RecentPlayRepository", "Recent entries = ${server}")
                    server?.toSongData(userId)?.copy(
                        lastPlayed = entry.lastPlayed,
                        isGlobal = true
                    )
                }
                Log.d("RecentPlayRepository", "Recent entries = ${serverSongs}")

                Log.d("RecentPlayRepository", "Recent entries = ${localSongs}")
                // Sort by lastPlayed descending
                (localSongs + serverSongs).sortedByDescending { it.lastPlayed }
            }

    suspend fun updateLastPlayed(songId: Int, userId: String, isGlobal: Boolean) {
        val entity = RecentSongEntity(songId, userId, isGlobal, System.currentTimeMillis())
        recentPlayDao.upsertRecentPlay(entity)
    }
}
