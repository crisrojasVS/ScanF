package com.cristo.scanf.features.lists.domain.usecase

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.Validators
import com.cristo.scanf.features.lists.domain.model.ListItem
import com.cristo.scanf.features.lists.domain.model.MAX_ITEM_QUANTITY
import com.cristo.scanf.features.lists.domain.model.MIN_ITEM_QUANTITY
import com.cristo.scanf.features.lists.domain.model.ShoppingList
import com.cristo.scanf.features.lists.domain.model.ShoppingListDetail
import com.cristo.scanf.features.lists.domain.repository.ListsRepository
import com.cristo.scanf.features.voice.domain.usecase.SpokenItemsParser
import javax.inject.Inject

class GetListsUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(): AppResult<List<ShoppingList>> = repository.getLists()
}

class CreateListUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(name: String): AppResult<ShoppingList> = repository.createList(name.trim())
}

class GetListDetailUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(id: Int): AppResult<ShoppingListDetail> = repository.getList(id)
}

class RenameListUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(id: Int, name: String): AppResult<ShoppingList> =
        repository.renameList(id, name.trim())
}

class DeleteListUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(id: Int): AppResult<Unit> = repository.deleteList(id)
}

/** Agrega un producto leído con la cámara (o escrito a mano) a la lista. */
class AddItemByBarcodeUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(listId: Int, barcode: String): AppResult<ListItem> {
        val code = barcode.trim()
        if (!Validators.isValidBarcode(code)) {
            return AppResult.Failure(AppError.Server(400, "Código de barras no válido"))
        }
        return repository.addItemByBarcode(listId, code)
    }
}

class AddItemByNameUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(listId: Int, name: String): AppResult<ListItem> =
        repository.addItemByName(listId, name.trim())
}

class SetItemCheckedUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(listId: Int, itemId: Int, checked: Boolean): AppResult<ListItem> =
        repository.setChecked(listId, itemId, checked)
}

class ChangeItemQuantityUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(listId: Int, itemId: Int, quantity: Int): AppResult<ListItem> =
        repository.setQuantity(listId, itemId, quantity.coerceIn(MIN_ITEM_QUANTITY, MAX_ITEM_QUANTITY))
}

class RemoveItemUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(listId: Int, itemId: Int): AppResult<Unit> =
        repository.removeItem(listId, itemId)
}

class ClearCheckedItemsUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(listId: Int): AppResult<Unit> = repository.clearChecked(listId)
}

/** Agrega a la lista cada artículo de una frase dictada. Devuelve los agregados. */
class AddSpokenItemsUseCase @Inject constructor(private val repository: ListsRepository) {
    suspend operator fun invoke(listId: Int, spoken: String): AppResult<List<ListItem>> {
        val names = SpokenItemsParser.parse(spoken)
        if (names.isEmpty()) {
            return AppResult.Failure(AppError.Server(400, "No entendí qué agregar. Di por ejemplo: leche, pan y huevos"))
        }
        val added = mutableListOf<ListItem>()
        var firstFailure: AppResult.Failure? = null
        for (name in names) {
            when (val result = repository.addItemByName(listId, name)) {
                is AppResult.Success -> added += result.data
                is AppResult.Failure -> if (firstFailure == null) firstFailure = result
            }
        }
        // Si al menos uno se agregó es un éxito parcial; solo falla si no entró ninguno.
        return if (added.isEmpty() && firstFailure != null) firstFailure else AppResult.Success(added)
    }
}
