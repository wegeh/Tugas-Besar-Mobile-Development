// SongEventBus.kt
package com.example.purritify.util

import com.example.purritify.ui.models.SongData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object SongEventBus {
    private val _songChangedEvent = MutableSharedFlow<SongEvent>(replay = 0)
    val songChangedEvent = _songChangedEvent.asSharedFlow()

    private val _analyticsChanged = MutableSharedFlow<Unit>(replay = 0)
    val analyticsChanged = _analyticsChanged.asSharedFlow()

    sealed class SongEvent {
        data class Updated(val song: SongData) : SongEvent()
        data class Deleted(val songId: String, val isGlobal: Boolean) : SongEvent()
    }
    suspend fun notifyAnalyticsChanged() {
        _analyticsChanged.emit(Unit)
    }

    suspend fun notifyChange(song: SongData) {
        _songChangedEvent.emit(SongEvent.Updated(song))
    }


    suspend fun notifyDelete(songId: String, isGlobal: Boolean) {
        _songChangedEvent.emit(SongEvent.Deleted(songId, isGlobal))
    }
}