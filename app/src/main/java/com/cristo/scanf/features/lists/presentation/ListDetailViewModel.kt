package com.cristo.scanf.features.lists.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.lists.domain.model.ListItem
import com.cristo.scanf.features.lists.domain.model.MAX_ITEM_QUANTITY
import com.cristo.scanf.features.lists.domain.model.MIN_ITEM_QUANTITY
import com.cristo.scanf.features.lists.domain.usecase.AddItemByNameUseCase
import com.cristo.scanf.features.lists.domain.usecase.ChangeItemQuantityUseCase
import com.cristo.scanf.features.lists.domain.usecase.ClearCheckedItemsUseCase
import com.cristo.scanf.features.lists.domain.usecase.GetListDetailUseCase
import com.cristo.scanf.features.lists.domain.usecase.RemoveItemUseCase
import com.cristo.scanf.features.lists.domain.usecase.RenameListUseCase
import com.cristo.scanf.features.lists.domain.usecase.SetItemCheckedUseCase
import com.cristo.scanf.features.lists.domain.usecase.AddSpokenItemsUseCase
import com.cristo.scanf.features.voice.domain.model.SpeechError
import com.cristo.scanf.features.voice.domain.model.SpeechEvent
import com.cristo.scanf.features.voice.domain.usecase.IsSpeechAvailableUseCase
import com.cristo.scanf.features.voice.domain.usecase.ListenToSpeechUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ListDialog { NONE, ADD_ITEM, RENAME }

data class ListDetailUiState(
    val name: String = "",
    val items: List<ListItem> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val message: String? = null,
    val dialog: ListDialog = ListDialog.NONE,
    val dialogText: String = "",
    val dialogError: String? = null,
    val isDialogBusy: Boolean = false,
    // Dictado por voz
    val isListening: Boolean = false,
    val heardText: String = "",
    val isAddingSpoken: Boolean = false,
) {
    val checkedCount: Int get() = items.count { it.isChecked }
}

