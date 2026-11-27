package com.cristo.scanf.features.product.di

import com.cristo.scanf.features.product.data.remote.ProductApi
import com.cristo.scanf.features.product.data.repository.ProductRepositoryImpl
import com.cristo.scanf.features.product.domain.repository.ProductRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class ProductBindsModule {

    @Binds
    @Singleton
    abstract fun bindProductRepository(impl: ProductRepositoryImpl): ProductRepository
}

@Module
@InstallIn(SingletonComponent::class)
object ProductProvidesModule {

    @Provides
    @Singleton
    fun provideProductApi(retrofit: Retrofit): ProductApi = retrofit.create(ProductApi::class.java)
}
