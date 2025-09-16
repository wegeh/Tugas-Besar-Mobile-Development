package com.example.purritify.data.repository

import com.example.purritify.data.local.LikedSongDao
import com.example.purritify.data.local.ServerSongDao
import com.example.purritify.data.local.ServerSongEntity
import com.example.purritify.data.local.parseDurationToMillis
import com.example.purritify.data.local.toInstantOrNull
import com.example.purritify.data.models.TopSongResponse
import com.example.purritify.data.remote.TopSongsService
import com.example.purritify.ui.models.SongData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TopSongsRepository @Inject constructor(
    private val service: TopSongsService,
    private val serverSongDao: ServerSongDao,
    private val likedSongDao: LikedSongDao
) {
    suspend fun fetchGlobalTopSongs(): List<TopSongResponse> =
        service.getGlobalTopSongs()

    suspend fun fetchCountryTopSongs(countryCode: String): List<TopSongResponse> {
        return try {
            service.getCountryTopSongs(countryCode)
        } catch (e: HttpException) {
            if (e.code() == 404) emptyList() else throw e
        }
    }

    suspend fun getSongDataById(songId: String, userId: String): SongData? {
        val cached = serverSongDao.getSongById(songId.toInt())

        val entity = cached ?: run {
            try {
                val apiSong = service.getSongById(songId)
                val newEntity = ServerSongEntity(
                    id = apiSong.id,
                    title = apiSong.title,
                    artist = apiSong.artist,
                    artworkUrl = apiSong.artwork,
                    audioUrl = apiSong.url,
                    duration = apiSong.duration,
                    country = apiSong.country,
                    rank = apiSong.rank,
                    createdAt = apiSong.createdAt,
                    updatedAt = apiSong.updatedAt,
                    cachedAt = System.currentTimeMillis()
                )
                serverSongDao.insertAll(listOf(newEntity)) // cache it
                newEntity
            } catch (e: Exception) {
                e.printStackTrace()
                return null
            }
        }

        val isLiked = likedSongDao.isSongLiked(
            songId = entity.id,
            userId = userId,
            isGlobal = true
        )

        return SongData(
            id = entity.id.toString(),
            title = entity.title,
            artist = entity.artist,
            imageUrl = entity.artworkUrl,
            audioUrl = entity.audioUrl,
            isLiked = isLiked,
            isGlobal = true,
            createdAt = entity.createdAt.toInstantOrNull()?.toEpochMilli(),
            updatedAt = entity.updatedAt.toInstantOrNull()?.toEpochMilli(),
            lastPlayed = null,
            userId = userId,
            durationMs = parseDurationToMillis(entity.duration)
        )
    }


    suspend fun cacheTopSongs(countryCode: String) {
        val songs = try {
            if (countryCode == "GLOBAL") service.getGlobalTopSongs()
            else service.getCountryTopSongs(countryCode)
        } catch (e: HttpException) {
            if (e.code() == 404) emptyList() else throw e
        }

        val entities = songs.map {
            ServerSongEntity(
                id = it.id,
                title = it.title,
                artist = it.artist,
                artworkUrl = it.artwork,
                audioUrl = it.url,
                duration = it.duration,
                country = it.country.uppercase(),
                rank = it.rank,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt,
                cachedAt = System.currentTimeMillis()
            )
        }

        serverSongDao.deleteSongsByCountry(countryCode)
        serverSongDao.insertAll(entities)
    }

    fun getCachedTopSongs(countryCode: String): Flow<List<ServerSongEntity>> {
        return serverSongDao.getSongsByCountry(countryCode)
    }

    suspend fun shouldRefreshCache(countryCode: String): Boolean {
        val latest = serverSongDao.getSongsByCountry(countryCode).firstOrNull()
        val now = System.currentTimeMillis()
        return latest.isNullOrEmpty() || latest.any {
            now - it.cachedAt > 86400000L // 1 hari
        }
    }

    suspend fun getAllServerSongs(): Flow<List<ServerSongEntity>> {
        return serverSongDao.getAllCachedSongs()
    }

    suspend fun getSongById(songId: Int): ServerSongEntity? {
        // 1. Cari dari cache terlebih dahulu
        val cached = serverSongDao.getSongById(songId)
        if (cached != null) return cached

        // 2. Kalau tidak ketemu di cache, fetch langsung dari API
        return try {
            val apiSong = service.getSongById(songId.toString())
            ServerSongEntity(
                id = apiSong.id,
                title = apiSong.title,
                artist = apiSong.artist,
                artworkUrl = apiSong.artwork,
                audioUrl = apiSong.url,
                duration = apiSong.duration,
                country = apiSong.country,
                rank = apiSong.rank,
                createdAt = apiSong.createdAt,
                updatedAt = apiSong.updatedAt,
                cachedAt = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            null
        }
    }



}
