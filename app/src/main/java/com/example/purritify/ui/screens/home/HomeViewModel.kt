package com.example.purritify.ui.screens.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.local.SongEntity
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.local.parseDurationToMillis
import com.example.purritify.data.repository.SongRepository
import com.example.purritify.data.repository.ProfileRepository
import com.example.purritify.data.repository.TopSongsRepository
import com.example.purritify.ui.models.ChartData
import com.example.purritify.ui.models.SongData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.purritify.util.JwtUtils
import kotlinx.coroutines.flow.first
import com.example.purritify.data.models.TopSongResponse
import com.example.purritify.util.getCountryName
import com.example.purritify.data.repository.LikedSongRepository
import com.example.purritify.data.repository.RecentPlayRepository

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val songRepository: SongRepository,
    private val topSongsRepository: TopSongsRepository,
    private val userRepository: ProfileRepository,
    private val secureStorage: SecureStorage,
    private val recentPlayedRepository: RecentPlayRepository,
    private val  likedSongRepository: LikedSongRepository
) : ViewModel() {
    private fun getCurrentUserId(): String {
        val token = secureStorage.getAccessToken()
        val userId = token?.let { JwtUtils.getUserIdFromJwt(it) } ?: "unknown"
        Log.d("HomeViewModel", "Current user id retrieved from token: $userId")
        return userId
    }

    val newSongs: StateFlow<List<SongData>> = songRepository.getNewSongs(userId = getCurrentUserId())
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val recentlyPlayed: StateFlow<List<SongData>> = recentPlayedRepository.getRecentlyPlayed(userId = getCurrentUserId())
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        
    private val _charts = MutableStateFlow<List<ChartData>>(emptyList())
    val charts: StateFlow<List<ChartData>> = _charts
    
    private val _userLocation = MutableStateFlow("ID") 
    val userLocation: StateFlow<String> = _userLocation
    
    private val _isLoadingCharts = MutableStateFlow(true)
    val isLoadingCharts: StateFlow<Boolean> = _isLoadingCharts

    private val _recommendations = MutableStateFlow<List<SongData>>(emptyList())
    val recommendations: StateFlow<List<SongData>> = _recommendations

    init {
        fetchUserLocation()
        fetchRecommendations()
    }
    
    private fun fetchUserLocation() {
        viewModelScope.launch {
            try {
                val userProfile = userRepository.getProfile()
                val countryCode = userProfile.location
                Log.d("HomeViewModel", "Fetched user location: $countryCode")
                if (countryCode.isNotEmpty()) {
                    _userLocation.value = countryCode
                }
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error fetching user profile: ${e.message}")
            
            } finally {

                loadCharts()
            }
        }
    }
    
    private fun loadCharts() {
        viewModelScope.launch {
            Log.d("HomeViewModel", "Loading charts...")
            _isLoadingCharts.value = true
            
            val globalChart = ChartData(
                id = "top50global",
                title = "Top 50",
                subtitle = "GLOBAL",
                coverUrl = "https://i.scdn.co/image/ab67706f000000026a875df4aba8ae66a8c3c5d1",
                description = "Your daily update of the most played tracks right now - Global.",
                country = "GLOBAL"
            )
            
            val localChart = ChartData(
                id = "top10${_userLocation.value.lowercase()}",
                title = "Top 10",
                subtitle = _userLocation.value.uppercase(),
                coverUrl = "https://i.scdn.co/image/ab67706f00000002b60db5d3aeaa1d5363e3e704",
                description = "The most played tracks in ${getCountryName(_userLocation.value)} right now.",
                country = _userLocation.value
            )
            
            _charts.value = listOf(globalChart, localChart)
            _isLoadingCharts.value = false
        }
    }

    private fun fetchRecommendations() = viewModelScope.launch {
        val userId = getCurrentUserId()

        val likedEntities: List<SongData> = likedSongRepository.getLikedSongs(userId).first()
        val likedArtists: Set<String> = likedEntities.map { it.artist }.toSet()

        val topGlobalResp: List<TopSongResponse> = try {
            topSongsRepository.fetchGlobalTopSongs()
        } catch (e: Exception) {
            emptyList()
        }

        val globalFiltered: List<TopSongResponse> = if (likedArtists.isNotEmpty()) {
            topGlobalResp.filter { resp ->
                resp.artist.split(",").map { it.trim() }.any { it in likedArtists }
            }.ifEmpty { topGlobalResp.take(10) }
        } else {
            topGlobalResp.take(10)
        }

        val globalRecommendations: List<SongData> = globalFiltered.map { resp ->
            SongData(
                id        = resp.id.toString(),
                title     = resp.title,
                artist    = resp.artist,
                imageUrl  = resp.artwork,
                audioUrl  = resp.url,
                isLiked   = false,
                createdAt = null,
                updatedAt = null,
                lastPlayed= null,
                isGlobal = true,
                userId    = userId,
                durationMs = parseDurationToMillis(resp.duration)
            )
        }

//        val localLiked: List<SongData> = likedEntities.map { entity ->
//            SongData(
//                id        = entity.id.toString(),
//                title     = entity.title,
//                artist    = entity.artist,
//                imageUrl  = entity.artworkPath,
//                audioUrl  = entity.filePath,
//                isLiked   = entity.liked,
//                createdAt = entity.createdAt,
//                updatedAt = entity.updatedAt,
//                lastPlayed= entity.lastPlayed,
//                userId    = entity.userId
//            )
//        }

        val downloadedEntities: List<SongData> = songRepository.getDownloadedSongs(userId).first()


        val combined = (globalRecommendations + likedEntities + downloadedEntities)
            .distinctBy { it.id }
            .take(20)

        _recommendations.value = combined
    }

    private fun getCountryName(countryCode: String): String {
        return when (countryCode) {
            "ID" -> "Indonesia"
            "MY" -> "Malaysia"
            "US" -> "USA"
            "GB" -> "UK"
            "CH" -> "Switzerland"
            "DE" -> "Germany"
            "BR" -> "Brazil"
            else -> countryCode
        }
    }
    
//    fun convertToSongData(entities: List<SongEntity>): List<SongData> {
//        return entities.map { entity ->
//            SongData(
//                id = entity.id.toString(),
//                title = entity.title,
//                artist = entity.artist,
//                imageUrl = entity.artworkPath,
//                audioUrl = entity.filePath,
//                isLiked = entity.liked,
//                userId = entity.userId,
//                createdAt = entity.createdAt,
//                updatedAt = entity.updatedAt,
//                lastPlayed = entity.lastPlayed
//            )
//        }
//    }
}