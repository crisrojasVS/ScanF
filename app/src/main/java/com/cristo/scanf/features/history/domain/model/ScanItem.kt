package com.cristo.scanf.features.history.domain.model

import com.cristo.scanf.features.product.domain.model.NutriScore

data class ScanItem(
    val id: Int,
    val productId: Int,
    val barcode: String,
    val name: String,
    val brand: String?,
    val quantity: String?,
    val imageUrl: String?,
    val nutriScore: NutriScore?,
    /** Instante del escaneo en milisegundos (epoch). */
    val scannedAt: Long,
    val isFavorite: Boolean,
) {
    val subtitle: String
        get() = listOfNotNull(brand?.takeIf { it.isNotBlank() }, quantity?.takeIf { it.isNotBlank() })
            .joinToString(" · ")
}

data class ScanSummary(
    val totalScans: Int = 0,
    val totalFavorites: Int = 0,
)
