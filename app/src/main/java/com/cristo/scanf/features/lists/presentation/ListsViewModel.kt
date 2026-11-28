package com.cristo.scanf.features.lists.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.lists.domain.model.ShoppingList
import com.cristo.scanf.features.lists.domain.usecase.CreateListUseCase
import com.cristo.scanf.features.lists.domain.usecase.DeleteListUseCase
import com.cristo.scanf.features.lists.domain.usecase.GetListsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ListsUiState(
    val lists: List<ShoppingList> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val message: String? = null,
    val showCreateDialog: Boolean = false,
    val newName: String = "",
    val newNameError: String? = null,
    val isCreating: Boolean = false,
    val deleteTarget: ShoppingList? = null,
)

@HiltViewModel
class ListsViewModel @Inject constructor(
    private val getLists: GetListsUseCase,
    private val createList: CreateListUseCase,
    private val deleteList: DeleteListUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ListsUiState())
    val uiState: StateFlow<ListsUiState> = _uiState.asStateFlow()

    /** Se llama cada vez que la pantalla vuelve a verse (p. ej. tras editar una lista). */
    fun refresh() {
        viewModelScope.launch {
            when (val result = getLists()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(lists = result.data, isLoading = false, errorMessage = null)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }

    fun retry() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        refresh()
    }

    // --- Crear ---------------------------------------------------------

    fun onCreateClick() = _uiState.update { it.copy(showCreateDialog = true, newName = "", newNameError = null) }

    fun onCreateDismiss() = _uiState.update { it.copy(showCreateDialog = false) }

    fun onNewNameChange(value: String) = _uiState.update { it.copy(newName = value.take(MAX_NAME), newNameError = null) }

    fun onCreateConfirm() {
        val name = _uiState.value.newName.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(newNameError = "Escribe un nombre") }
            return
        }
        _uiState.update { it.copy(isCreating = true) }
        viewModelScope.launch {
            when (val result = createList(name)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isCreating = false,
                            showCreateDialog = false,
                            lists = listOf(result.data) + it.lists,
                        )
                    }
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isCreating = false, newNameError = result.error.toMessage())
                }
            }
        }
    }

    // --- Eliminar ------------------------------------------------------

    fun onDeleteRequest(list: ShoppingList) = _uiState.update { it.copy(deleteTarget = list) }

    fun onDeleteDismiss() = _uiState.update { it.copy(deleteTarget = null) }

    fun onDeleteConfirm() {
        val target = _uiState.value.deleteTarget ?: return
        _uiState.update { it.copy(deleteTarget = null) }
        viewModelScope.launch {
            when (val result = deleteList(target.id)) {
                is AppResult.Success -> _uiState.update { s ->
                    s.copy(lists = s.lists.filterNot { it.id == target.id })
                }
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private companion object {
        const val MAX_NAME = 100
    }
}
