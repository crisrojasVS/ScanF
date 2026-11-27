package com.cristo.scanf.features.scanner.data.repository

import com.cristo.scanf.features.scanner.data.datasource.CameraScannerDataSource
import com.cristo.scanf.features.scanner.data.datasource.VibrationDataSource
import com.cristo.scanf.features.scanner.domain.hardware.CameraPreviewBinder
import com.cristo.scanf.features.scanner.domain.repository.HapticRepository
import com.cristo.scanf.features.scanner.domain.repository.ScannerRepository
import com.cristo.scanf.features.scanner.domain.repository.TorchRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class ScannerRepositoryImpl @Inject constructor(
    private val camera: CameraScannerDataSource,
) : ScannerRepository {
    override fun scanBarcodes(): Flow<String> = camera.barcodes()
    override fun previewBinder(): CameraPreviewBinder = camera
}

@Singleton
class TorchRepositoryImpl @Inject constructor(
    private val camera: CameraScannerDataSource,
) : TorchRepository {
    override val isAvailable: Boolean get() = camera.hasFlash
    override fun setTorch(enabled: Boolean) = camera.setTorch(enabled)
}

@Singleton
class HapticRepositoryImpl @Inject constructor(
    private val vibration: VibrationDataSource,
) : HapticRepository {
    override fun vibrateScanSuccess() = vibration.vibrate(80)
}
