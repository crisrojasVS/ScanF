package com.cristo.scanf.features.contact.di

import com.cristo.scanf.features.contact.data.remote.ContactApi
import com.cristo.scanf.features.contact.data.repository.ContactRepositoryImpl
import com.cristo.scanf.features.contact.domain.repository.ContactRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class ContactBindsModule {

    @Binds
    @Singleton
    abstract fun bindContactRepository(impl: ContactRepositoryImpl): ContactRepository
}

@Module
@InstallIn(SingletonComponent::class)
object ContactProvidesModule {

    @Provides
    @Singleton
    fun provideContactApi(retrofit: Retrofit): ContactApi = retrofit.create(ContactApi::class.java)
}
