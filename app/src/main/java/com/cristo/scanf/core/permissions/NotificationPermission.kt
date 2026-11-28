package com.cristo.scanf.core.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Permiso de notificaciones. En Android 13+ se pide en tiempo de ejecución (y se detecta
 * el rechazo permanente); antes de Android 13 siempre está concedido.
 * Nunca se pide al abrir la app: solo cuando el usuario está en un contexto donde
 * las notificaciones le sirven (tras enviar un reporte o en la pantalla de notificaciones).
 */
@Composable
fun rememberNotificationPermissionController(): PermissionController {
    val context = LocalContext.current
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionController(Manifest.permission.POST_NOTIFICATIONS, requestOnStart = false)
    } else {
        PermissionController(
            status = PermissionStatus.GRANTED,
            request = {},
            openSettings = { openNotificationSettings(context) },
        )
    }
}

fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
    )
}
