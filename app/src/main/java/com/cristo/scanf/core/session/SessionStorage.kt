package com.cristo.scanf.core.session

import kotlinx.coroutines.flow.Flow

/**
 * Abstracción de la persistencia de sesión (token + rol).
 * La implementación actual usa DataStore, pero el resto de la app no lo sabe.
 */
interface SessionStorage {
    /** Sesión actual o null si no hay sesión iniciada. */
    val session: Flow<UserSession?>

    suspend fun getSession(): UserSession?
    suspend fun getToken(): String?
    suspend fun save(session: UserSession)
    suspend fun clear()
}
