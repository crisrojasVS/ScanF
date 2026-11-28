package com.cristo.scanf.features.notifications.di

import com.cristo.scanf.features.notifications.data.remote.NotificationsApi
import com.cristo.scanf.features.notifications.data.repository.DeviceRepositoryImpl
import com.cristo.scanf.features.notifications.data.repository.NotificationsRepositoryImpl
import com.cristo.scanf.features.notifications.domain.repository.DeviceRepository
import com.cristo.scanf.features.notifications.domain.repository.NotificationsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsBindsModule {

    @Binds
    @Singleton
    abstract fun bindDeviceRepository(impl: DeviceRepositoryImpl): DeviceRepository

    @Binds
    @Singleton
    abstract fun bindNotificationsRepository(impl: NotificationsRepositoryImpl): NotificationsRepository
}

@Module
@InstallIn(SingletonComponent::class)
object NotificationsProvidesModule {

    @Provides
    @Singleton
    fun provideNotificationsApi(retrofit: Retrofit): NotificationsApi =
        retrofit.create(NotificationsApi::class.java)
}
