package com.cristo.scanf.features.voice.domain.model

sealed interface SpeechEvent {
    /** El micrófono ya está escuchando. */
    data object Listening : SpeechEvent

    /** Texto parcial mientras la persona habla. */
    data class Partial(val text: String) : SpeechEvent

    /** Frase completa reconocida. Es el último evento del flujo. */
    data class Final(val text: String) : SpeechEvent

    data class Error(val reason: SpeechError) : SpeechEvent
}

enum class SpeechError(val message: String) {
    NO_MATCH("No te entendí. Intenta hablar más claro."),
    TIMEOUT("No escuché nada. Intenta de nuevo."),
    NETWORK("El reconocimiento de voz necesita conexión a internet."),
    BUSY("El reconocimiento de voz está ocupado. Intenta de nuevo."),
    PERMISSION("Falta el permiso del micrófono."),
    UNAVAILABLE("Este teléfono no tiene reconocimiento de voz."),
    UNKNOWN("No se pudo usar el micrófono. Intenta de nuevo."),
}
