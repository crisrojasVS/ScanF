package com.cristo.scanf.features.reports.di

import com.cristo.scanf.features.reports.data.remote.ReportsApi
import com.cristo.scanf.features.reports.data.repository.ReportsRepositoryImpl
import com.cristo.scanf.features.reports.domain.repository.ReportsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class ReportsBindsModule {

    @Binds
    @Singleton
    abstract fun bindReportsRepository(impl: ReportsRepositoryImpl): ReportsRepository
}

@Module
@InstallIn(SingletonComponent::class)
object ReportsProvidesModule {

    @Provides
    @Singleton
    fun provideReportsApi(retrofit: Retrofit): ReportsApi = retrofit.create(ReportsApi::class.java)
}
