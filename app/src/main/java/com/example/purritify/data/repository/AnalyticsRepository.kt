package com.example.purritify.data.repository

import android.util.Log
import com.example.purritify.data.local.AnalyticsDao
import com.example.purritify.data.local.ListeningEventEntity
import com.example.purritify.data.repository.SongRepository
import com.example.purritify.util.JwtUtils
import com.example.purritify.data.local.SecureStorage
import kotlinx.coroutines.flow.first
import com.example.purritify.data.local.DailyListeningData as LocalDailyListeningData
import javax.inject.Inject
import javax.inject.Singleton
import java.time.YearMonth
import java.time.LocalDate

data class AnalyticsCapsuleData(
    val timeListenedMs: Long,
    val topArtist: String,
    val topSongId: String,
    val isServerSongTop: Boolean,
    val dayStreak: Int,
    val streakSongId: String,
    val streakStartDate: LocalDate,
    val streakEndDate: LocalDate
)

data class DailyListeningData(
    val day: Int,
    val minutes: Int
)

data class TimeListenedData(
    val totalMinutes: Int,
    val dailyAverage: Int,
    val dailyData: List<DailyListeningData>
)

data class TopArtistsData(
    val totalArtists: Int,
    val artists: List<TopArtistDetail>
)

data class TopArtistDetail(
    val position: Int,
    val name: String,
    val imageUrl: String,
    val plays: Int
)

data class TopSongsData(
    val totalSongs: Int,
    val songs: List<TopSongDetail>
)

data class TopSongDetail(
    val position: Int,
    val title: String,
    val artist: String,
    val imageUrl: String,
    val plays: Int
)


