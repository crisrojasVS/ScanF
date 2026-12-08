package com.cristo.scanf.features.security.di

import com.cristo.scanf.features.security.data.repository.AppLockImpl
import com.cristo.scanf.features.security.data.repository.BiometricRepositoryImpl
import com.cristo.scanf.features.security.domain.repository.AppLock
import com.cristo.scanf.features.security.domain.repository.BiometricRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {
    @Binds
    @Singleton
    abstract fun bindBiometricRepository(impl: BiometricRepositoryImpl): BiometricRepository

    @Binds
    @Singleton
    abstract fun bindAppLock(impl: AppLockImpl): AppLock
}
