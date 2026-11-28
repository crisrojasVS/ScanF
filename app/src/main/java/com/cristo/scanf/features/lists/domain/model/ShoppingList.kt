package com.cristo.scanf.features.lists.domain.model

import com.cristo.scanf.features.product.domain.model.NutriScore

data class ShoppingList(
    val id: Int,
    val name: String,
    val itemCount: Int,
    val checkedCount: Int,
) {
    val progress: Float
        get() = if (itemCount == 0) 0f else checkedCount.toFloat() / itemCount
}

data class ListItem(
    val id: Int,
    val name: String,
    val quantity: Int,
    val isChecked: Boolean,
    val barcode: String?,
    val brand: String?,
    val imageUrl: String?,
    val nutriScore: NutriScore?,
)

data class ShoppingListDetail(
    val id: Int,
    val name: String,
    val items: List<ListItem>,
) {
    val checkedCount: Int get() = items.count { it.isChecked }
}

const val MIN_ITEM_QUANTITY = 1
const val MAX_ITEM_QUANTITY = 99
