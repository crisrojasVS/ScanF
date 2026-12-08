package com.cristo.scanf.features.security.domain.usecase

import com.cristo.scanf.core.preferences.AppPreferences
import com.cristo.scanf.features.security.domain.model.BiometricAvailability
import com.cristo.scanf.features.security.domain.model.BiometricResult
import com.cristo.scanf.features.security.domain.model.allowsProceeding
import com.cristo.scanf.features.security.domain.repository.AppLock
import com.cristo.scanf.features.security.domain.repository.BiometricRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** Pide huella/rostro/PIN. Si el teléfono no puede autenticar devuelve Unavailable sin mostrar nada. */
class AuthenticateUseCase @Inject constructor(
    private val repository: BiometricRepository,
) {
    suspend operator fun invoke(
        title: String = "Confirma tu identidad",
        subtitle: String = "Usa tu huella, rostro o PIN",
    ): BiometricResult =
        if (repository.availability() != BiometricAvailability.AVAILABLE) {
            BiometricResult.Unavailable
        } else {
            repository.authenticate(title, subtitle)
        }
}

class GetBiometricAvailabilityUseCase @Inject constructor(
    private val repository: BiometricRepository,
) {
    operator fun invoke(): BiometricAvailability = repository.availability()
}

class ObserveAppLockedUseCase @Inject constructor(
    private val appLock: AppLock,
) {
    operator fun invoke(): Flow<Boolean> = appLock.isLocked
}

class UnlockAppUseCase @Inject constructor(
    private val authenticate: AuthenticateUseCase,
    private val appLock: AppLock,
) {
    suspend operator fun invoke(): BiometricResult {
        val result = authenticate("Desbloquear ScanF", "Confirma tu identidad para continuar")
        if (result.allowsProceeding) appLock.markUnlocked()
        return result
    }
}

class ObserveBiometricLockUseCase @Inject constructor(
    private val preferences: AppPreferences,
) {
    operator fun invoke(): Flow<Boolean> = preferences.biometricLockEnabled
}

/**
 * Activa o desactiva el bloqueo biométrico del usuario. Ambos cambios piden autenticación,
 * y para activarlo el teléfono debe tener huella/rostro/PIN registrado.
 */
class SetBiometricLockUseCase @Inject constructor(
    private val repository: BiometricRepository,
    private val preferences: AppPreferences,
) {
    suspend operator fun invoke(enabled: Boolean): BiometricResult {
        if (repository.availability() != BiometricAvailability.AVAILABLE) {
            return BiometricResult.Unavailable
        }
        val result = repository.authenticate(
            title = if (enabled) "Activar bloqueo" else "Desactivar bloqueo",
            subtitle = "Confirma tu identidad para continuar",
        )
        if (result is BiometricResult.Success) preferences.setBiometricLockEnabled(enabled)
        return result
    }
}
