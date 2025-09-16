package com.example.purritify.ui.screens.soundcapsule

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.repository.AnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject
import com.example.purritify.data.repository.TimeListenedData

data class TimeListenedUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val data: TimeListenedData? = null
)

@HiltViewModel
class TimeListenedViewModel @Inject constructor(
    private val analyticsRepo: AnalyticsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimeListenedUiState())
    val uiState: StateFlow<TimeListenedUiState> = _uiState.asStateFlow()

    init {
        Log.d("TimeListenedVM", "ViewModel created ✅")
        loadNow()
    }

    private fun loadNow() {
        viewModelScope.launch {
            _uiState.value = TimeListenedUiState(loading = true)
            val monthKey = YearMonth.now().toString()
            try {
                val detail = analyticsRepo.getTimeListenedDetail(monthKey)
                _uiState.value = TimeListenedUiState(data = detail, loading = false)
            } catch (t: Throwable) {
                _uiState.value = TimeListenedUiState(error = t.message, loading = false)
            }
        }
    }
}
