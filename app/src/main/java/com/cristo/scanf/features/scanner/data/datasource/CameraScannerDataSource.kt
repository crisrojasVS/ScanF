package com.cristo.scanf.features.scanner.data.datasource

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.cristo.scanf.features.scanner.domain.hardware.CameraPreviewBinder
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * Acceso directo al hardware de la cámara con CameraX + ML Kit.
 * También controla el flash (linterna), que pertenece a la misma cámara.
 * Se crea de forma perezosa en el hilo principal.
 */
@Singleton
class CameraScannerDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : CameraPreviewBinder {

    private val controller: LifecycleCameraController by lazy {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            setEnabledUseCases(LifecycleCameraController.IMAGE_ANALYSIS)
        }
    }

    val hasFlash: Boolean
        get() = context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_FLASH)

    override fun bind(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        previewView.controller = controller
        controller.bindToLifecycle(lifecycleOwner)
    }

    /** Libera la cámara (y apaga la linterna) al salir de la pantalla. */
    override fun unbind(previewView: PreviewView) {
        runCatching { controller.enableTorch(false) }
        controller.clearImageAnalysisAnalyzer()
        controller.unbind()
        previewView.controller = null
    }

    fun setTorch(enabled: Boolean) {
        // Si la cámara aún no está abierta, la operación falla sin lanzar excepción.
        runCatching { controller.enableTorch(enabled) }
    }

    /** Emite el valor de cada código EAN/UPC detectado. */
    fun barcodes(): Flow<String> = callbackFlow {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
            )
            .build()
        val scanner = BarcodeScanning.getClient(options)
        val executor = ContextCompat.getMainExecutor(context)

        controller.setImageAnalysisAnalyzer(
            executor,
            MlKitAnalyzer(
                listOf(scanner),
                ImageAnalysis.COORDINATE_SYSTEM_ORIGINAL,
                executor,
            ) { result ->
                result?.getValue(scanner)
                    ?.firstNotNullOfOrNull { it.rawValue }
                    ?.let { trySend(it) }
            },
        )

        awaitClose {
            controller.clearImageAnalysisAnalyzer()
            scanner.close()
        }
    }.conflate()
}
