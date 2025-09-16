package com.example.purritify.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

data class DailyListeningData(
    val day: Int,
    val minutes: Int
)

data class ArtistPlayCount(
    val artist: String,
    val plays: Int
)

data class SongPlayCount(
    val songId: Int,
    val isServerSong: Boolean,
    val plays: Int
)

@Dao
interface AnalyticsDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvent(event: ListeningEventEntity): Long

    @Query("""
    UPDATE listening_events
      SET endTimestamp = :newEnd
    WHERE id = :rowId
  """)
    suspend fun updateEventEnd(rowId: Long, newEnd: Long)

    @Query("""
      SELECT SUM(endTimestamp - startTimestamp) 
      FROM listening_events 
      WHERE userId = :userId AND strftime('%Y-%m', datetime(startTimestamp/1000, 'unixepoch')) = :month
    """)
    suspend fun getTotalTimeListened(userId: String, month: String): Long

    @Query("""
      SELECT artist 
      FROM listening_events 
      WHERE userId = :userId AND strftime('%Y-%m', datetime(startTimestamp/1000, 'unixepoch')) = :month
      GROUP BY artist 
      ORDER BY COUNT(*) DESC 
      LIMIT 1
    """)
    suspend fun getTopArtist(userId: String, month: String): String?

    @Query("""
      SELECT songId 
      FROM listening_events 
      WHERE userId = :userId AND strftime('%Y-%m', datetime(startTimestamp/1000, 'unixepoch')) = :month
      GROUP BY songId 
      ORDER BY COUNT(*) DESC 
      LIMIT 1
    """)
    suspend fun getTopSongId(userId: String, month: String): Int?

    @Query("""
      SELECT DISTINCT date(datetime(startTimestamp/1000, 'unixepoch')) AS d 
      FROM listening_events 
      WHERE userId = :userId 
        AND date(datetime(startTimestamp/1000, 'unixepoch')) BETWEEN 
            :startOfMonth AND :endOfMonth
      ORDER BY d
    """)
    suspend fun getListeningDaysInMonth(userId: String, startOfMonth: String, endOfMonth: String): List<String>

    @Query("""
    SELECT 
      CAST(strftime('%d', datetime(startTimestamp/1000,'unixepoch')) AS INTEGER) AS day,
      SUM(endTimestamp - startTimestamp) / 1000 / 60           AS minutes
    FROM listening_events
    WHERE userId = :userId
      AND strftime('%Y-%m', datetime(startTimestamp/1000,'unixepoch')) = :month
    GROUP BY day
    ORDER BY day
  """)
    suspend fun getDailyListeningMinutes(
        userId: String,
        month: String
    ): List<DailyListeningData>

    @Query("""
    SELECT
      artist,
      COUNT(*) AS plays
    FROM listening_events
    WHERE userId = :userId
      AND strftime('%Y-%m', datetime(startTimestamp/1000,'unixepoch')) = :month
    GROUP BY artist
    ORDER BY plays DESC
  """)
    suspend fun getArtistPlayCounts(
        userId: String,
        month: String
    ): List<ArtistPlayCount>

    @Query("""
    SELECT
      songId,
      isServerSong,
      COUNT(*) AS plays
    FROM listening_events
    WHERE userId = :userId
      AND strftime('%Y-%m', datetime(startTimestamp/1000,'unixepoch')) = :month
    GROUP BY songId, isServerSong
    ORDER BY plays DESC
  """)
    suspend fun getSongPlayCounts(
        userId: String,
        month: String
    ): List<SongPlayCount>

    @Query("""
    SELECT 
      songId,
      isServerSong,
      COUNT(*) AS plays
    FROM listening_events
    WHERE userId = :userId
      AND strftime('%Y-%m', datetime(startTimestamp/1000,'unixepoch')) = :month
    GROUP BY songId, isServerSong
    ORDER BY plays DESC
    LIMIT 1
""")
    suspend fun getTopSong(userId: String, month: String): SongPlayCount?

    @Query("""
        SELECT DISTINCT songId, isServerSong 
        FROM listening_events 
        WHERE userId = :userId
    """)
    suspend fun getUniqueListenedSongKeys(userId: String): List<ListenedKey>

}

data class ListenedKey(
    val songId: Int,
    val isServerSong: Boolean
)