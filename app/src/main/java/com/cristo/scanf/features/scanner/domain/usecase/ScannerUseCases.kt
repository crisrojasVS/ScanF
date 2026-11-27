package com.cristo.scanf.features.scanner.domain.usecase

import com.cristo.scanf.features.scanner.domain.hardware.CameraPreviewBinder
import com.cristo.scanf.features.scanner.domain.repository.HapticRepository
import com.cristo.scanf.features.scanner.domain.repository.ScannerRepository
import com.cristo.scanf.features.scanner.domain.repository.TorchRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveBarcodesUseCase @Inject constructor(
    private val repository: ScannerRepository,
) {
    operator fun invoke(): Flow<String> = repository.scanBarcodes()
}

class GetCameraPreviewUseCase @Inject constructor(
    private val repository: ScannerRepository,
) {
    operator fun invoke(): CameraPreviewBinder = repository.previewBinder()
}

class IsTorchAvailableUseCase @Inject constructor(
    private val repository: TorchRepository,
) {
    operator fun invoke(): Boolean = repository.isAvailable
}

class SetTorchUseCase @Inject constructor(
    private val repository: TorchRepository,
) {
    operator fun invoke(enabled: Boolean) = repository.setTorch(enabled)
}

class VibrateOnScanUseCase @Inject constructor(
    private val repository: HapticRepository,
) {
    operator fun invoke() = repository.vibrateScanSuccess()
}
