package com.cristo.scanf.features.security.data.repository

import com.cristo.scanf.features.security.data.datasource.BiometricDataSource
import com.cristo.scanf.features.security.domain.model.BiometricAvailability
import com.cristo.scanf.features.security.domain.model.BiometricResult
import com.cristo.scanf.features.security.domain.repository.BiometricRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BiometricRepositoryImpl @Inject constructor(
    private val dataSource: BiometricDataSource,
) : BiometricRepository {
    override fun availability(): BiometricAvailability = dataSource.availability()

    override suspend fun authenticate(title: String, subtitle: String): BiometricResult =
        dataSource.authenticate(title, subtitle)
}
