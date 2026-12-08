package com.cristo.scanf.features.auth.data.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.common.onSuccess
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.core.session.SessionDataCleaner
import com.cristo.scanf.core.session.SessionEvents
import com.cristo.scanf.core.session.SessionStorage
import com.cristo.scanf.core.session.UserSession
import com.cristo.scanf.features.auth.data.mapper.toSession
import com.cristo.scanf.features.auth.data.remote.AuthApi
import com.cristo.scanf.features.auth.data.remote.dto.LoginRequestDto
import com.cristo.scanf.features.auth.data.remote.dto.RegisterRequestDto
import com.cristo.scanf.features.auth.domain.repository.AuthRepository
import com.cristo.scanf.features.security.domain.repository.AppLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: AuthApi,
    private val sessionStorage: SessionStorage,
    private val sessionEvents: SessionEvents,
    private val dataCleaner: SessionDataCleaner,
    private val appLock: AppLock,
) : AuthRepository {

    override suspend fun login(email: String, password: String): AppResult<UserSession> =
        safeApiCall { api.login(LoginRequestDto(email = email, password = password)) }
            .map { it.toSession() }
            .onSuccess {
                // Iniciar sesión ya es una verificación: no se vuelve a pedir la huella.
                appLock.markUnlocked()
                sessionStorage.save(it)
            }

    override suspend fun register(name: String, email: String, password: String): AppResult<Unit> =
        safeApiCall {
            api.register(RegisterRequestDto(name = name, email = email, password = password))
        }.map { }

    override suspend fun logout() {
        // Mejor esfuerzo: si falla la red, igual se limpia la sesión local.
        safeApiCall { api.logout() }
        sessionStorage.clear()
        dataCleaner.clearUserData()
    }

    override fun observeSession(): Flow<UserSession?> = sessionStorage.session

    override fun observeSessionExpired(): Flow<Unit> = sessionEvents.unauthorized
}
