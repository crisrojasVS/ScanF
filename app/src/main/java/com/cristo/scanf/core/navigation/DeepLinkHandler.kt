package com.cristo.scanf.core.navigation

import android.content.Intent
import com.cristo.scanf.core.notifications.PushExtras
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A qué pantalla lleva cada tipo de notificación (null = solo abrir la app).
 * Función pura para poder probarla sin Android.
 */
fun routeForPush(type: String?, barcode: String?): String? = when (type) {
    // Usuario
    PushExtras.TYPE_REPORT_RESOLVED -> Routes.MY_REPORTS
    PushExtras.TYPE_PRODUCT_ALERT -> barcode?.takeIf { it.isNotBlank() }?.let(Routes::productDetail)
    PushExtras.TYPE_CONTACT_REPLIED -> Routes.NOTIFICATIONS
    // Administrador
    PushExtras.TYPE_NEW_REPORT -> Routes.ADMIN_REPORTS
    PushExtras.TYPE_NEW_MESSAGE -> Routes.ADMIN_MESSAGES
    else -> null
}

/**
 * Traduce el Intent de una notificación tocada a una ruta de navegación.
 * AppNavHost la consume cuando hay sesión y la ruta corresponde al rol.
 */
@Singleton
class DeepLinkHandler @Inject constructor() {

    private val _pendingRoute = MutableStateFlow<String?>(null)
    val pendingRoute: StateFlow<String?> = _pendingRoute.asStateFlow()

    fun handle(intent: Intent?) {
        val type = intent?.getStringExtra(PushExtras.TYPE) ?: return
        val route = routeForPush(type, intent.getStringExtra(PushExtras.BARCODE))
        // Se limpian los extras para no repetir la navegación al rotar o reabrir.
        intent.removeExtra(PushExtras.TYPE)
        if (route != null) _pendingRoute.value = route
    }

    fun consume() {
        _pendingRoute.value = null
    }
}
