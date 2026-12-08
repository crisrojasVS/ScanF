package com.cristo.scanf.core.di

import com.cristo.scanf.core.preferences.AppPreferences
import com.cristo.scanf.core.preferences.DataStoreAppPreferences
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesModule {

    @Binds
    @Singleton
    abstract fun bindAppPreferences(impl: DataStoreAppPreferences): AppPreferences
}
