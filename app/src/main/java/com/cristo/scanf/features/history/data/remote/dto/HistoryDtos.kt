package com.cristo.scanf.features.history.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class HistoryProductDto(
    val id: Int,
    val barcode: String,
    val name: String,
    val brand: String? = null,
    val quantity: String? = null,
    val imageUrl: String? = null,
    val nutriscore: String? = null,
)

@Serializable
data class ScanItemDto(
    val id: Int,
    val scannedAt: String,
    val isFavorite: Boolean = false,
    val product: HistoryProductDto,
)

@Serializable
data class ScansPageDto(
    val data: List<ScanItemDto> = emptyList(),
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
)
