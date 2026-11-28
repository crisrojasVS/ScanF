package com.cristo.scanf.features.lists.domain.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.lists.domain.model.ListItem
import com.cristo.scanf.features.lists.domain.model.ShoppingList
import com.cristo.scanf.features.lists.domain.model.ShoppingListDetail

interface ListsRepository {
    suspend fun getLists(): AppResult<List<ShoppingList>>
    suspend fun createList(name: String): AppResult<ShoppingList>
    suspend fun getList(id: Int): AppResult<ShoppingListDetail>
    suspend fun renameList(id: Int, name: String): AppResult<ShoppingList>
    suspend fun deleteList(id: Int): AppResult<Unit>

    suspend fun addItemByBarcode(listId: Int, barcode: String): AppResult<ListItem>
    suspend fun addItemByName(listId: Int, name: String): AppResult<ListItem>
    suspend fun setChecked(listId: Int, itemId: Int, checked: Boolean): AppResult<ListItem>
    suspend fun setQuantity(listId: Int, itemId: Int, quantity: Int): AppResult<ListItem>
    suspend fun removeItem(listId: Int, itemId: Int): AppResult<Unit>
    suspend fun clearChecked(listId: Int): AppResult<Unit>
}
