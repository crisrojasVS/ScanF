package com.cristo.scanf.core.preferences

import kotlinx.coroutines.flow.Flow

/**
 * Preferencias del dispositivo (no de la cuenta). Viven en el teléfono y no se envían a la API.
 * Es una abstracción: hoy usa DataStore, pero el resto de la app no lo sabe.
 */
interface AppPreferences {
    /** El usuario pide huella o rostro al abrir la app. (Para administradores siempre se exige.) */
    val biometricLockEnabled: Flow<Boolean>

    suspend fun setBiometricLockEnabled(enabled: Boolean)
}
