package com.cristo.scanf.features.history.data.mapper

import com.cristo.scanf.core.database.ScanEntity
import com.cristo.scanf.features.history.data.remote.dto.ScanItemDto
import com.cristo.scanf.features.history.domain.model.ScanItem
import com.cristo.scanf.features.product.domain.model.NutriScore
import java.time.Instant

fun ScanItemDto.toEntity(): ScanEntity = ScanEntity(
    id = id,
    productId = product.id,
    barcode = product.barcode,
    name = product.name,
    brand = product.brand,
    quantity = product.quantity,
    imageUrl = product.imageUrl,
    nutriscore = product.nutriscore,
    scannedAt = runCatching { Instant.parse(scannedAt).toEpochMilli() }.getOrDefault(0L),
    isFavorite = isFavorite,
)

fun ScanEntity.toDomain(): ScanItem = ScanItem(
    id = id,
    productId = productId,
    barcode = barcode,
    name = name,
    brand = brand,
    quantity = quantity,
    imageUrl = imageUrl,
    nutriScore = NutriScore.fromValue(nutriscore),
    scannedAt = scannedAt,
    isFavorite = isFavorite,
)
