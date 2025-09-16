package com.example.purritify.ui.screens.trackplayer

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.local.SongEntity
import com.example.purritify.data.repository.SongRepository
import com.example.purritify.data.repository.AnalyticsRepository
import com.example.purritify.ui.models.SongData
import com.example.purritify.util.JwtUtils
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.Player
import androidx.media3.common.MediaItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import com.example.purritify.util.SongEventBus
import kotlinx.coroutines.isActive
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.purritify.data.repository.LikedSongRepository
import com.example.purritify.data.repository.RecentPlayRepository
import com.example.purritify.services.PlaybackConstants
import com.example.purritify.services.PlayerBridge
import com.example.purritify.services.PurritifyPlayerService
import androidx.media3.session.MediaController

enum class RepeatMode { OFF, REPEAT_ALL, REPEAT_ONE }

@HiltViewModel
class PlayerViewModel @Inject constructor(
    app: Application,
    val exoPlayer: ExoPlayer,
    private val repository: SongRepository,
    private val likedSongRepository: LikedSongRepository,
    private val recentPlayRepository: RecentPlayRepository,
    private val analyticsRepo: AnalyticsRepository,
    private val secureStorage: SecureStorage
) : AndroidViewModel(app) {

    private val _currentSong = MutableStateFlow<SongData?>(null)
    val currentSong: StateFlow<SongData?> = _currentSong

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition

    private val _totalDuration = MutableStateFlow(1L)
    val totalDuration: StateFlow<Long> = _totalDuration

    /** The underlying ExoPlayer instance.  */
//    val exoPlayer: ExoPlayer = ExoPlayer.Builder(app).build()
    private var isServiceBound = false
    /** The main playlist (with potential shuffle).  */
    private var currentPlaylist: List<SongData> = emptyList()

    /** A copy of the original playlist (used to restore order when shuffle is toggled off).  */
    private var originalPlaylist: List<SongData> = emptyList()

    /** Current index in currentPlaylist.  */
    private var currentIndex: Int = -1

    private var lastPlayedJob: Job? = null

    /** The queue – when not empty, it takes priority over the main playlist.  */
    private val _queue = MutableStateFlow<List<SongData>>(emptyList())
    val queue: StateFlow<List<SongData>> = _queue.asStateFlow()

    /** Whether the system is in Shuffle mode.  */
    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    /** Repeat mode: OFF, REPEAT_ALL, or REPEAT_ONE.  */
    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()
    private var currentSessionId: Long? = null
    private var analyticsJob: Job? = null
    private var analyticsLastTimestamp: Long = 0L
    private var playbackStartTime: Long? = null
    private var mediaController: MediaController? = null
    val context = getApplication<Application>()

    init {
        // Load persisted queue at startup
        loadQueue()
//        startPositionUpdater()
        viewModelScope.launch {
            SongEventBus.songChangedEvent.collect { event ->
                when (event) {
                    is SongEventBus.SongEvent.Updated -> patchSongInPlaylist(event.song)
                    is SongEventBus.SongEvent.Deleted -> {
                        currentPlaylist = currentPlaylist.filterNot {
                            it.id == event.songId && it.isGlobal == event.isGlobal
                        }
                        originalPlaylist = originalPlaylist.filterNot {
                            it.id == event.songId && it.isGlobal == event.isGlobal
                        }
                        if (_currentSong.value?.id == event.songId && _currentSong.value?.isGlobal == event.isGlobal) {
                            _currentSong.value = null
                            pause()
                        }
                    }
                    else -> Unit
                }
            }
        }

        PlayerBridge.onNext = { playNext() }
        PlayerBridge.onPrev = { playPrevious() }
        // Listen for when a song ends
        exoPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    endAnalyticsSession()
                    viewModelScope.launch {
                        handleSongEnded()
                    }
                }
            }
        })

        exoPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY && exoPlayer.playWhenReady) {
                    Log.d("PlayerDebug", "Playback state = $state, playWhenReady = ${exoPlayer.playWhenReady}")
                    playbackStartTime = System.currentTimeMillis()
                }
                if ((state == Player.STATE_ENDED || !exoPlayer.playWhenReady)
                    && playbackStartTime != null
                ) {
                    endAnalyticsSession()
                }
            }
        })

        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying

                if (isPlaying) {
                    startOrResumeAnalyticsSession()
                }
            }
        })

        exoPlayer.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                super.onMediaItemTransition(mediaItem, reason)

                Log.d("PlayerViewModel", "Media item changed via notification or player event")
                updateCurrentSongFromExoPlayer()
            }
        })
        viewModelScope.launch {
            while (isActive) {
                val pos = mediaController?.currentPosition ?: exoPlayer.currentPosition
                val dur = mediaController?.duration ?: exoPlayer.duration
                _currentPosition.value = pos
                _totalDuration.value = if (dur > 0) dur else 1L
                delay(500)
            }
        }

    }

    private fun updateCurrentSongFromExoPlayer() {
        val index = exoPlayer.currentMediaItemIndex
        if (index in currentPlaylist.indices) {
            val song = currentPlaylist[index]
            _currentSong.value = song
            currentIndex = index
            Log.d("PlayerViewModel", "Synced current song: ${song.title}")
            trackLastPlayedDebounced(song)
        } else {
            Log.w("PlayerViewModel", "Invalid index $index for currentPlaylist size ${currentPlaylist.size}")
        }
    }

    private fun startOrResumeAnalyticsSession() {
        val song = _currentSong.value ?: return
        if (currentSessionId == null) {
            viewModelScope.launch {
                currentSessionId = analyticsRepo.startListeningSession(
                    songId      = song.id.toInt(),
                    artist      = song.artist,
                    isServerSong= song.isGlobal,
                    start       = System.currentTimeMillis()
                )
                // Kick off our periodic updater
                analyticsJob = launchAnalyticsTicker()
            }
        }
    }

    private fun launchAnalyticsTicker(): Job {
        return viewModelScope.launch {
            while (isActive && _isPlaying.value) {
                delay(10_000)
                currentSessionId?.let { sessionId ->
                    analyticsRepo.updateListeningSessionEnd(
                        sessionId = sessionId,
                        newEnd    = System.currentTimeMillis()
                    )
                    SongEventBus.notifyAnalyticsChanged()
                }
            }
        }
    }

    private fun endAnalyticsSession() {
        analyticsJob?.cancel()
        analyticsJob = null

        viewModelScope.launch {
            currentSessionId?.let { sessionId ->
                analyticsRepo.updateListeningSessionEnd(
                    sessionId = sessionId,
                    newEnd    = System.currentTimeMillis()
                )
            }
            currentSessionId = null
            SongEventBus.notifyAnalyticsChanged()
        }
    }

    fun setMediaController(controller: MediaController?) {
        mediaController = controller
        controller?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                Log.d("PlayerViewModel", "MediaController isPlayingChanged = $isPlaying")
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    playbackStartTime = System.currentTimeMillis()
                    startOrResumeAnalyticsSession()
                } else {
                    endAnalyticsSession()
                    analyticsJob?.cancel()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                Log.d("PlayerViewModel", "MediaController item changed")
                endAnalyticsSession()
                updateCurrentSongFromMediaItem(mediaItem)
                startOrResumeAnalyticsSession()
            }

            override fun onPlaybackStateChanged(state: Int) {
                Log.d("PlayerViewModel", "Playback state = $state")
            }
        })
    }

    private fun updateCurrentSongFromMediaItem(mediaItem: MediaItem?) {
        mediaItem?.mediaMetadata?.title?.let { title ->
            currentPlaylist.find { it.title == title }?.let {
                _currentSong.value = it
            }
        }
    }

    private fun recordAndReset() {
        val start = playbackStartTime ?: return
        val end = System.currentTimeMillis()
        val song = _currentSong.value ?: return

        viewModelScope.launch {
            Log.d("AnalyticsDebug", "→ recordAndReset: song=${song.id}, start=$start, end=$end")
            // 1. Track last played using RecentPlayRepository
            recentPlayRepository.updateLastPlayed(
                songId = song.id.toInt(),
                userId = getCurrentUserId(),
                isGlobal = song.isGlobal
            )

            // 2. Track listening analytics
            analyticsRepo.recordListeningEvent(
                songId = song.id.toInt(),
                artist = song.artist,
                isServerSong = song.isGlobal,
                start = start,
                end = end
            )

            // 3. Notify UI if needed
            SongEventBus.notifyAnalyticsChanged()
        }
        playbackStartTime = null
    }


    fun toggleLike(song: SongData, newLiked: Boolean) {
        viewModelScope.launch {
            val userId = getCurrentUserId()
            likedSongRepository.updateLikedState(
                songId = song.id.toInt(),
                userId = userId,
                isGlobal = song.isGlobal,
                isLiked = newLiked
            )

            // Optimistic update in currentPlaylist
            currentPlaylist = currentPlaylist.map {
                if (it.id == song.id && it.isGlobal == song.isGlobal) {
                    it.copy(isLiked = newLiked)
                } else it
            }

            // Also update originalPlaylist to avoid desync
            originalPlaylist = originalPlaylist.map {
                if (it.id == song.id && it.isGlobal == song.isGlobal) {
                    it.copy(isLiked = newLiked)
                } else it
            }
            _currentSong.value = _currentSong.value
                ?.takeIf { it.id == song.id }
                ?.copy(isLiked = newLiked)
        }
    }

    /**
     * Called each time the current song ends. Checks the queue first; if empty,
     * it respects the repeat logic for the main playlist. Ensures that the queue
     * always takes priority when it's not empty.
     */
    private suspend fun handleSongEnded() {

        if (_repeatMode.value == RepeatMode.REPEAT_ONE) {
            _currentSong.value?.let {
                Log.d("PlayerViewModel", "Repeat One active — restarting current song")
                setSong(it)
            }
            return
        }
        if (_queue.value.isNotEmpty()) {
            playNextFromQueue()
            return
        }

        Log.d("PlayerViewModel", "SOng End")

        // 2) If the queue is empty, handle the main playlist logic.
        when (_repeatMode.value) {
            RepeatMode.REPEAT_ONE -> {
                // Simply restart the current song
                _currentSong.value?.let { setSong(it) }
            }
            RepeatMode.REPEAT_ALL -> {
                // If at end of playlist, wrap around
                if (currentPlaylist.isNotEmpty()) {
                    // If we're at the very end, wrap around to beginning
                    if (currentIndex >= currentPlaylist.size - 1) {
                        currentIndex = -1
                    }
                    playNext()
                }
            }
            RepeatMode.OFF -> {
                // Only go next if there's another song in the main playlist
                if (currentIndex < currentPlaylist.size - 1) {
                    playNext()
                } else {
                    Log.d("PlayerViewModel", "Reached end of playlist with Repeat OFF")
                }
            }
        }
    }

    /** Plays the next item from the queue (random if shuffle is on) and removes it from the queue. */
    private fun playNextFromQueue() {
        // If shuffle is on and there's more than one item, pick randomly
        val nextSong = if (_shuffleEnabled.value && _queue.value.size > 1) {
            _queue.value.random()
        } else {
            _queue.value.first()
        }
        setSong(nextSong)
        removeFromQueue(nextSong)
        persistQueue()
    }

    fun getMediaController(): MediaController? = mediaController
    fun setIsPlaying(value: Boolean) {
        _isPlaying.value = value
    }
    /** Sets a new playlist in the main player. If shuffle is enabled, we shuffle it immediately. */
    fun setPlaylist(songs: List<SongData>, selected: SongData) {
        Log.d("PlayerViewModel", "Set Playlist")
        Log.d("PlayerViewModel", Gson().toJson(songs))
        originalPlaylist = songs
        currentPlaylist = if (_shuffleEnabled.value) songs.shuffled() else songs


        val mediaItems = currentPlaylist.map {
            val uri = if (it.audioUrl.startsWith("http")) Uri.parse(it.audioUrl)
            else Uri.fromFile(File(it.audioUrl))
            MediaItem.Builder()
                .setUri(uri)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(it.title)
                        .setArtist(it.artist)
                        .setArtworkUri(it.imageUrl?.let { Uri.parse(it) })
                        .build()
                )
                .build()
        }

        currentIndex = currentPlaylist.indexOfFirst { it.id == selected.id }
        if (currentIndex == -1) currentIndex = 0

