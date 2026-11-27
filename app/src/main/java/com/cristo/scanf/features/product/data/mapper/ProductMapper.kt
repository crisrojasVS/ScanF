package com.cristo.scanf.features.product.data.mapper

import com.cristo.scanf.features.product.data.remote.dto.ProductDto
import com.cristo.scanf.features.product.domain.model.NutriScore
import com.cristo.scanf.features.product.domain.model.Nutrition
import com.cristo.scanf.features.product.domain.model.Product

fun ProductDto.toDomain(): Product = Product(
    id = id,
    barcode = barcode,
    name = name,
    brand = brand,
    quantity = quantity,
    imageUrl = imageUrl,
    nutriScore = NutriScore.fromValue(nutriscore),
    novaGroup = novaGroup,
    nutrition = Nutrition(
        calories = nutrition?.calories100g,
        fat = nutrition?.fat100g,
        sugars = nutrition?.sugars100g,
        salt = nutrition?.salt100g,
        proteins = nutrition?.proteins100g,
    ),
    ingredients = ingredients,
)
