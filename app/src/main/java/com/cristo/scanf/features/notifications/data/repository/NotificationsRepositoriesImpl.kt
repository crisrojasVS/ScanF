package com.cristo.scanf.features.notifications.data.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.core.session.SessionStorage
import com.cristo.scanf.features.notifications.data.fcm.FcmTokenDataSource
import com.cristo.scanf.features.notifications.data.remote.DeviceRequestDto
import com.cristo.scanf.features.notifications.data.remote.NotificationDto
import com.cristo.scanf.features.notifications.data.remote.NotificationsApi
import com.cristo.scanf.features.notifications.domain.model.AppNotification
import com.cristo.scanf.features.notifications.domain.model.NotificationType
import com.cristo.scanf.features.notifications.domain.repository.DeviceRepository
import com.cristo.scanf.features.notifications.domain.repository.NotificationsRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRepositoryImpl @Inject constructor(
    private val api: NotificationsApi,
    private val tokenSource: FcmTokenDataSource,
    private val sessionStorage: SessionStorage,
) : DeviceRepository {

    override suspend fun registerCurrentDevice(): AppResult<Unit> {
        // Sin Firebase configurado no hay token: no es un error del usuario.
        val token = tokenSource.getToken() ?: return AppResult.Success(Unit)
        return registerToken(token)
    }

    override suspend fun registerToken(token: String): AppResult<Unit> {
        if (sessionStorage.getToken() == null) return AppResult.Success(Unit)
        return safeApiCall { api.registerDevice(DeviceRequestDto(fcmToken = token)) }
    }

    override suspend fun unregisterCurrentDevice(): AppResult<Unit> {
        val token = tokenSource.getToken() ?: return AppResult.Success(Unit)
        return safeApiCall { api.unregisterDevice(token) }
    }
}

@Singleton
class NotificationsRepositoryImpl @Inject constructor(
    private val api: NotificationsApi,
) : NotificationsRepository {

    override suspend fun getNotifications(): AppResult<List<AppNotification>> =
        safeApiCall { api.getNotifications(page = 1, limit = 50) }
            .map { page -> page.data.map { it.toDomain() } }

    override suspend fun markRead(id: Int): AppResult<AppNotification> =
        safeApiCall { api.markRead(id) }.map { it.toDomain() }

    override suspend fun delete(id: Int): AppResult<Unit> =
        safeApiCall { api.deleteNotification(id) }
}

private fun NotificationDto.toDomain() = AppNotification(
    id = id,
    title = title,
    body = body,
    type = NotificationType.fromValue(type),
    barcode = barcode,
    isRead = isRead,
    createdAt = runCatching { Instant.parse(createdAt).toEpochMilli() }.getOrDefault(0L),
)
