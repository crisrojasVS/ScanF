package com.cristo.scanf.core.session

/** Borra los datos locales del usuario (caché de Room) al cerrar o perder la sesión. */
interface SessionDataCleaner {
    suspend fun clearUserData()
}
