package com.cristo.scanf.features.favorites.di

import com.cristo.scanf.features.favorites.data.remote.FavoritesApi
import com.cristo.scanf.features.favorites.data.repository.FavoritesRepositoryImpl
import com.cristo.scanf.features.favorites.domain.repository.FavoritesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class FavoritesBindsModule {

    @Binds
    @Singleton
    abstract fun bindFavoritesRepository(impl: FavoritesRepositoryImpl): FavoritesRepository
}

@Module
@InstallIn(SingletonComponent::class)
object FavoritesProvidesModule {

    @Provides
    @Singleton
    fun provideFavoritesApi(retrofit: Retrofit): FavoritesApi = retrofit.create(FavoritesApi::class.java)
}
