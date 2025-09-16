package com.example.purritify.ui.screens.soundcapsule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.repository.AnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject
import com.example.purritify.data.repository.TopSongsData

data class TopSongsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val data: TopSongsData? = null
)

@HiltViewModel
class TopSongsViewModel @Inject constructor(
    private val analyticsRepo: AnalyticsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TopSongsUiState())
    val uiState: StateFlow<TopSongsUiState> = _uiState.asStateFlow()

    init {
        loadNow()
    }

    private fun loadNow() {
        viewModelScope.launch {
            _uiState.value = TopSongsUiState(loading = true)
            val monthKey = YearMonth.now().toString()
            try {
                val detail = analyticsRepo.getTopSongsDetail(monthKey)
                _uiState.value = TopSongsUiState(data = detail, loading = false)
            } catch (t: Throwable) {
                _uiState.value = TopSongsUiState(error = t.message, loading = false)
            }
        }
    }
}
