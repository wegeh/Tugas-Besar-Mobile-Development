
package com.example.purritify.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LikedSongDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(song: LikedSongEntity)

    @Query("DELETE FROM liked_songs WHERE songId = :songId AND userId = :userId AND isGlobal = :isGlobal")
    suspend fun delete(songId: Int, userId: String, isGlobal: Boolean)

    @Query("SELECT * FROM liked_songs WHERE userId = :userId ORDER BY likedAt DESC")
    suspend fun getAllLikedSongs(userId: String): List<LikedSongEntity>

    @Query("SELECT * FROM liked_songs WHERE userId = :userId")
    fun getAllLikedSongsFlow(userId: String): Flow<List<LikedSongEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM liked_songs WHERE songId = :songId AND userId = :userId AND isGlobal = :isGlobal)")
    suspend fun isSongLiked(songId: Int, userId: String, isGlobal: Boolean): Boolean
}