//        exoPlayer.setMediaItems(mediaItems, currentIndex, 0L)
//        exoPlayer.prepare()
//        exoPlayer.playWhenReady = true

        mediaController?.apply {
            setMediaItems(mediaItems, currentIndex, 0)
            prepare()
            play()
        } ?: run {
            Log.e("PlayerViewModel", "mediaController is null, cannot start playback.")
        }

        _currentSong.value = currentPlaylist[currentIndex]
        _isPlaying.value = true

        startOrResumeAnalyticsSession()
        trackLastPlayedDebounced(currentPlaylist[currentIndex])

        // Find the selected song in the currentPlaylist
//        currentIndex = currentPlaylist.indexOfFirst { it.id == selected.id }
//
//        if (currentIndex == -1 && currentPlaylist.isNotEmpty()) {
//            // Fallback if the selected song is not found in the shuffled playlist
//            currentIndex = 0
//            setSong(currentPlaylist[0])
//        } else if (currentIndex != -1) {
//            setSong(selected)
//        }
    }

    fun seekTo(positionMs: Long) {
        // Just send the seek command to the service
        mediaController?.seekTo(positionMs)

        // Also update the local ExoPlayer to keep UI in sync
//        exoPlayer.seekTo(positionMs)
    }

    /** Immediately sets the provided SongData as the currently playing song.  */
    fun setSong(song: SongData, forceUpdate: Boolean = false) {
        val index = currentPlaylist.indexOfFirst { it.id == song.id }
        if (index == -1) {
            Log.w("PlayerViewModel", "Song not found in playlist: ${song.title}")
            return
        }

        currentIndex = index
        _currentSong.value = song

        val mediaItems = currentPlaylist.map {
            val uri = if (it.audioUrl.startsWith("http")) Uri.parse(it.audioUrl)
            else Uri.fromFile(File(it.audioUrl))
            MediaItem.Builder()
                .setUri(uri)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(it.title)
                        .setArtist(it.artist)
                        .setArtworkUri(it.imageUrl?.let { imgUrl ->
                            if (imgUrl.startsWith("http")) Uri.parse(imgUrl)
                            else Uri.fromFile(File(imgUrl))
                        })
                        .build()
                )
                .build()
        }

        // 2. Set playlist ke ExoPlayer/MediaController
        mediaController?.apply {
            setMediaItems(mediaItems, index, 0)
            prepare()
            play()
        } ?: run {
            exoPlayer.setMediaItems(mediaItems, index, 0)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }

        _isPlaying.value = true
        startOrResumeAnalyticsSession()
        trackLastPlayedDebounced(song)
    }

    fun play() {
        Log.d("PlayerViewModel", "play() called")
        mediaController?.play()
        startOrResumeAnalyticsSession()
    }

    fun pause() {
        mediaController?.pause()
        lastPlayedJob?.cancel()

        analyticsJob?.cancel()
        endAnalyticsSession()
        // flush any remaining time since last tick
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            sendAnalyticsChunk(analyticsLastTimestamp, now)
        }
    }

    private suspend fun sendAnalyticsChunk(start: Long, end: Long) {
        // only for local tracks
        val song = _currentSong.value ?: return

        analyticsRepo.recordListeningEvent(
            songId = song.id.toInt(),
            artist = song.artist,
            isServerSong = song.isGlobal == true,
            start  = start,
            end    = end
        )
        SongEventBus.notifyAnalyticsChanged()

    }

    /** Moves to the next track in currentPlaylist (wrapping if needed). */
    fun playNext() {
        // 1) Prioritize the queue
        Log.d("PlayerService", "Play next called")
        if (_repeatMode.value == RepeatMode.REPEAT_ONE) {
            _currentSong.value?.let {
                Log.d("PlayerViewModel", "Repeat One active — restarting current song")
                setSong(it)
            }
            return
        }
        if (_queue.value.isNotEmpty()) {
            playNextFromQueue()
            return
        }

        // 2) If repeat one is active, replay the current song
        if (_repeatMode.value == RepeatMode.REPEAT_ONE) {
            _currentSong.value?.let {
                Log.d("PlayerViewModel", "Repeat One active — restarting current song")
                setSong(it)
            }
            return
        }

        // 3) Handle normal playlist navigation or REPEAT_ALL
        if (currentPlaylist.isNotEmpty()) {
            if (currentIndex < currentPlaylist.size - 1) {
                currentIndex++
                setSong(currentPlaylist[currentIndex])
            } else {
                if (_repeatMode.value == RepeatMode.REPEAT_ALL) {
                    currentIndex = 0
                    setSong(currentPlaylist[currentIndex])
                    Log.d("PlayerViewModel", "Repeat All — restarting playlist from beginning")
                } else {
                    Log.d("PlayerViewModel", "Reached end of playlist — no repeat")
                }
            }
        } else {
            Log.d("PlayerViewModel", "No playlist set; can't playNext()")
        }
        mediaController?.seekToNextMediaItem()
    }


    /** If the current track has played < 3s, goes to previous track; otherwise, restarts current track. */
    fun playPrevious() {
        if (currentPlaylist.isEmpty()) return
        if (currentIndex == 0) {
            // Optionally, you can restart the current track:
            // exoPlayer.seekTo(0)
            return
        }


        currentIndex--
        setSong(currentPlaylist[currentIndex])
        mediaController?.seekToPreviousMediaItem()
    }

    private fun trackLastPlayedDebounced(song: SongData) {
        lastPlayedJob?.cancel()
        lastPlayedJob = viewModelScope.launch {
            delay(1_000)
            if (_currentSong.value?.audioUrl == song.audioUrl) {

                updateLastPlayed(song.id, song.isGlobal)

            } else {
                Log.d("PlayerViewModel", "Skipped updating lastPlayed — song changed or paused ${exoPlayer.isPlaying}")
            }
        }
    }

    private fun updateLastPlayed(songId: String, isGlobal: Boolean) {
        viewModelScope.launch {
            try {
                val userId = getCurrentUserId()
                recentPlayRepository.updateLastPlayed(
                    songId = songId.toInt(),
                    userId = getCurrentUserId(),
                    isGlobal = isGlobal
                )
            } catch (e: Exception) {
                Log.e("PlayerViewModel", "Error updating lastPlayed", e)
            }
        }
    }

    fun getCurrentUserId(): String {
        val token = secureStorage.getAccessToken()
        val userId = token?.let { JwtUtils.getUserIdFromJwt(it) } ?: "unknown"
        Log.d("PlayerViewModel", "Current user id: $userId")
        return userId
    }

    // Queue manipulation
    fun addToQueue(song: SongData) {
        _queue.value = _queue.value + song
        Log.d("PlayerViewModel", "Added song to queue: ${song.title}")
        persistQueue()
    }

    fun removeFromQueue(song: SongData) {
        val currentQueue = _queue.value.toMutableList()
        val index = currentQueue.indexOfFirst { it === song } // reference equality

        if (index != -1) {
            currentQueue.removeAt(index)
            _queue.value = currentQueue
            Log.d("PlayerViewModel", "Removed one instance from queue: ${song.title}")
            persistQueue()
        } else {
            Log.d("PlayerViewModel", "Song not found in queue: ${song.title}")
        }
    }

    fun removeFromQueueAt(index: Int) {
        val current = _queue.value.toMutableList()
        if (index in current.indices) {
            val removedSong = current.removeAt(index)
            _queue.value = current
            Log.d("PlayerViewModel", "Removed song at index $index: ${removedSong.title}")
            persistQueue()
        }
    }

    fun clearQueue() {
        val curr = _currentSong.value
        // If you want to keep the currently playing song in the queue, do so.
        _queue.value = emptyList()
        Log.d("PlayerViewModel", "Queue cleared")
        persistQueue()
    }

    fun updateQueueOrder(newQueue: List<SongData>) {
        _queue.value = newQueue
        Log.d("PlayerViewModel", "Queue reordered")
        persistQueue()
    }

    fun playSong(song: SongData) {
        setSong(song)
    }

    // Shuffle toggles both the main playlist and queue
    fun toggleShuffle() {
        _shuffleEnabled.value = !_shuffleEnabled.value
        Log.d("PlayerViewModel", "Shuffle turned ${_shuffleEnabled.value}")

        val currSong = _currentSong.value
        // Rebuild main playlist
        if (originalPlaylist.isNotEmpty()) {
            if (_shuffleEnabled.value) {
                // Shuffle but keep current song in place if possible
                val tempList = originalPlaylist.toMutableList()
                if (currSong != null) {
                    tempList.remove(currSong)
                    tempList.shuffle()
                    tempList.add(0, currSong)
                    currentPlaylist = tempList
                    currentIndex = 0
                } else {
                    currentPlaylist = originalPlaylist.shuffled()
                    currentIndex = 0
                }
            } else {
                // Restore original
                currentPlaylist = originalPlaylist
                currentIndex = if (currSong != null) {
                    originalPlaylist.indexOfFirst { it.id == currSong.id }
                        .takeIf { it >= 0 } ?: 0
                } else 0
            }
        }
        // Shuffle the queue
        if (_queue.value.size > 1) {
            _queue.value = if (_shuffleEnabled.value) {
                _queue.value.shuffled()
            } else {
                // There's no "original queue" to restore. If you want to preserve that,
                // you'd need a separate structure for the queue's original order too.
                _queue.value.sortedBy { it.title }
            }
            persistQueue()
        }
    }

    // Cycles through OFF -> REPEAT_ALL -> REPEAT_ONE -> OFF
    fun cycleRepeatMode() {
        _repeatMode.value = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.REPEAT_ALL
            RepeatMode.REPEAT_ALL -> RepeatMode.REPEAT_ONE
            RepeatMode.REPEAT_ONE -> RepeatMode.OFF
        }
        Log.d("PlayerViewModel", "Repeat mode changed to: ${_repeatMode.value}")
    }

    // Save the queue as JSON
    private fun persistQueue() {
        try {
            val json = Gson().toJson(_queue.value)
            val file = File(getApplication<Application>().filesDir, "queue.json")
            file.writeText(json)
            Log.d("PlayerViewModel", "Queue persisted: $json")
        } catch (e: Exception) {
            Log.e("PlayerViewModel", "Error persisting queue", e)
        }
    }

    // Load the queue from JSON
    private fun loadQueue() {
        try {
            val file = File(getApplication<Application>().filesDir, "queue.json")
            if (file.exists()) {
                val json = file.readText()
                val type = object : TypeToken<List<SongData>>() {}.type
                val loadedQueue: List<SongData> = Gson().fromJson(json, type)
                _queue.value = loadedQueue
                Log.d("PlayerViewModel", "Queue loaded: $json")
            }
        } catch (e: Exception) {
            Log.e("PlayerViewModel", "Error loading queue", e)
        }
    }

    fun updateSong(songEntity: SongEntity) {
        viewModelScope.launch {
            try {
                repository.updateSong(songEntity)
                Log.d("PlayerViewModel", "Song updated: ${songEntity.title}")

                val userId = getCurrentUserId()
                val isLiked = likedSongRepository.isSongLiked(
                    songId = songEntity.id,
                    userId = userId,
                    isGlobal = false
                )

                val updatedSong = SongData(
                    id = songEntity.id.toString(),
                    title = songEntity.title,
                    artist = songEntity.artist,
                    audioUrl = songEntity.filePath,
                    imageUrl = songEntity.artworkPath,
                    isLiked = isLiked,
                    isGlobal = false,
                    createdAt = songEntity.createdAt,
                    updatedAt = songEntity.updatedAt,
                    lastPlayed = null, // bisa diisi jika kamu fetch dari RecentPlayRepo
                    userId = songEntity.userId,
                    downloaded = songEntity.downloaded,
                    durationMs = songEntity.durationMs
                )

                _currentSong.value = updatedSong

                currentPlaylist = currentPlaylist.map {
                    if (it.id == updatedSong.id && !it.isGlobal) updatedSong else it
                }

                originalPlaylist = originalPlaylist.map {
                    if (it.id == updatedSong.id && !it.isGlobal) updatedSong else it
                }
            } catch (e: Exception) {
                Log.e("PlayerViewModel", "Error updating song", e)
            }
        }
    }

