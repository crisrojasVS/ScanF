package com.cristo.scanf.features.voice.domain.repository

import com.cristo.scanf.features.voice.domain.model.SpeechEvent
import kotlinx.coroutines.flow.Flow

/** Hardware 4: micrófono + reconocimiento de voz. */
interface SpeechRepository {
    fun isAvailable(): Boolean

    /**
     * Flujo frío: al recolectarlo se abre el micrófono; al cancelar la recolección
     * (o al terminar) se libera el reconocedor.
     */
    fun listen(): Flow<SpeechEvent>
}
