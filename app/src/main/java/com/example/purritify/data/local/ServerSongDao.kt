package com.example.purritify.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerSongDao {
    @Query("SELECT * FROM server_songs WHERE country = :country ORDER BY rank ASC")
    fun getSongsByCountry(country: String): Flow<List<ServerSongEntity>>

    @Query("DELETE FROM server_songs WHERE country = :country")
    suspend fun deleteSongsByCountry(country: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(songs: List<ServerSongEntity>)

    @Query("SELECT * FROM server_songs")
    fun getAllCachedSongs(): Flow<List<ServerSongEntity>>

    @Query("SELECT * FROM server_songs WHERE id = :id LIMIT 1")
    suspend fun getSongById(id: Int): ServerSongEntity?
}
