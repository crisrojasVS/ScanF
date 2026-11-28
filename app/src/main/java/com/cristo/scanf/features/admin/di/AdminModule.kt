package com.cristo.scanf.features.admin.di

import com.cristo.scanf.features.admin.data.remote.AdminApi
import com.cristo.scanf.features.admin.data.repository.AdminDashboardRepositoryImpl
import com.cristo.scanf.features.admin.data.repository.AdminMessagesRepositoryImpl
import com.cristo.scanf.features.admin.data.repository.AdminProductsRepositoryImpl
import com.cristo.scanf.features.admin.data.repository.AdminReportsRepositoryImpl
import com.cristo.scanf.features.admin.data.repository.AdminUsersRepositoryImpl
import com.cristo.scanf.features.admin.domain.repository.AdminDashboardRepository
import com.cristo.scanf.features.admin.domain.repository.AdminMessagesRepository
import com.cristo.scanf.features.admin.domain.repository.AdminProductsRepository
import com.cristo.scanf.features.admin.domain.repository.AdminReportsRepository
import com.cristo.scanf.features.admin.domain.repository.AdminUsersRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class AdminBindsModule {

    @Binds @Singleton
    abstract fun bindDashboard(impl: AdminDashboardRepositoryImpl): AdminDashboardRepository

    @Binds @Singleton
    abstract fun bindUsers(impl: AdminUsersRepositoryImpl): AdminUsersRepository

    @Binds @Singleton
    abstract fun bindProducts(impl: AdminProductsRepositoryImpl): AdminProductsRepository

    @Binds @Singleton
    abstract fun bindReports(impl: AdminReportsRepositoryImpl): AdminReportsRepository

    @Binds @Singleton
    abstract fun bindMessages(impl: AdminMessagesRepositoryImpl): AdminMessagesRepository
}

@Module
@InstallIn(SingletonComponent::class)
object AdminProvidesModule {

    @Provides
    @Singleton
    fun provideAdminApi(retrofit: Retrofit): AdminApi = retrofit.create(AdminApi::class.java)
}
