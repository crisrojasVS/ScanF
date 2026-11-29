package com.cristo.scanf.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.cristo.scanf.MainActivity
import com.cristo.scanf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Claves de los datos que viajan en el push y en el Intent al tocar la notificación. */
object PushExtras {
    const val TYPE = "type"
    const val REF_ID = "refId"
    const val BARCODE = "barcode"

    // Para usuarios
    const val TYPE_REPORT_RESOLVED = "report_resolved"
    const val TYPE_PRODUCT_ALERT = "product_alert"
    const val TYPE_CONTACT_REPLIED = "contact_replied"

    // Para administradores
    const val TYPE_NEW_REPORT = "new_report"
    const val TYPE_NEW_MESSAGE = "new_message"

    /** Los avisos de administración van a su propio canal, para poder silenciarlos aparte. */
    fun isAdminType(type: String?): Boolean = type == TYPE_NEW_REPORT || type == TYPE_NEW_MESSAGE
}

/** Crea el canal propio de ScanF y muestra las notificaciones. */
@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.notification_channel_description) },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                ADMIN_CHANNEL_ID,
                context.getString(R.string.notification_channel_admin_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = context.getString(R.string.notification_channel_admin_description) },
        )
    }

    /** Muestra la notificación. Al tocarla se abre la pantalla que corresponde al [type]. */
    fun show(title: String, body: String, type: String?, refId: String?, barcode: String?) {
        val manager = NotificationManagerCompat.from(context)
        // Sin permiso POST_NOTIFICATIONS (Android 13+) no se muestra nada.
        if (!manager.areNotificationsEnabled()) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            type?.let { putExtra(PushExtras.TYPE, it) }
            refId?.let { putExtra(PushExtras.REF_ID, it) }
            barcode?.let { putExtra(PushExtras.BARCODE, it) }
        }
        val notificationId = System.currentTimeMillis().toInt()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val channelId = if (PushExtras.isAdminType(type)) ADMIN_CHANNEL_ID else CHANNEL_ID
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_scanf)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        @Suppress("MissingPermission") // areNotificationsEnabled() ya lo verificó
        manager.notify(notificationId, notification)
    }

    companion object {
        const val CHANNEL_ID = "scanf_alerts"
        const val ADMIN_CHANNEL_ID = "scanf_admin"
    }
}
