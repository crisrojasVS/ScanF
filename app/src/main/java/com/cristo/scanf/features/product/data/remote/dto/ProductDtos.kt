package com.cristo.scanf.features.product.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class NutritionDto(
    val calories100g: Double? = null,
    val fat100g: Double? = null,
    val sugars100g: Double? = null,
    val salt100g: Double? = null,
    val proteins100g: Double? = null,
)

@Serializable
data class ProductDto(
    val id: Int,
    val barcode: String,
    val name: String,
    val brand: String? = null,
    val quantity: String? = null,
    val imageUrl: String? = null,
    val nutriscore: String? = null,
    val novaGroup: Int? = null,
    val nutrition: NutritionDto? = null,
    val ingredients: String? = null,
)

@Serializable
data class ScanRequestDto(val barcode: String)

@Serializable
data class ScanResponseDto(
    val id: Int,
    val scannedAt: String,
    val isFavorite: Boolean = false,
    val product: ProductDto,
)
