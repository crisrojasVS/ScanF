package com.cristo.scanf.features.product.domain.usecase

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.Validators
import com.cristo.scanf.features.product.domain.model.Product
import com.cristo.scanf.features.product.domain.repository.ProductRepository
import javax.inject.Inject

/** Registra un escaneo (cámara o captura manual). Valida el código antes de llamar a la API. */
class ScanProductUseCase @Inject constructor(
    private val repository: ProductRepository,
) {
    suspend operator fun invoke(barcode: String): AppResult<Product> {
        val code = barcode.trim()
        if (!Validators.isValidBarcode(code)) {
            return AppResult.Failure(AppError.Server(400, "Código de barras no válido"))
        }
        return repository.registerScan(code)
    }
}

/** Consulta un producto sin tocar el historial (para la ficha). */
class GetProductByBarcodeUseCase @Inject constructor(
    private val repository: ProductRepository,
) {
    suspend operator fun invoke(barcode: String): AppResult<Product> = repository.getByBarcode(barcode)
}
