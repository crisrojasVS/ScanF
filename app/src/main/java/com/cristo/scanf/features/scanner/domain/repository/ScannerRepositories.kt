package com.cristo.scanf.features.scanner.domain.repository

import com.cristo.scanf.features.scanner.domain.hardware.CameraPreviewBinder
import kotlinx.coroutines.flow.Flow

/** Hardware 1: cámara trasera + lector de códigos de barras. */
interface ScannerRepository {
    /** Flujo frío: al recolectar empieza el análisis; al cancelar se libera. */
    fun scanBarcodes(): Flow<String>

    fun previewBinder(): CameraPreviewBinder
}

/** Hardware 2: linterna (flash LED), para escanear con poca luz. */
interface TorchRepository {
    val isAvailable: Boolean
    fun setTorch(enabled: Boolean)
}

/** Hardware 3: vibrador, confirma que se leyó un código. */
interface HapticRepository {
    fun vibrateScanSuccess()
}
