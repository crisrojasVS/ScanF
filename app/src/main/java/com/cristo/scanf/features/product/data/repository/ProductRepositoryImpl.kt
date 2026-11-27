package com.cristo.scanf.features.product.data.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.features.product.data.mapper.toDomain
import com.cristo.scanf.features.product.data.remote.ProductApi
import com.cristo.scanf.features.product.data.remote.dto.ScanRequestDto
import com.cristo.scanf.features.product.domain.model.Product
import com.cristo.scanf.features.product.domain.repository.ProductRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val api: ProductApi,
) : ProductRepository {

    override suspend fun getByBarcode(barcode: String): AppResult<Product> =
        safeApiCall { api.getByBarcode(barcode) }.map { it.toDomain() }

    override suspend fun registerScan(barcode: String): AppResult<Product> =
        safeApiCall { api.registerScan(ScanRequestDto(barcode)) }.map { it.product.toDomain() }
}
