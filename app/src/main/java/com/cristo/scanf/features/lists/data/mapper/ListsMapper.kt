package com.cristo.scanf.features.lists.data.mapper

import com.cristo.scanf.features.lists.data.remote.dto.ListItemDto
import com.cristo.scanf.features.lists.data.remote.dto.ShoppingListDetailDto
import com.cristo.scanf.features.lists.data.remote.dto.ShoppingListDto
import com.cristo.scanf.features.lists.domain.model.ListItem
import com.cristo.scanf.features.lists.domain.model.ShoppingList
import com.cristo.scanf.features.lists.domain.model.ShoppingListDetail
import com.cristo.scanf.features.product.domain.model.NutriScore

fun ShoppingListDto.toDomain() = ShoppingList(
    id = id,
    name = name,
    itemCount = itemCount,
    checkedCount = checkedCount,
)

fun ListItemDto.toDomain() = ListItem(
    id = id,
    name = name,
    quantity = quantity,
    isChecked = isChecked,
    barcode = product?.barcode,
    brand = product?.brand,
    imageUrl = product?.imageUrl,
    nutriScore = NutriScore.fromValue(product?.nutriscore),
)

fun ShoppingListDetailDto.toDomain() = ShoppingListDetail(
    id = id,
    name = name,
    items = items.map { it.toDomain() },
)
