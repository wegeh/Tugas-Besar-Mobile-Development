package com.example.purritify.data.repository

import com.example.purritify.data.local.LikedSongDao
import com.example.purritify.data.local.RecentPlayDao
import com.example.purritify.data.local.ServerSongDao
import com.example.purritify.data.local.SongDao
import com.example.purritify.data.local.SongEntity
import com.example.purritify.data.models.ProfileResponse
import com.example.purritify.data.remote.SongGlobal
import com.example.purritify.data.remote.SongService
import com.example.purritify.ui.models.SongData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.combine

@Singleton
class SongRepository @Inject constructor(
    private val songDao: SongDao,
    private val songService: SongService,
    private val likedSongDao : LikedSongDao,
    private val recentPlayDao: RecentPlayDao
) {
    suspend fun insertSong(song: SongEntity): Long = songDao.insertSong(song)
    suspend fun updateSong(song: SongEntity) = songDao.updateSong(song)
    suspend fun deleteSong(song: SongEntity){
        val userId = song.userId
        val songId = song.id

        // 1. Hapus dari liked_songs jika ada
        likedSongDao.delete(songId, userId, isGlobal = false)

        // 2. Hapus dari recent_songs jika ada
        recentPlayDao.deleteRecentEntry(songId, userId, isGlobal = false)

        // 3. Hapus dari table songs
        songDao.deleteSong(song)
    }

    suspend fun getSongFromServer(id: Int): SongGlobal {
        return songService.getSongById(id)
    }
    suspend fun getSongById(songId: String): SongEntity? = songDao.getSongById(songId)


    fun getNewSongs(userId: String): Flow<List<SongData>> {
        val oneDayMillis = 24 * 60 * 60 * 1000L
        val cutoffTimestamp = System.currentTimeMillis() - oneDayMillis

        return combine(
            songDao.getRecentNewSongs(userId, cutoffTimestamp),
            likedSongDao.getAllLikedSongsFlow(userId)
        ) { recentSongs, likedEntries ->
            val likedIds = likedEntries.filter { !it.isGlobal }.map { it.songId }.toSet()
            recentSongs.map { entity ->
                SongData(
                    id = entity.id.toString(),
                    title = entity.title,
                    artist = entity.artist,
                    imageUrl = entity.artworkPath,
                    audioUrl = entity.filePath,
                    isLiked = entity.id in likedIds,
                    userId = entity.userId,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt,
                    lastPlayed = null,
                    downloaded = entity.downloaded,
                    isGlobal = false,
                    durationMs = entity.durationMs
                )
            }
        }
    }
    fun getAllSongsLib(userId: String): Flow<List<SongData>> =
        songDao.getAllSongsLib(userId).flatMapLatest { allSongs ->
            flow {
                val likedSongIds = likedSongDao.getAllLikedSongs(userId)
                    .filter { !it.isGlobal }
                    .map { it.songId }
                    .toSet()

                val result = allSongs.map { entity ->
                    SongData(
                        id = entity.id.toString(),
                        title = entity.title,
                        artist = entity.artist,
                        imageUrl = entity.artworkPath,
                        audioUrl = entity.filePath,
                        isLiked = entity.id in likedSongIds,
                        userId = entity.userId,
                        createdAt = entity.createdAt,
                        updatedAt = entity.updatedAt,
                        lastPlayed = null,
                        downloaded = entity.downloaded,
                        isGlobal = false,
                        durationMs = entity.durationMs
                    )
                }

                emit(result)
            }
        }

    fun getAllSongs(userId: String): Flow<List<SongEntity>> = songDao.getAllSongs(userId)

    fun getListenedSongs(userId: String): Flow<List<SongEntity>> = songDao.getListenedSongs(userId)
    fun getDownloadedSongs(userId: String): Flow<List<SongData>> = flow {
        val downloadedSongs = songDao.getDownloadedSongs(userId).first()
        val likedSongIds = likedSongDao.getAllLikedSongs(userId)
            .filter { !it.isGlobal } // hanya lagu lokal
            .map { it.songId }
            .toSet()

        val result = downloadedSongs.map { entity ->
            SongData(
                id = entity.id.toString(),
                title = entity.title,
                artist = entity.artist,
                imageUrl = entity.artworkPath,
                audioUrl = entity.filePath,
                isLiked = entity.id in likedSongIds,
                userId = entity.userId,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                lastPlayed = null,
                downloaded = true,
                isGlobal = false,
                durationMs = entity.durationMs
            )
        }

        emit(result)
    }

    suspend fun getSongByIdAsSongData(songId: String, userId: String): SongData? {

        val entity = songDao.getSongById(songId) ?: return null
        val isLiked = likedSongDao.isSongLiked(entity.id, userId, isGlobal = false)

        return SongData(
            id = entity.id.toString(),
            title = entity.title,
            artist = entity.artist,
            audioUrl = entity.filePath,
            imageUrl = entity.artworkPath,
            isLiked = isLiked,
            isGlobal = false,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            lastPlayed = null, // fetch dari recentPlayRepo jika perlu
            userId = entity.userId,
            downloaded = entity.downloaded,
            durationMs = entity.durationMs
        )
    }


}


