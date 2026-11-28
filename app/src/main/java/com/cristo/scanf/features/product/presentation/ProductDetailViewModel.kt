package com.cristo.scanf.features.product.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.favorites.domain.usecase.ObserveIsFavoriteUseCase
import com.cristo.scanf.features.favorites.domain.usecase.SetFavoriteUseCase
import com.cristo.scanf.features.history.domain.usecase.RefreshHistoryUseCase
import com.cristo.scanf.features.product.domain.model.Product
import com.cristo.scanf.features.reports.domain.model.MAX_REPORT_LENGTH
import com.cristo.scanf.features.reports.domain.model.ReportType
import com.cristo.scanf.features.reports.domain.usecase.CreateReportUseCase
import com.cristo.scanf.features.product.domain.usecase.GetProductByBarcodeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductDetailUiState(
    val isLoading: Boolean = true,
    val product: Product? = null,
    val errorMessage: String? = null,
    val isFavorite: Boolean = false,
    val isFavoriteBusy: Boolean = false,
    val message: String? = null,
    // Reporte de dato incorrecto
    val showReportDialog: Boolean = false,
    val reportType: ReportType = ReportType.WRONG_NUTRITION,
    val reportDescription: String = "",
    val reportError: String? = null,
    val isSendingReport: Boolean = false,
    /** true justo después de enviar: la pantalla ofrece activar las notificaciones. */
    val reportSent: Boolean = false,
)

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getProduct: GetProductByBarcodeUseCase,
    private val observeIsFavorite: ObserveIsFavoriteUseCase,
    private val setFavorite: SetFavoriteUseCase,
    private val refreshHistory: RefreshHistoryUseCase,
    private val createReport: CreateReportUseCase,
) : ViewModel() {

    private val barcode: String = checkNotNull(savedStateHandle["barcode"])

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    private var favoriteObserved = false

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = getProduct(barcode)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, product = result.data) }
                    observeFavorite(result.data.id)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }

    /** El corazón se lee de Room (fuente única); el refresco asegura que el escaneo recién hecho esté en caché. */
    private fun observeFavorite(productId: Int) {
        if (favoriteObserved) return
        favoriteObserved = true
        observeIsFavorite(productId)
            .onEach { fav -> _uiState.update { it.copy(isFavorite = fav) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { refreshHistory() }
    }

    fun onToggleFavorite() {
        val state = _uiState.value
        val product = state.product ?: return
        if (state.isFavoriteBusy) return

        _uiState.update { it.copy(isFavoriteBusy = true) }
        viewModelScope.launch {
            val result = setFavorite(product.id, !state.isFavorite)
            _uiState.update {
                it.copy(
                    isFavoriteBusy = false,
                    message = (result as? AppResult.Failure)?.error?.toMessage(),
                )
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    // --- Reportar dato incorrecto ---------------------------------------

    fun onReportClick() = _uiState.update {
        it.copy(showReportDialog = true, reportDescription = "", reportError = null, reportType = ReportType.WRONG_NUTRITION)
    }

    fun onReportDismiss() = _uiState.update { it.copy(showReportDialog = false, reportError = null) }

    fun onReportTypeChange(type: ReportType) = _uiState.update { it.copy(reportType = type) }

    fun onReportDescriptionChange(value: String) =
        _uiState.update { it.copy(reportDescription = value.take(MAX_REPORT_LENGTH), reportError = null) }

    fun onReportSubmit() {
        val state = _uiState.value
        val product = state.product ?: return
        if (state.isSendingReport) return

        _uiState.update { it.copy(isSendingReport = true, reportError = null) }
        viewModelScope.launch {
            when (val result = createReport(product.id, state.reportType, state.reportDescription)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isSendingReport = false, showReportDialog = false, reportSent = true)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSendingReport = false, reportError = result.error.toMessage())
                }
            }
        }
    }

    fun onReportSentHandled() = _uiState.update { it.copy(reportSent = false) }
}
