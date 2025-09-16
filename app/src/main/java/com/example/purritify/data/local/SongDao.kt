package com.example.purritify.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: SongEntity): Long

    @Update
    suspend fun updateSong(song: SongEntity)

    @Delete
    suspend fun deleteSong(song: SongEntity)

    @Query("""
        SELECT * FROM songs 
        WHERE userId = :userId 
          AND createdAt > :cutoffTimestamp 
        ORDER BY createdAt DESC
    """)
    fun getRecentNewSongs(userId: String, cutoffTimestamp: Long): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE userId = :userId AND createdAt IS NOT NULL ORDER BY createdAt DESC")
    fun getAllSongsLib(userId: String): Flow<List<SongEntity>>


    @Query("SELECT * FROM songs WHERE userId = :userId")
    fun getAllSongs(userId: String): Flow<List<SongEntity>>


    @Query("SELECT * FROM songs WHERE listened = 1 AND userId = :userId")
    fun getListenedSongs(userId: String): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id = :songId LIMIT 1")
    suspend fun getSongById(songId: String): SongEntity?

    @Query("SELECT title, artist FROM songs WHERE userId = :userId AND downloaded = 1")
    suspend fun getDownloadedTitlesArtists(userId: String): List<DownloadedSongKey>

    @Query("SELECT * FROM songs WHERE userId = :userId AND downloaded = 1 ORDER BY createdAt DESC")
    fun getDownloadedSongs(userId: String): Flow<List<SongEntity>>

}

data class DownloadedSongKey(
    val title: String,
    val artist: String
)
