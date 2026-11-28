package com.cristo.scanf.features.lists.di

import com.cristo.scanf.features.lists.data.remote.ListsApi
import com.cristo.scanf.features.lists.data.repository.ListsRepositoryImpl
import com.cristo.scanf.features.lists.domain.repository.ListsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class ListsBindsModule {

    @Binds
    @Singleton
    abstract fun bindListsRepository(impl: ListsRepositoryImpl): ListsRepository
}

@Module
@InstallIn(SingletonComponent::class)
object ListsProvidesModule {

    @Provides
    @Singleton
    fun provideListsApi(retrofit: Retrofit): ListsApi = retrofit.create(ListsApi::class.java)
}
