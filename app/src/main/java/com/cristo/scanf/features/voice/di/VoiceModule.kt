package com.cristo.scanf.features.voice.di

import com.cristo.scanf.features.voice.data.repository.SpeechRepositoryImpl
import com.cristo.scanf.features.voice.domain.repository.SpeechRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class VoiceModule {
    @Binds
    @Singleton
    abstract fun bindSpeechRepository(impl: SpeechRepositoryImpl): SpeechRepository
}
