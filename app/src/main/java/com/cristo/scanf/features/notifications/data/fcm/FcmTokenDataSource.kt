package com.cristo.scanf.features.notifications.data.fcm

import com.google.firebase.messaging.FirebaseMessaging
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Obtiene el token FCM del dispositivo. Si Firebase no está configurado
 * (falta google-services.json) devuelve null en lugar de fallar.
 */
@Singleton
class FcmTokenDataSource @Inject constructor() {

    suspend fun getToken(): String? = runCatching {
        suspendCancellableCoroutine<String?> { continuation ->
            FirebaseMessaging.getInstance().token
                .addOnCompleteListener { task ->
                    continuation.resume(if (task.isSuccessful) task.result else null)
                }
        }
    }.getOrNull()
}
