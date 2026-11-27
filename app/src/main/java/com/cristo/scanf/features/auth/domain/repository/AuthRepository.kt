package com.cristo.scanf.features.auth.domain.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.session.UserSession
import kotlinx.coroutines.flow.Flow

interface AuthRepository {

    /** Inicia sesión y guarda la sesión (token + rol) si es correcto. */
    suspend fun login(email: String, password: String): AppResult<UserSession>

    suspend fun register(name: String, email: String, password: String): AppResult<Unit>

    /** Cierra sesión en el servidor (mejor esfuerzo) y limpia la sesión local. */
    suspend fun logout()

    fun observeSession(): Flow<UserSession?>

    fun observeSessionExpired(): Flow<Unit>
}