@HiltViewModel
class ListDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getDetail: GetListDetailUseCase,
    private val renameList: RenameListUseCase,
    private val addItemByName: AddItemByNameUseCase,
    private val setChecked: SetItemCheckedUseCase,
    private val changeQuantity: ChangeItemQuantityUseCase,
    private val removeItem: RemoveItemUseCase,
    private val clearChecked: ClearCheckedItemsUseCase,
    private val listenToSpeech: ListenToSpeechUseCase,
    private val isSpeechAvailable: IsSpeechAvailableUseCase,
    private val addSpokenItems: AddSpokenItemsUseCase,
) : ViewModel() {

    val listId: Int = checkNotNull(savedStateHandle["listId"])

    private val _uiState = MutableStateFlow(ListDetailUiState())
    val uiState: StateFlow<ListDetailUiState> = _uiState.asStateFlow()

    /** Se llama cada vez que la pantalla es visible (también al volver del escáner). */
    fun refresh() {
        viewModelScope.launch {
            when (val result = getDetail(listId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        name = result.data.name,
                        items = result.data.items.ordered(),
                        isLoading = false,
                        errorMessage = null,
                    )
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

    // --- Artículos -----------------------------------------------------

    /** Marca/desmarca al instante y revierte si el servidor falla. */
    fun onToggle(item: ListItem) {
        val target = !item.isChecked
        replaceItem(item.copy(isChecked = target))
        viewModelScope.launch {
            when (val result = setChecked(listId, item.id, target)) {
                is AppResult.Success -> replaceItem(result.data)
                is AppResult.Failure -> {
                    replaceItem(item)
                    _uiState.update { it.copy(message = result.error.toMessage()) }
                }
            }
        }
    }

    fun onQuantityChange(item: ListItem, delta: Int) {
        val target = (item.quantity + delta).coerceIn(MIN_ITEM_QUANTITY, MAX_ITEM_QUANTITY)
        if (target == item.quantity) return
        viewModelScope.launch {
            when (val result = changeQuantity(listId, item.id, target)) {
                is AppResult.Success -> replaceItem(result.data)
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    fun onRemove(item: ListItem) {
        viewModelScope.launch {
            when (val result = removeItem(listId, item.id)) {
                is AppResult.Success -> _uiState.update { s ->
                    s.copy(items = s.items.filterNot { it.id == item.id })
                }
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    fun onClearChecked() {
        viewModelScope.launch {
            when (val result = clearChecked(listId)) {
                is AppResult.Success -> _uiState.update { s ->
                    s.copy(items = s.items.filterNot { it.isChecked })
                }
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    // --- Diálogos (agregar a mano / renombrar) --------------------------

    fun onAddManualClick() = _uiState.update { it.copy(dialog = ListDialog.ADD_ITEM, dialogText = "", dialogError = null) }

    fun onRenameClick() =
        _uiState.update { it.copy(dialog = ListDialog.RENAME, dialogText = it.name, dialogError = null) }

    fun onDialogDismiss() = _uiState.update { it.copy(dialog = ListDialog.NONE, dialogError = null) }

    fun onDialogTextChange(value: String) = _uiState.update { it.copy(dialogText = value.take(MAX_TEXT), dialogError = null) }

    fun onDialogConfirm() {
        val state = _uiState.value
        val text = state.dialogText.trim()
        if (text.isEmpty()) {
            _uiState.update { it.copy(dialogError = "No puede estar vacío") }
            return
        }
        _uiState.update { it.copy(isDialogBusy = true) }
        viewModelScope.launch {
            when (state.dialog) {
                ListDialog.ADD_ITEM -> when (val result = addItemByName(listId, text)) {
                    is AppResult.Success -> _uiState.update {
                        it.copy(
                            items = (it.items.filterNot { i -> i.id == result.data.id } + result.data).ordered(),
                            dialog = ListDialog.NONE,
                            isDialogBusy = false,
                        )
                    }
                    is AppResult.Failure -> _uiState.update {
                        it.copy(isDialogBusy = false, dialogError = result.error.toMessage())
                    }
                }
                ListDialog.RENAME -> when (val result = renameList(listId, text)) {
                    is AppResult.Success -> _uiState.update {
                        it.copy(name = result.data.name, dialog = ListDialog.NONE, isDialogBusy = false)
                    }
                    is AppResult.Failure -> _uiState.update {
                        it.copy(isDialogBusy = false, dialogError = result.error.toMessage())
                    }
                }
                ListDialog.NONE -> _uiState.update { it.copy(isDialogBusy = false) }
            }
        }
    }

    // --- Dictado por voz (micrófono) ------------------------------------

    private var voiceJob: Job? = null

    /** Abre el micrófono. La pantalla ya verificó el permiso RECORD_AUDIO. */
    fun onVoiceStart() {
        if (voiceJob?.isActive == true || _uiState.value.isAddingSpoken) return
        if (!isSpeechAvailable()) {
            _uiState.update { it.copy(message = SpeechError.UNAVAILABLE.message) }
            return
        }
        _uiState.update { it.copy(isListening = true, heardText = "") }
        voiceJob = viewModelScope.launch {
            try {
                listenToSpeech().collect { event ->
                    when (event) {
                        SpeechEvent.Listening -> Unit
                        is SpeechEvent.Partial -> _uiState.update { it.copy(heardText = event.text) }
                        is SpeechEvent.Final -> {
                            _uiState.update { it.copy(isListening = false, heardText = event.text, isAddingSpoken = true) }
                            addHeardItems(event.text)
                        }
                        is SpeechEvent.Error -> _uiState.update {
                            it.copy(isListening = false, message = event.reason.message)
                        }
                    }
                }
            } finally {
                _uiState.update { it.copy(isListening = false) }
            }
        }
    }

    /** Cancelar el dictado o salir de la pantalla: apaga el micrófono. */
    fun onVoiceStop() {
        voiceJob?.cancel()
        voiceJob = null
        _uiState.update { it.copy(isListening = false) }
    }

    fun onVoicePermissionDenied() =
        _uiState.update { it.copy(message = "Sin permiso del micrófono no se puede dictar") }

    private suspend fun addHeardItems(text: String) {
        when (val result = addSpokenItems(listId, text)) {
            is AppResult.Success -> {
                val added = result.data
                _uiState.update {
                    it.copy(
                        items = (it.items.filterNot { i -> added.any { a -> a.id == i.id } } + added).ordered(),
                        isAddingSpoken = false,
                        message = if (added.size == 1) "Agregado: ${added.first().name}" else "Se agregaron ${added.size} artículos",
                    )
                }
            }
            is AppResult.Failure -> _uiState.update {
                it.copy(isAddingSpoken = false, message = result.error.toMessage())
            }
        }
    }

    override fun onCleared() {
        voiceJob?.cancel()
        super.onCleared()
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private fun replaceItem(updated: ListItem) {
        _uiState.update { s ->
            s.copy(items = s.items.map { if (it.id == updated.id) updated else it }.ordered())
        }
    }

    /** Pendientes primero, comprados al final. sortedBy es estable: respeta el orden del servidor. */
    private fun List<ListItem>.ordered(): List<ListItem> = sortedBy { it.isChecked }

    private companion object {
        const val MAX_TEXT = 200
    }
}
