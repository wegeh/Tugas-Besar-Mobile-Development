package com.example.purritify.ui.screens.profile

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.local.SongEntity
import com.example.purritify.data.models.ProfileResponse
import com.example.purritify.data.repository.AnalyticsRepository
import com.example.purritify.data.repository.ProfileRepository
import com.example.purritify.data.repository.SongRepository
import com.example.purritify.data.repository.AnalyticsCapsuleData as RepoCapsuleData
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.local.ServerSongEntity
import com.example.purritify.data.local.parseDurationToMillis
import com.example.purritify.data.repository.LikedSongRepository
import com.example.purritify.ui.components.ArtistData
import com.example.purritify.ui.models.SongData
import com.example.purritify.util.JwtUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import com.example.purritify.ui.components.StreakData
import com.example.purritify.data.repository.TopArtistDetail
import com.example.purritify.data.repository.TopSongDetail
import com.example.purritify.data.repository.TopSongsRepository
import com.example.purritify.util.SongEventBus
import java.io.File

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val songRepository: SongRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val likedSongRepository: LikedSongRepository,
    private val topSongsRepository: TopSongsRepository,
    @ApplicationContext context: Context
) : ViewModel() {

    private val secureStorage = SecureStorage(context)

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _stats = MutableStateFlow(ProfileStats(0,0,0))
    val stats: StateFlow<ProfileStats> = _stats.asStateFlow()

    private val _capsule = MutableStateFlow<SoundCapsuleUiData?>(null)
    val capsule: StateFlow<SoundCapsuleUiData?> = _capsule.asStateFlow()

    init {
        fetchProfile()
        updateSongStats()
        fetchCapsuleData()

        viewModelScope.launch {
            SongEventBus.songChangedEvent.collect {
                updateSongStats()
            }
        }

        viewModelScope.launch {
            SongEventBus.analyticsChanged.collect {
                updateSongStats()
            }
        }
    }

    fun fetchProfile() {
        viewModelScope.launch {
            _uiState.value = ProfileUiState.Loading
            try {
                val p = profileRepository.getProfile()
                _uiState.value = ProfileUiState.Success(p)
            } catch(e: Exception) {
                _uiState.value = ProfileUiState.Error(e.message ?: "Unknown")
            }
        }
    }

    private fun updateSongStats() {
        viewModelScope.launch {
            val userId = getCurrentUserId()
            val allSongs = songRepository.getAllSongs(userId).first()
            val liked = likedSongRepository.getLikedSongs(userId).first()
            val listenedCount = analyticsRepository.getUniqueListenedSongCount(userId)

            _stats.value = ProfileStats(
                songs = allSongs.size,
                liked = liked.size,
                listened = listenedCount
            )
        }
    }
    fun updateProfile(location: String?, photoFile: File?) {
        viewModelScope.launch {
            _uiState.value = ProfileUiState.Loading 
            try {
                profileRepository.updateProfile(location, photoFile)
                val profile = profileRepository.getProfile()
                _uiState.value = ProfileUiState.Success(profile)
            } catch (e: Exception) {
                _uiState.value = ProfileUiState.Error(e.message ?: "Unknown error")
            }
        }
    }


    fun fetchCapsuleData() {
        viewModelScope.launch {
            val ym = YearMonth.now()
            val monthKey = ym.toString()
            val userId = getCurrentUserId()
            try {
                val repo: RepoCapsuleData = analyticsRepository.getMonthlyAnalytics(monthKey)
                Log.d("ProfileVM", "AnalyticsCapsuleData from repo = $repo")

                // just before you do your if/else lookup:
                Log.d("ProfileVM", "→ isServerSongTop=${repo.isServerSongTop}, topSongId='${repo.topSongId}'")
                val timeDetail       = analyticsRepository.getTimeListenedDetail(monthKey)
                val topArtistsDetail = analyticsRepository.getTopArtistsDetail(monthKey)
                val topSongsDetail   = analyticsRepository.getTopSongsDetail(monthKey)
                val monthName        = ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault())

                // === Get topSong ===
                val topSong: SongData? = if (repo.isServerSongTop) {
                    try {
                        val resp = songRepository.getSongFromServer(repo.topSongId.toInt())
                        SongData(
                            id = resp.id.toString(),
                            title = resp.title,
                            artist = resp.artist,
                            imageUrl = resp.artwork,
                            audioUrl = resp.url,
                            isLiked = false,
                            isGlobal = true,
                            userId = userId,
                            createdAt = null,
                            updatedAt = null,
                            lastPlayed = null,
                            durationMs = parseDurationToMillis(resp.duration)
                        )
                    } catch (e: Exception) {
                        null
                    }
                } else {
                    songRepository.getSongById(repo.topSongId.toString())?.let {
                        SongData(
                            id = it.id.toString(),
                            title = it.title,
                            artist = it.artist,
                            imageUrl = it.artworkPath,
                            audioUrl = it.filePath,
                            isLiked = false, // you can check via LikedRepo if needed
                            isGlobal = false,
                            userId = it.userId,
                            createdAt = it.createdAt,
                            updatedAt = it.updatedAt,
                            lastPlayed = null,
                            durationMs = it.durationMs
                        )
                    }
                }
                Log.d("ProfileVM", "Resolved topSong = $topSong")
                val localSongs = songRepository.getAllSongs(userId).first()
                val serverSongs = topSongsRepository.getAllServerSongs().first()

                val artistSong = localSongs.find { it.artist == repo.topArtist }
                    ?: serverSongs.find { it.artist == repo.topArtist }

                val topArtist = when (artistSong) {
                    is SongEntity -> ArtistData(
                        name = artistSong.artist,
                        imageUrl = artistSong.artworkPath
                    )
                    is ServerSongEntity -> ArtistData(
                        name = artistSong.artist,
                        imageUrl = artistSong.artworkUrl
                    )
                    else -> null
                }

                _capsule.value = SoundCapsuleUiData(
                    month = monthName,
                    year = ym.year.toString(),
                    timeListened = repo.timeListenedMs.toInt(),
                    topArtist = topArtist,
                    topSong   = topSong,
                    dailyAverage = timeDetail.dailyAverage,
                    dailyData = timeDetail.dailyData.map { it.day to it.minutes },
                    topArtists = topArtistsDetail.artists,
                    topSongs = topSongsDetail.songs,
                    streakData   = if (repo.dayStreak > 0 && topSong != null) {
                     StreakData(
                             days           = repo.dayStreak,
                              songTitle      = topSong.title,
                              artistName     = topSong.artist,
                              albumImageUrl  = topSong.imageUrl,
                              dateRange      = "${repo.streakStartDate} – ${repo.streakEndDate}"
                                   )
                    } else null
                )
            } catch(_: Exception) {
                _capsule.value = null
            }
        }
    }

    private fun getCurrentUserId(): String {
        val token = secureStorage.getAccessToken()
        val userId = token?.let { JwtUtils.getUserIdFromJwt(it) } ?: "unknown"
        return userId
    }

}

data class SoundCapsuleUiData(
    val month: String,
    val year: String,
    val timeListened: Int,
    val topArtist: ArtistData?,
    val topSong: SongData?,
    val streakData: StreakData?,
    val dailyAverage: Int,
    val dailyData: List<Pair<Int, Int>>,
    val topArtists: List<TopArtistDetail>,
    val topSongs: List<TopSongDetail>,
)

sealed class ProfileUiState {
    object Loading : ProfileUiState()
    data class Success(val profile: ProfileResponse) : ProfileUiState()
    data class Error(val message: String) : ProfileUiState()
}

data class ProfileStats(val songs: Int, val liked: Int, val listened: Int)
