package com.cristo.scanf

import android.app.Application
import com.cristo.scanf.core.notifications.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ScanFApp : Application() {

    /**
     * Se inyecta aquí para que los canales de notificación existan desde que arranca la app.
     * Así, cuando el sistema muestra un aviso con la app cerrada, su canal ("Avisos de ScanF"
     * o "Administración") ya está creado y se respeta el sonido y la importancia.
     */
    @Inject lateinit var notificationHelper: NotificationHelper
}
