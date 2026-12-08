package com.cristo.scanf.features.security.data.datasource

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.cristo.scanf.features.security.domain.model.BiometricAvailability
import com.cristo.scanf.features.security.domain.model.BiometricResult
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Acceso directo a BiometricPrompt / BiometricManager. */
@Singleton
class BiometricDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val activityHolder: CurrentActivityHolder,
) {
    // Huella o rostro; si el teléfono no los tiene, el PIN/patrón/contraseña del sistema.
    private val authenticators = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    fun availability(): BiometricAvailability =
        when (BiometricManager.from(context).canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricAvailability.NO_HARDWARE
            else -> BiometricAvailability.UNAVAILABLE
        }

    suspend fun authenticate(title: String, subtitle: String): BiometricResult =
        withContext(Dispatchers.Main) block@{
            val activity = activityHolder.activity
                ?: return@block BiometricResult.Error("No se pudo abrir la verificación")

            suspendCancellableCoroutine<BiometricResult> { continuation ->
                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (continuation.isActive) continuation.resume(BiometricResult.Success)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (!continuation.isActive) return
                        val cancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                            errorCode == BiometricPrompt.ERROR_CANCELED
                        continuation.resume(
                            if (cancelled) BiometricResult.Cancelled else BiometricResult.Error(errString.toString()),
                        )
                    }
                    // onAuthenticationFailed: el propio diálogo deja reintentar, no se termina aquí.
                }

                val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(context), callback)
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setAllowedAuthenticators(authenticators)
                    .build()

                prompt.authenticate(info)
                // Si la corrutina se cancela (p. ej. se sale de la pantalla) se cierra el diálogo.
                continuation.invokeOnCancellation { prompt.cancelAuthentication() }
            }
        }
}
