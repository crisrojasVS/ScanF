package com.cristo.scanf.core.di

import android.content.Context
import androidx.room.Room
import com.cristo.scanf.core.database.AppDatabase
import com.cristo.scanf.core.database.RoomSessionDataCleaner
import com.cristo.scanf.core.database.ScanDao
import com.cristo.scanf.core.session.SessionDataCleaner
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseBindsModule {

    @Binds
    @Singleton
    abstract fun bindSessionDataCleaner(impl: RoomSessionDataCleaner): SessionDataCleaner
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseProvidesModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "scanf.db").build()

    @Provides
    fun provideScanDao(database: AppDatabase): ScanDao = database.scanDao()
}
