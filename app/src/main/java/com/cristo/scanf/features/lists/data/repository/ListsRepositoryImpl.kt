package com.cristo.scanf.features.lists.data.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.features.lists.data.mapper.toDomain
import com.cristo.scanf.features.lists.data.remote.ListsApi
import com.cristo.scanf.features.lists.data.remote.dto.AddItemRequestDto
import com.cristo.scanf.features.lists.data.remote.dto.ListNameRequestDto
import com.cristo.scanf.features.lists.data.remote.dto.UpdateItemRequestDto
import com.cristo.scanf.features.lists.domain.model.ListItem
import com.cristo.scanf.features.lists.domain.model.ShoppingList
import com.cristo.scanf.features.lists.domain.model.ShoppingListDetail
import com.cristo.scanf.features.lists.domain.repository.ListsRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ListsRepositoryImpl @Inject constructor(
    private val api: ListsApi,
) : ListsRepository {

    override suspend fun getLists(): AppResult<List<ShoppingList>> =
        safeApiCall { api.getLists() }.map { response -> response.data.map { it.toDomain() } }

    override suspend fun createList(name: String): AppResult<ShoppingList> =
        safeApiCall { api.createList(ListNameRequestDto(name)) }.map { it.toDomain() }

    override suspend fun getList(id: Int): AppResult<ShoppingListDetail> =
        safeApiCall { api.getList(id) }.map { it.toDomain() }

    override suspend fun renameList(id: Int, name: String): AppResult<ShoppingList> =
        safeApiCall { api.renameList(id, ListNameRequestDto(name)) }.map { it.toDomain() }

    override suspend fun deleteList(id: Int): AppResult<Unit> =
        safeApiCall { api.deleteList(id) }

    override suspend fun addItemByBarcode(listId: Int, barcode: String): AppResult<ListItem> =
        safeApiCall { api.addItem(listId, AddItemRequestDto(barcode = barcode)) }.map { it.toDomain() }

    override suspend fun addItemByName(listId: Int, name: String): AppResult<ListItem> =
        safeApiCall { api.addItem(listId, AddItemRequestDto(name = name)) }.map { it.toDomain() }

    override suspend fun setChecked(listId: Int, itemId: Int, checked: Boolean): AppResult<ListItem> =
        safeApiCall { api.updateItem(listId, itemId, UpdateItemRequestDto(isChecked = checked)) }
            .map { it.toDomain() }

    override suspend fun setQuantity(listId: Int, itemId: Int, quantity: Int): AppResult<ListItem> =
        safeApiCall { api.updateItem(listId, itemId, UpdateItemRequestDto(quantity = quantity)) }
            .map { it.toDomain() }

    override suspend fun removeItem(listId: Int, itemId: Int): AppResult<Unit> =
        safeApiCall { api.removeItem(listId, itemId) }

    override suspend fun clearChecked(listId: Int): AppResult<Unit> =
        safeApiCall { api.clearChecked(listId, checked = true) }
}
