package com.cristo.scanf.features.auth.domain.usecase

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.session.UserSession
import com.cristo.scanf.features.auth.domain.repository.AuthRepository
import com.cristo.scanf.features.notifications.domain.usecase.UnregisterDeviceUseCase
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class LoginUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(email: String, password: String): AppResult<UserSession> =
        repository.login(email.trim(), password)
}

/** Registra la cuenta y, si sale bien, inicia sesión automáticamente. */
class RegisterUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(name: String, email: String, password: String): AppResult<UserSession> =
        when (val result = repository.register(name.trim(), email.trim(), password)) {
            is AppResult.Success -> repository.login(email.trim(), password)
            is AppResult.Failure -> result
        }
}

/** Desasocia el dispositivo (push) y luego cierra la sesión. */
class LogoutUseCase @Inject constructor(
    private val repository: AuthRepository,
    private val unregisterDevice: UnregisterDeviceUseCase,
) {
    suspend operator fun invoke() {
        // Debe ir antes: necesita el token de sesión para que la API acepte la baja.
        unregisterDevice()
        repository.logout()
    }
}

class ObserveSessionUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    operator fun invoke(): Flow<UserSession?> = repository.observeSession()
}

class ObserveSessionExpiredUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    operator fun invoke(): Flow<Unit> = repository.observeSessionExpired()
}
