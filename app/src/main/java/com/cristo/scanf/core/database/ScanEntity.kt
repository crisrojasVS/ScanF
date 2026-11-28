package com.cristo.scanf.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Caché local del historial de escaneos (producto desnormalizado en cada fila). */
@Entity(tableName = "scan_history")
data class ScanEntity(
    @PrimaryKey val id: Int,
    val productId: Int,
    val barcode: String,
    val name: String,
    val brand: String?,
    val quantity: String?,
    val imageUrl: String?,
    val nutriscore: String?,
    val scannedAt: Long,
    val isFavorite: Boolean,
)
