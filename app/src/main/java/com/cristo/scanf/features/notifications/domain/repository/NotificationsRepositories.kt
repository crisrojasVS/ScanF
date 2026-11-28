package com.cristo.scanf.features.notifications.domain.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.notifications.domain.model.AppNotification

/** Asociación del dispositivo (token FCM) con el usuario en la API. */
interface DeviceRepository {
    /** Obtiene el token actual y lo registra. No falla si Firebase no está configurado. */
    suspend fun registerCurrentDevice(): AppResult<Unit>

    /** Registra un token nuevo entregado por FCM (solo si hay sesión). */
    suspend fun registerToken(token: String): AppResult<Unit>

    /** Desasocia este dispositivo del usuario (al cerrar sesión). */
    suspend fun unregisterCurrentDevice(): AppResult<Unit>
}

interface NotificationsRepository {
    suspend fun getNotifications(): AppResult<List<AppNotification>>
    suspend fun markRead(id: Int): AppResult<AppNotification>
    suspend fun delete(id: Int): AppResult<Unit>
}
