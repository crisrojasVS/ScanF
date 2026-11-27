package com.cristo.scanf.features.product.domain.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.product.domain.model.Product

interface ProductRepository {
    suspend fun getByBarcode(barcode: String): AppResult<Product>

    /** Registra el escaneo en el historial del usuario. */
    suspend fun registerScan(barcode: String): AppResult<Product>
}
