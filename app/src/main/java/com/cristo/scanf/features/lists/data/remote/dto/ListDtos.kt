package com.cristo.scanf.features.lists.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ShoppingListDto(
    val id: Int,
    val name: String,
    val itemCount: Int = 0,
    val checkedCount: Int = 0,
)

@Serializable
data class ShoppingListsResponseDto(val data: List<ShoppingListDto> = emptyList())

@Serializable
data class ListItemProductDto(
    val id: Int,
    val barcode: String,
    val brand: String? = null,
    val imageUrl: String? = null,
    val nutriscore: String? = null,
)

@Serializable
data class ListItemDto(
    val id: Int,
    val name: String,
    val quantity: Int = 1,
    val isChecked: Boolean = false,
    val product: ListItemProductDto? = null,
)

@Serializable
data class ShoppingListDetailDto(
    val id: Int,
    val name: String,
    val itemCount: Int = 0,
    val checkedCount: Int = 0,
    val items: List<ListItemDto> = emptyList(),
)

@Serializable
data class ListNameRequestDto(val name: String)

/** Se envía barcode o name (uno de los dos). Los nulos no se serializan. */
@Serializable
data class AddItemRequestDto(
    val barcode: String? = null,
    val name: String? = null,
    val quantity: Int? = null,
)

@Serializable
data class UpdateItemRequestDto(
    val isChecked: Boolean? = null,
    val quantity: Int? = null,
)
