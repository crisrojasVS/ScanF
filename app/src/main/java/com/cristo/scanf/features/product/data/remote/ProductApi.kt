package com.cristo.scanf.features.product.data.remote

import com.cristo.scanf.features.product.data.remote.dto.ProductDto
import com.cristo.scanf.features.product.data.remote.dto.ScanRequestDto
import com.cristo.scanf.features.product.data.remote.dto.ScanResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ProductApi {

    /** Consulta un producto sin registrar historial. */
    @GET("products/barcode/{barcode}")
    suspend fun getByBarcode(@Path("barcode") barcode: String): ProductDto

    /** Registra un escaneo en el historial del usuario y devuelve el producto. */
    @POST("scans")
    suspend fun registerScan(@Body body: ScanRequestDto): ScanResponseDto
}