//    fun SongEntity.toSongData(): SongData {
//        return SongData(
//            id = id.toString(),
//            title = title,
//            artist = artist,
//            audioUrl = filePath,
//            imageUrl = artworkPath,
//            isLiked = liked,
//            createdAt = createdAt,
//            updatedAt = updatedAt,
//            lastPlayed = lastPlayed,
//            userId = getCurrentUserId()
//        )
//    }

    fun deleteSong(song: SongEntity) {
        viewModelScope.launch {
            try {
                repository.deleteSong(song)
                if (_currentSong.value?.id == song.id.toString()) {
                    _currentSong.value = null
                    pause()
                }
                // Optimistic update: hapus dari playlist
                currentPlaylist = currentPlaylist.filterNot {
                    !it.isGlobal && it.id == song.id.toString()
                }

                originalPlaylist = originalPlaylist.filterNot {
                    !it.isGlobal && it.id == song.id.toString()
                }
                Log.d("PlayerViewModel", "Song deleted: ${song.title}")
            } catch (e: Exception) {
                Log.e("PlayerViewModel", "Error deleting song", e)
            }
        }
    }

//    fun refreshPlaylist() {
//        viewModelScope.launch {
//            try {
//                val userId = getCurrentUserId()
//                val allSongs = repository.getAllSongs(userId).first() // Use flow first value
//                val updatedSongs = allSongs.map { it.toSongData() }
//
//                originalPlaylist = updatedSongs
//                currentPlaylist = if (_shuffleEnabled.value) updatedSongs.shuffled() else updatedSongs
//
//                // Recalculate currentIndex based on currentSong
//                val currentId = _currentSong.value?.id
//                currentIndex = currentPlaylist.indexOfFirst { it.id == currentId }
//
//                Log.d("PlayerViewModel", "Playlist refreshed. Songs count: ${currentPlaylist.size}")
//            } catch (e: Exception) {
//                Log.e("PlayerViewModel", "Error refreshing playlist", e)
//            }
//        }
//    }
//
//    fun refreshPlaylistIfNeeded() {
//        viewModelScope.launch {
//            try {
//                val userId = getCurrentUserId()
//                val allSongs = repository.getAllSongs(userId).first()
//                val updated = allSongs.map { it.toSongData() }
//
//                originalPlaylist = updated
//                currentPlaylist = if (shuffleEnabled.value) updated.shuffled() else updated
//
//                // Maintain current song position
//                val currentId = currentSong.value?.id
//                currentIndex = currentPlaylist.indexOfFirst { it.id == currentId }
//            } catch (e: Exception) {
//                Log.e("PlayerViewModel", "Error refreshing playlist", e)
//            }
//        }
//    }

    fun patchSongInPlaylist(updatedSong: SongData) {
        val existsInCurrent = currentPlaylist.any {
            it.id == updatedSong.id && it.isGlobal == updatedSong.isGlobal
        }

        // Jika lagu ada, cukup update biasa
        if (existsInCurrent) {
            currentPlaylist = currentPlaylist.map {
                if (it.id == updatedSong.id && it.isGlobal == updatedSong.isGlobal) updatedSong else it
            }
            originalPlaylist = originalPlaylist.map {
                if (it.id == updatedSong.id && it.isGlobal == updatedSong.isGlobal) updatedSong else it
            }
        } else {
            val allLocal = currentPlaylist.all { !it.isGlobal }

            if (allLocal && !updatedSong.isGlobal) {
                // Sisipkan ke akhir playlist jika semua lagu adalah lokal
                currentPlaylist = currentPlaylist + updatedSong
                originalPlaylist = originalPlaylist + updatedSong
            }
        }

        // Jika lagu yang diubah sedang diputar, update juga currentSong
        if (_currentSong.value?.id == updatedSong.id && _currentSong.value?.isGlobal == updatedSong.isGlobal) {
            _currentSong.value = updatedSong
        }
    }


    override fun onCleared() {
        analyticsJob?.cancel()
        super.onCleared()
        exoPlayer.release()
    }
}
