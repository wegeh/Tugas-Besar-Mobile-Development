package com.example.purritify.ui.screens.library

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.local.SongEntity
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.local.parseDurationToMillis
import com.example.purritify.data.local.toSongData
import com.example.purritify.data.models.TopSongResponse
import com.example.purritify.data.repository.LikedSongRepository
import com.example.purritify.data.repository.SongRepository
import com.example.purritify.data.repository.TopSongsRepository
import com.example.purritify.ui.models.SongData
import com.example.purritify.util.JwtUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.purritify.util.SongEventBus
import kotlinx.coroutines.flow.first

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val songRepository: SongRepository,
    private val secureStorage: SecureStorage,
    private val topSongsRepository: TopSongsRepository,
    private val likedSongRepository: LikedSongRepository

) : ViewModel() {

    private val _selectedTab = MutableStateFlow(0) // 0 for all songs, 1 for liked songs, 2 for downloaded songs
    val selectedTab: StateFlow<Int> = _selectedTab
    private val _likedSongs = MutableStateFlow<List<SongData>>(emptyList())
    val likedSongsUi: StateFlow<List<SongData>> = _likedSongs

    fun refreshLikedSongs() {
        viewModelScope.launch {
            val userId = getCurrentUserId()
            val liked = likedSongRepository.getLikedSongs(userId).first()
            _likedSongs.value = liked
        }
    }

    fun addSong(song: SongEntity) {
        viewModelScope.launch {
            songRepository.insertSong(song)
            SongEventBus.notifyChange(song.toSongData())
        }
    }

    fun updateSong(song: SongEntity) {
        viewModelScope.launch {
            songRepository.updateSong(song)
            val userid = getCurrentUserId()
            val updated = songRepository.getSongByIdAsSongData(song.id.toString(), userid)
            if (updated != null) {
                SongEventBus.notifyChange(updated)
            } else {
                Log.w("LibraryViewModel", "Failed to fetch updated SongData after update: ${song.id}")
            }
        }
    }

    fun deleteSong(song: SongEntity) {
        viewModelScope.launch {
            songRepository.deleteSong(song)
            SongEventBus.notifyDelete(song.id.toString(), isGlobal = false)
        }
    }

    fun getCurrentUserId(): String {
        val token = secureStorage.getAccessToken()
        val userId = token?.let { JwtUtils.getUserIdFromJwt(it) } ?: "unknown"
        // Log the decoded user id for debugging.
        android.util.Log.d("LibraryViewModel", "Current user id: $userId")
        return userId
    }

    val allSongs: StateFlow<List<SongData>> = songRepository.getAllSongsLib(userId = getCurrentUserId())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedSongs: StateFlow<List<SongData>> = likedSongRepository.getLikedSongs(userId = getCurrentUserId())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadSongs: StateFlow<List<SongData>> = songRepository.getDownloadedSongs(userId = getCurrentUserId())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

//    fun refreshAllSongs() {
//        viewModelScope.launch {
//            val userId = getCurrentUserId()
//            val entities = songRepository.getAllSongsLib(userId).first()
//            _allSongs.value = entities
//        }
//    }
    fun setSelectedTab(tab: Int) {
        _selectedTab.value = tab
    }

    fun getSongById(songId: String, onResult: (SongData?) -> Unit) {
        viewModelScope.launch {
            try {
                val topSong = topSongsRepository.getSongDataById(songId, getCurrentUserId())

                onResult(topSong)
            } catch (e: Exception) {
                Log.e("LibraryViewModel", "Failed to fetch song by ID: $songId", e)
                onResult(null)
            }
        }
    }

    suspend fun getSongByIdSuspend(songId: String): SongData? {
        return try {
            val topSong = topSongsRepository.getSongDataById(songId,getCurrentUserId())
            topSong
        } catch (e: Exception) {
            Log.e("LibraryViewModel", "Error fetchSongById: ${e.message}")
            null
        }
    }

    fun convertTopSongToSongData(topSong: TopSongResponse): SongData {
        return SongData(
            id = topSong.id.toString(),
            title = topSong.title,
            artist = topSong.artist,
            imageUrl = topSong.artwork,
            audioUrl = topSong.url,
            isLiked = false,
            userId = "",
            createdAt = parseIsoDateToLong(topSong.createdAt),
            updatedAt = parseIsoDateToLong(topSong.updatedAt),
            lastPlayed = null,
            durationMs = parseDurationToMillis(topSong.duration),
            isGlobal = true,
        )
    }

    private fun parseIsoDateToLong(isoDate: String): Long? {
        return try {
            java.time.Instant.parse(isoDate).toEpochMilli()
        } catch (e: Exception) {
            Log.e("PlaylistViewModel", "Error parsing date: $isoDate", e)
            null
        }
    }
}
