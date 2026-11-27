package com.cristo.scanf.features.scanner.di

import com.cristo.scanf.features.scanner.data.repository.HapticRepositoryImpl
import com.cristo.scanf.features.scanner.data.repository.ScannerRepositoryImpl
import com.cristo.scanf.features.scanner.data.repository.TorchRepositoryImpl
import com.cristo.scanf.features.scanner.domain.repository.HapticRepository
import com.cristo.scanf.features.scanner.domain.repository.ScannerRepository
import com.cristo.scanf.features.scanner.domain.repository.TorchRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ScannerModule {

    @Binds
    @Singleton
    abstract fun bindScannerRepository(impl: ScannerRepositoryImpl): ScannerRepository

    @Binds
    @Singleton
    abstract fun bindTorchRepository(impl: TorchRepositoryImpl): TorchRepository

    @Binds
    @Singleton
    abstract fun bindHapticRepository(impl: HapticRepositoryImpl): HapticRepository
}
