package com.example.purritify.ui.screens.playlist

import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.models.TopSongResponse
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.repository.TopSongsRepository
import com.example.purritify.ui.models.ChartData
import com.example.purritify.ui.models.SongData
import com.example.purritify.data.local.SongDao
import com.example.purritify.data.local.toSongData
import com.example.purritify.util.JwtUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val topSongsRepository: TopSongsRepository,
    private val secureStorage: SecureStorage,
    val songDao: SongDao
) : ViewModel() {

    fun getCurrentUserId(): String {
        val token = secureStorage.getAccessToken()
        val userId = token?.let { JwtUtils.getUserIdFromJwt(it) } ?: "unknown"
        Log.d("HomeViewModel", "Current user id retrieved from token: $userId")
        return userId
    }

    private val _chartData = MutableStateFlow<ChartData?>(null)
    val chartData: StateFlow<ChartData?> = _chartData

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    fun loadChartData(chart: ChartData) {
        viewModelScope.launch {
            _isLoading.value = true
            val userId = getCurrentUserId()

            val cachedList = topSongsRepository.getCachedTopSongs(chart.country).first()
            val songDataList = cachedList.map { it.toSongData(userId) }
            _chartData.value = chart.copy(songs = songDataList)

            val isStale = topSongsRepository.shouldRefreshCache(chart.country)
            if (isStale) {
                try {
                    topSongsRepository.cacheTopSongs(chart.country)

                    val updatedList = topSongsRepository.getCachedTopSongs(chart.country).first()
                    val updatedSongDataList = updatedList.map { it.toSongData(userId) }
                    _chartData.value = chart.copy(songs = updatedSongDataList)

                } catch (e: Exception) {
                    Log.e("PlaylistViewModel", "Failed to refresh top songs: ${e.message}")
                }
            }

            _isLoading.value = false
        }
    }


    fun onRefresh(country: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                topSongsRepository.cacheTopSongs(country)
            } catch (e: Exception) {
                Log.e("PlaylistViewModel", "Failed to refresh top songs: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun parseIsoDateToLong(isoDate: String): Long? {
        return try {
            java.time.Instant.parse(isoDate).toEpochMilli()
        } catch (e: Exception) {
            Log.e("PlaylistViewModel", "Error parsing date: $isoDate", e)
            null
        }
    }

    private val _downloadedMap = mutableStateOf<Map<Pair<String, String>, Boolean>>(emptyMap())
    val downloadedMap: Map<Pair<String, String>, Boolean> get() = _downloadedMap.value

    fun loadDownloadedSongs(userId: String) {
        viewModelScope.launch {
            val downloadedList = songDao.getDownloadedTitlesArtists(userId)
            _downloadedMap.value = downloadedList.associate { (it.title to it.artist) to true }
        }
    }
}