package com.cristo.scanf.features.scanner.presentation

import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cristo.scanf.features.scanner.domain.hardware.CameraPreviewBinder

/**
 * Solo dibuja la vista previa. Abrir y liberar la cámara lo hace [binder]
 * (capa data); aquí no hay lógica de hardware.
 */
@Composable
fun CameraPreview(binder: CameraPreviewBinder, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }

    AndroidView(factory = { previewView }, modifier = modifier)

    DisposableEffect(binder, lifecycleOwner) {
        binder.bind(previewView, lifecycleOwner)
        onDispose { binder.unbind(previewView) }
    }
}
