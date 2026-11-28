package com.cristo.scanf.features.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.auth.domain.usecase.ObserveSessionUseCase
import com.cristo.scanf.features.history.domain.model.ScanItem
import com.cristo.scanf.features.history.domain.usecase.ObserveHistoryUseCase
import com.cristo.scanf.features.history.domain.usecase.ObserveSummaryUseCase
import com.cristo.scanf.features.history.domain.usecase.RefreshHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val userName: String = "",
    val totalScans: Int = 0,
    val totalFavorites: Int = 0,
    val recent: List<ScanItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val hasLoaded: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    observeHistory: ObserveHistoryUseCase,
    observeSummary: ObserveSummaryUseCase,
    private val refreshHistory: RefreshHistoryUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeSession()
            .onEach { session -> _uiState.update { it.copy(userName = session?.name.orEmpty()) } }
            .launchIn(viewModelScope)

        observeSummary()
            .onEach { s -> _uiState.update { it.copy(totalScans = s.totalScans, totalFavorites = s.totalFavorites) } }
            .launchIn(viewModelScope)

        observeHistory()
            .map { it.take(RECENT_COUNT) }
            .onEach { recent -> _uiState.update { it.copy(recent = recent) } }
            .launchIn(viewModelScope)
    }

    fun refresh() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            val result = refreshHistory()
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    hasLoaded = true,
                    errorMessage = (result as? AppResult.Failure)?.error?.toMessage(),
                )
            }
        }
    }

    private companion object {
        const val RECENT_COUNT = 3
    }
}
