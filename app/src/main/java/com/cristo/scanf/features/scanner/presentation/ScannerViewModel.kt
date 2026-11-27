package com.cristo.scanf.features.scanner.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.product.domain.usecase.ScanProductUseCase
import com.cristo.scanf.features.scanner.domain.hardware.CameraPreviewBinder
import com.cristo.scanf.features.scanner.domain.usecase.GetCameraPreviewUseCase
import com.cristo.scanf.features.scanner.domain.usecase.IsTorchAvailableUseCase
import com.cristo.scanf.features.scanner.domain.usecase.ObserveBarcodesUseCase
import com.cristo.scanf.features.scanner.domain.usecase.SetTorchUseCase
import com.cristo.scanf.features.scanner.domain.usecase.VibrateOnScanUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScannerUiState(
    val isProcessing: Boolean = false,
    val torchAvailable: Boolean = false,
    val torchOn: Boolean = false,
    val errorMessage: String? = null,
    val showManualDialog: Boolean = false,
    val manualCode: String = "",
)

sealed interface ScannerEvent {
    data class ProductScanned(val barcode: String) : ScannerEvent
}

@HiltViewModel
class ScannerViewModel @Inject constructor(
    observeBarcodes: ObserveBarcodesUseCase,
    getCameraPreview: GetCameraPreviewUseCase,
    isTorchAvailable: IsTorchAvailableUseCase,
    private val setTorch: SetTorchUseCase,
    private val vibrateOnScan: VibrateOnScanUseCase,
    private val scanProduct: ScanProductUseCase,
) : ViewModel() {

    private val barcodes: Flow<String> = observeBarcodes()

    val previewBinder: CameraPreviewBinder = getCameraPreview()

    private val _uiState = MutableStateFlow(ScannerUiState(torchAvailable = isTorchAvailable()))
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private val _events = Channel<ScannerEvent>(Channel.BUFFERED)
    val events: Flow<ScannerEvent> = _events.receiveAsFlow()

    private var scanJob: Job? = null
    private var lastCode: String? = null
    private var lastCodeTime = 0L

    /** Empieza a leer códigos. Se llama cuando la pantalla es visible y hay permiso. */
    fun startScanning() {
        if (scanJob?.isActive == true) return
        scanJob = barcodes
            .onEach { onBarcodeDetected(it) }
            .launchIn(viewModelScope)
    }

    /** Se llama al ocultar la pantalla: detiene el análisis y apaga la linterna. */
    fun stopScanning() {
        scanJob?.cancel()
        scanJob = null
        if (_uiState.value.torchOn) {
            setTorch(false)
            _uiState.update { it.copy(torchOn = false) }
        }
    }

    fun onToggleTorch() {
        val next = !_uiState.value.torchOn
        setTorch(next)
        _uiState.update { it.copy(torchOn = next) }
    }

    private fun onBarcodeDetected(code: String) {
        val state = _uiState.value
        if (state.isProcessing || state.errorMessage != null) return

        // Evita volver a procesar el mismo código justo al regresar de la ficha.
        val now = System.currentTimeMillis()
        if (code == lastCode && now - lastCodeTime < REPEAT_COOLDOWN_MS) return
        lastCode = code
        lastCodeTime = now

        vibrateOnScan()
        processCode(code)
    }

    private fun processCode(code: String) {
        _uiState.update { it.copy(isProcessing = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = scanProduct(code)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isProcessing = false, showManualDialog = false, manualCode = "") }
                    _events.send(ScannerEvent.ProductScanned(result.data.barcode))
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isProcessing = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }

    fun onDismissError() {
        lastCode = null
        _uiState.update { it.copy(errorMessage = null) }
    }

    // --- Captura manual -------------------------------------------------

    fun onOpenManual() = _uiState.update { it.copy(showManualDialog = true) }

    fun onDismissManual() = _uiState.update { it.copy(showManualDialog = false, manualCode = "") }

    fun onManualCodeChange(value: String) =
        _uiState.update { it.copy(manualCode = value.filter(Char::isDigit).take(14)) }

    fun onManualSubmit() {
        val state = _uiState.value
        if (state.isProcessing) return
        processCode(state.manualCode)
    }

    override fun onCleared() {
        if (_uiState.value.torchOn) setTorch(false)
        super.onCleared()
    }

    private companion object {
        const val REPEAT_COOLDOWN_MS = 3_000L
    }
}
