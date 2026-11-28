package com.cristo.scanf.features.notifications.data.fcm

import com.cristo.scanf.core.notifications.NotificationHelper
import com.cristo.scanf.core.notifications.PushExtras
import com.cristo.scanf.features.notifications.domain.usecase.RegisterFcmTokenUseCase
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Recibe de FCM los tokens nuevos y los mensajes.
 * El backend manda mensajes "data" (type, refId, barcode, title, body) para que esta
 * clase siempre muestre la notificación en el canal de ScanF y abra la pantalla correcta.
 */
@AndroidEntryPoint
class ScanFMessagingService : FirebaseMessagingService() {

    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var registerFcmToken: RegisterFcmTokenUseCase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        scope.launch { registerFcmToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val title = data["title"] ?: message.notification?.title ?: "ScanF"
        val body = data["body"] ?: message.notification?.body ?: return

        notificationHelper.show(
            title = title,
            body = body,
            type = data[PushExtras.TYPE],
            refId = data[PushExtras.REF_ID],
            barcode = data[PushExtras.BARCODE],
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
