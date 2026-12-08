package com.cristo.scanf.features.voice.domain.usecase

import com.cristo.scanf.features.voice.domain.model.SpeechEvent
import com.cristo.scanf.features.voice.domain.repository.SpeechRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class IsSpeechAvailableUseCase @Inject constructor(private val repository: SpeechRepository) {
    operator fun invoke(): Boolean = repository.isAvailable()
}

/** Abre el micrófono mientras se recolecte el flujo. */
class ListenToSpeechUseCase @Inject constructor(private val repository: SpeechRepository) {
    operator fun invoke(): Flow<SpeechEvent> = repository.listen()
}