@Singleton
class AnalyticsRepository @Inject constructor(
    private val analyticsDao: AnalyticsDao,
    private val secureStorage: SecureStorage,
    val songRepository: SongRepository,
    val topSongRepository : TopSongsRepository
) {
    fun currentUserId(): String {
        val token = secureStorage.getAccessToken()
        val userId = token?.let { JwtUtils.getUserIdFromJwt(it) } ?: "unknown"
        return userId
    }

    suspend fun startListeningSession(
        songId: Int,
        artist: String,
        isServerSong: Boolean,
        start: Long
    ): Long {
        return analyticsDao.insertEvent(
            ListeningEventEntity(
                userId         = currentUserId(),
                songId         = songId,
                artist         = artist,
                isServerSong   = isServerSong,
                startTimestamp = start,
                endTimestamp   = start    // initialize end == start
            )
        )
    }

    suspend fun updateListeningSessionEnd(sessionId: Long, newEnd: Long) {
        analyticsDao.updateEventEnd(sessionId, newEnd)
    }

    suspend fun recordListeningEvent(
        songId: Int,
        artist: String,
        isServerSong: Boolean,
        start: Long,
        end: Long
    ) {
        analyticsDao.insertEvent(
            ListeningEventEntity(
                userId = currentUserId(),
                songId = songId,
                artist = artist,
                isServerSong = isServerSong,
                startTimestamp = start,
                endTimestamp = end
            )
        )
        Log.d("AnalyticsRepo", "← insertEvent: OK")
    }

    suspend fun getUniqueListenedSongCount(userId: String): Int {
        return analyticsDao.getUniqueListenedSongKeys(userId).size
    }

    suspend fun getMonthlyAnalytics(monthKey: String): AnalyticsCapsuleData {
        val userId = currentUserId()

        val timeListenedMs = getTimeListenedDetail(monthKey).totalMinutes.toLong()

        val topArtist = analyticsDao.getTopArtist(userId, monthKey) ?: ""

        val topSongEntry = analyticsDao.getTopSong(userId, monthKey)
        val topSongIdStr = topSongEntry?.songId?.toString() ?: ""

        Log.d("AnalyticsRepo", "DB.getTopSong(user=$userId, month=$monthKey) → $topSongEntry")
        val topSongId = topSongEntry?.let { "${'$'}{it.songId}:${'$'}{it.isServerSong}" } ?: ""

        val ym = YearMonth.parse(monthKey)
        val startOfMonth = ym.atDay(1).toString()
        val endOfMonth = ym.atEndOfMonth().toString()

        val daysList = analyticsDao.getListeningDaysInMonth(userId, startOfMonth, endOfMonth)

        val dayStreak = calculateMaxStreak(daysList)

        val streakStartDate = daysList.firstOrNull()?.let { LocalDate.parse(it) } ?: LocalDate.parse(startOfMonth)
        val streakEndDate = daysList.lastOrNull()?.let { LocalDate.parse(it) } ?: LocalDate.parse(startOfMonth)

        val isValidStreak = dayStreak >= 2
        val isServerTop = topSongEntry?.isServerSong ?: false

        return AnalyticsCapsuleData(
            timeListenedMs = timeListenedMs,
            topArtist = topArtist,
            topSongId = topSongIdStr,
            dayStreak = dayStreak,
            isServerSongTop = isServerTop,
            streakSongId = if (isValidStreak) topSongIdStr else "",
            streakStartDate = if (isValidStreak) streakStartDate else LocalDate.MIN,
            streakEndDate = if (isValidStreak) streakEndDate else LocalDate.MIN
        )
    }

    private fun calculateMaxStreak(dates: List<String>): Int {
        if (dates.isEmpty()) return 0
        var maxStreak = 1
        var currentStreak = 1

        for (i in 1 until dates.size) {
            val prev = LocalDate.parse(dates[i - 1])
            val curr = LocalDate.parse(dates[i])
            if (prev.plusDays(1) == curr) {
                currentStreak++
                if (currentStreak > maxStreak) {
                    maxStreak = currentStreak
                }
            } else {
                currentStreak = 1
            }
        }
        return maxStreak
    }

    suspend fun getTimeListenedDetail(monthKey: String): TimeListenedData {
        val userId = currentUserId()
        val localDaily: List<LocalDailyListeningData> = analyticsDao.getDailyListeningMinutes(userId, monthKey)

        val daily = localDaily.map {
            DailyListeningData(
                day = it.day,
                minutes = it.minutes
            )
        }

        val total = daily.sumOf { it.minutes }
        val avg = if (daily.isEmpty()) 0 else total / daily.size

        return TimeListenedData(
            totalMinutes = total,
            dailyAverage = avg,
            dailyData = daily
        )
    }

    suspend fun getTopArtistsDetail(monthKey: String): TopArtistsData {
        val userId = currentUserId()
        val stats = analyticsDao.getArtistPlayCounts(userId, monthKey)
        val allSongs = songRepository.getAllSongs(userId).first()
        val localSongs  = songRepository.getAllSongs(userId).first()
        val serverSongs = topSongRepository.getAllServerSongs().first()

        val detail = stats.mapIndexed { idx, st ->
            val artworkUrl = localSongs.firstOrNull  { it.artist == st.artist }?.artworkPath
                ?: serverSongs.firstOrNull { it.artist == st.artist }?.artworkUrl
                ?: ""
            TopArtistDetail(
                position = idx + 1,
                name = st.artist,
                imageUrl = artworkUrl,
                plays = st.plays
            )
        }

        return TopArtistsData(
            totalArtists = detail.size,
            artists = detail
        )
    }

    suspend fun getTopSongsDetail(monthKey: String): TopSongsData {
        val userId = currentUserId()
        val stats = analyticsDao.getSongPlayCounts(userId, monthKey)
        val localSongs = songRepository.getAllSongs(userId).first()
        val serverSongs = topSongRepository.getAllServerSongs().first()

        val detail = stats.mapIndexedNotNull { idx, stat ->
            if (!stat.isServerSong) {
                val local = localSongs.firstOrNull { it.id == stat.songId }
                if (local != null) {
                    TopSongDetail(
                        position = idx + 1,
                        title = local.title,
                        artist = local.artist,
                        imageUrl = local.artworkPath,
                        plays = stat.plays
                    )
                } else null
            } else {
                val server = serverSongs.firstOrNull { it.id == stat.songId }
                    ?: topSongRepository.getSongById(stat.songId)

                if (server != null) {
                    TopSongDetail(
                        position = idx + 1,
                        title = server.title,
                        artist = server.artist,
                        imageUrl = server.artworkUrl,
                        plays = stat.plays
                    )
                } else null
            }
        }

        return TopSongsData(
            totalSongs = detail.size,
            songs = detail
        )
    }
}

