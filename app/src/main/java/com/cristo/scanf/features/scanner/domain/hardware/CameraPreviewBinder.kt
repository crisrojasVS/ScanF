package com.cristo.scanf.features.scanner.domain.hardware

import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner

/**
 * Puente mínimo entre la vista de la cámara y el hardware.
 * La UI solo "enchufa" su PreviewView; abrir, configurar y liberar la cámara
 * lo decide la capa data. (Es el único tipo de Android permitido en domain,
 * porque el preview necesita una vista.)
 */
interface CameraPreviewBinder {
    fun bind(previewView: PreviewView, lifecycleOwner: LifecycleOwner)
    fun unbind(previewView: PreviewView)
}
