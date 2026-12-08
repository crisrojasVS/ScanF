package com.cristo.scanf.features.voice.data.repository

import com.cristo.scanf.features.voice.data.datasource.SpeechRecognizerDataSource
import com.cristo.scanf.features.voice.domain.model.SpeechEvent
import com.cristo.scanf.features.voice.domain.repository.SpeechRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class SpeechRepositoryImpl @Inject constructor(
    private val dataSource: SpeechRecognizerDataSource,
) : SpeechRepository {
    override fun isAvailable(): Boolean = dataSource.isAvailable()
    override fun listen(): Flow<SpeechEvent> = dataSource.listen()
}
