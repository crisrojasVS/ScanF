package com.cristo.scanf.core.navigation

import android.content.Intent
import com.cristo.scanf.core.notifications.PushExtras
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Traduce el Intent de una notificación tocada a una ruta de navegación.
 * AppNavHost la consume cuando hay sesión de usuario.
 */
@Singleton
class DeepLinkHandler @Inject constructor() {

    private val _pendingRoute = MutableStateFlow<String?>(null)
    val pendingRoute: StateFlow<String?> = _pendingRoute.asStateFlow()

    fun handle(intent: Intent?) {
        val type = intent?.getStringExtra(PushExtras.TYPE) ?: return
        val barcode = intent.getStringExtra(PushExtras.BARCODE)

        val route = when (type) {
            PushExtras.TYPE_REPORT_RESOLVED -> Routes.MY_REPORTS
            PushExtras.TYPE_PRODUCT_ALERT -> barcode?.takeIf { it.isNotBlank() }?.let(Routes::productDetail)
            else -> null
        }
        // Se limpian los extras para no repetir la navegación al rotar o reabrir.
        intent.removeExtra(PushExtras.TYPE)
        if (route != null) _pendingRoute.value = route
    }

    fun consume() {
        _pendingRoute.value = null
    }
}
