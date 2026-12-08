package com.cristo.scanf.features.security.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Bloqueo de la app. Se activa al abrirla en frío y al volver tras un rato en segundo plano,
 * pero solo cuando corresponde (administradores siempre; usuarios si lo activaron en su perfil).
 */
interface AppLock {
    /** true = hay que mostrar la pantalla de bloqueo. */
    val isLocked: Flow<Boolean>

    /** Se llama tras autenticarse (o al iniciar sesión, que ya es una autenticación). */
    fun markUnlocked()
}
