package com.cristo.scanf.features.security.domain.repository

import com.cristo.scanf.features.security.domain.model.BiometricAvailability
import com.cristo.scanf.features.security.domain.model.BiometricResult

/** Hardware 5: lector de huella / reconocimiento facial (o PIN del teléfono como alternativa). */
interface BiometricRepository {
    fun availability(): BiometricAvailability

    /** Muestra el diálogo del sistema y espera el resultado. */
    suspend fun authenticate(title: String, subtitle: String): BiometricResult
}
