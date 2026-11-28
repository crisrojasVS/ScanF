package com.cristo.scanf.features.history.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.history.domain.model.ScanItem
import com.cristo.scanf.features.history.domain.usecase.ClearHistoryUseCase
import com.cristo.scanf.features.history.domain.usecase.DeleteScanUseCase
import com.cristo.scanf.features.history.domain.usecase.ObserveHistoryUseCase
import com.cristo.scanf.features.history.domain.usecase.RefreshHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val query: String = "",
    val onlyFavorites: Boolean = false,
    val items: List<ScanItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val hasLoaded: Boolean = false,
    val errorMessage: String? = null,
    val message: String? = null,
    val showClearDialog: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observeHistory: ObserveHistoryUseCase,
    private val refreshHistory: RefreshHistoryUseCase,
    private val deleteScan: DeleteScanUseCase,
    private val clearHistory: ClearHistoryUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HistoryUiState(onlyFavorites = savedStateHandle["favorites"] ?: false),
    )
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        // La UI siempre lee de Room; al cambiar búsqueda o filtro se reconsulta.
        _uiState
            .map { it.query to it.onlyFavorites }
            .distinctUntilChanged()
            .flatMapLatest { (query, onlyFavorites) -> observeHistory(query, onlyFavorites) }
            .onEach { items -> _uiState.update { it.copy(items = items) } }
            .launchIn(viewModelScope)
    }

    /** Actualiza la caché con el servidor. Si falla, se siguen mostrando los datos guardados. */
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

    fun onQueryChange(value: String) = _uiState.update { it.copy(query = value) }

    fun onFilterChange(onlyFavorites: Boolean) = _uiState.update { it.copy(onlyFavorites = onlyFavorites) }

    fun onDelete(item: ScanItem) {
        viewModelScope.launch {
            val result = deleteScan(item.id)
            if (result is AppResult.Failure) {
                _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    fun onClearRequest() = _uiState.update { it.copy(showClearDialog = true) }

    fun onClearDismiss() = _uiState.update { it.copy(showClearDialog = false) }

    fun onClearConfirm() {
        _uiState.update { it.copy(showClearDialog = false) }
        viewModelScope.launch {
            val result = clearHistory()
            if (result is AppResult.Failure) {
                _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
