package com.cristo.scanf.features.security.domain.model

/** Estado del lector biométrico / bloqueo de pantalla del teléfono. */
enum class BiometricAvailability {
    AVAILABLE,

    /** El teléfono tiene el hardware pero el usuario no ha registrado huella/rostro/PIN. */
    NONE_ENROLLED,
    NO_HARDWARE,
    UNAVAILABLE,
}

sealed interface BiometricResult {
    data object Success : BiometricResult

    /** El usuario cerró el diálogo. */
    data object Cancelled : BiometricResult

    /** Demasiados intentos fallidos o error del sensor. */
    data class Error(val message: String) : BiometricResult

    /** El teléfono no puede autenticar (sin hardware o sin huella/PIN registrado). */
    data object Unavailable : BiometricResult
}

/**
 * Para acciones sensibles: se puede continuar si se autenticó o si el teléfono
 * no tiene cómo autenticar (así nadie queda bloqueado fuera de su propia cuenta).
 */
val BiometricResult.allowsProceeding: Boolean
    get() = this is BiometricResult.Success || this is BiometricResult.Unavailable
