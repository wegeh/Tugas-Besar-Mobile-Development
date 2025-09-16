
package com.example.purritify.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentPlayDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentPlay(song: RecentSongEntity)

    @Query("SELECT * FROM recent_songs WHERE userId = :userId ORDER BY lastPlayed DESC")
    suspend fun getRecentPlayedSongs(userId: String): List<RecentSongEntity>

    @Query("DELETE FROM recent_songs WHERE songId = :songId AND userId = :userId AND isGlobal = :isGlobal")
    suspend fun deleteRecentEntry(songId: Int, userId: String, isGlobal: Boolean)

    @Query("SELECT * FROM recent_songs WHERE userId = :userId ORDER BY lastPlayed DESC")
    fun observeRecentPlayedSongs(userId: String): Flow<List<RecentSongEntity>>
}
