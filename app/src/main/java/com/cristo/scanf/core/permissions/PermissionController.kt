package com.cristo.scanf.core.permissions

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

enum class PermissionStatus {
    GRANTED,

    /** Aún no concedido; se puede volver a pedir. */
    DENIED,

    /** El usuario marcó "no volver a preguntar": solo se arregla desde Ajustes. */
    PERMANENTLY_DENIED,
}

class PermissionController(
    val status: PermissionStatus,
    val request: () -> Unit,
    val openSettings: () -> Unit,
)

/**
 * Pide un permiso en tiempo de ejecución, detecta el rechazo permanente y
 * vuelve a evaluar el estado al regresar de Ajustes.
 */
@Composable
fun rememberPermissionController(
    permission: String,
    requestOnStart: Boolean = true,
): PermissionController {
    val context = LocalContext.current
    var requestedOnce by rememberSaveable { mutableStateOf(false) }
    var status by remember { mutableStateOf(evaluate(context, permission, requestedOnce)) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        requestedOnce = true
        status = evaluate(context, permission, requestedOnce = true)
    }

    // Al volver de Ajustes (o del diálogo) se reevalúa.
    LifecycleResumeEffect(permission) {
        status = evaluate(context, permission, requestedOnce)
        onPauseOrDispose { }
    }

    LaunchedEffect(permission) {
        if (requestOnStart && status != PermissionStatus.GRANTED && !requestedOnce) {
            launcher.launch(permission)
        }
    }

    return PermissionController(
        status = status,
        request = { launcher.launch(permission) },
        openSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        },
    )
}

private fun evaluate(context: Context, permission: String, requestedOnce: Boolean): PermissionStatus {
    if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
        return PermissionStatus.GRANTED
    }
    val activity = context.findActivity()
    val canAskAgain = activity != null &&
        ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    return if (requestedOnce && !canAskAgain) PermissionStatus.PERMANENTLY_DENIED else PermissionStatus.DENIED
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
