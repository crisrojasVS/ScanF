package com.cristo.scanf.features.notifications.domain.usecase

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.notifications.domain.model.AppNotification
import com.cristo.scanf.features.notifications.domain.repository.DeviceRepository
import com.cristo.scanf.features.notifications.domain.repository.NotificationsRepository
import javax.inject.Inject

/** Asocia este dispositivo al usuario que acaba de iniciar sesión. */
class RegisterDeviceUseCase @Inject constructor(private val repository: DeviceRepository) {
    suspend operator fun invoke(): AppResult<Unit> = repository.registerCurrentDevice()
}

/** FCM entregó un token nuevo: se envía a la API si hay sesión. */
class RegisterFcmTokenUseCase @Inject constructor(private val repository: DeviceRepository) {
    suspend operator fun invoke(token: String): AppResult<Unit> = repository.registerToken(token)
}

/** Desasocia el dispositivo antes de cerrar sesión. */
class UnregisterDeviceUseCase @Inject constructor(private val repository: DeviceRepository) {
    suspend operator fun invoke(): AppResult<Unit> = repository.unregisterCurrentDevice()
}

class GetNotificationsUseCase @Inject constructor(private val repository: NotificationsRepository) {
    suspend operator fun invoke(): AppResult<List<AppNotification>> = repository.getNotifications()
}

class MarkNotificationReadUseCase @Inject constructor(private val repository: NotificationsRepository) {
    suspend operator fun invoke(id: Int): AppResult<AppNotification> = repository.markRead(id)
}

class DeleteNotificationUseCase @Inject constructor(private val repository: NotificationsRepository) {
    suspend operator fun invoke(id: Int): AppResult<Unit> = repository.delete(id)
}
