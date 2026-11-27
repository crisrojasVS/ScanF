package com.cristo.scanf.features.auth.domain.usecase

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.session.UserSession
import com.cristo.scanf.features.auth.domain.repository.AuthRepository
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

class LogoutUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke() = repository.logout()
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
