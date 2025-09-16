package com.example.purritify.ui.screens.soundcapsule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.repository.AnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject
import com.example.purritify.data.repository.TopArtistsData

data class TopArtistsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val data: TopArtistsData? = null
)

@HiltViewModel
class TopArtistsViewModel @Inject constructor(
    private val analyticsRepo: AnalyticsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TopArtistsUiState())
    val uiState: StateFlow<TopArtistsUiState> = _uiState.asStateFlow()

    init {
        loadNow()
    }

    private fun loadNow() {
        viewModelScope.launch {
            _uiState.value = TopArtistsUiState(loading = true)
            val monthKey = YearMonth.now().toString()
            try {
                val detail = analyticsRepo.getTopArtistsDetail(monthKey)
                _uiState.value = TopArtistsUiState(data = detail, loading = false)
            } catch (t: Throwable) {
                _uiState.value = TopArtistsUiState(error = t.message, loading = false)
            }
        }
    }
}
