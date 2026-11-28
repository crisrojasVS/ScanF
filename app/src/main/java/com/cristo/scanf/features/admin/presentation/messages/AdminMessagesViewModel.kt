package com.cristo.scanf.features.admin.presentation.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.admin.domain.model.AdminMessage
import com.cristo.scanf.features.admin.domain.model.MessageStatus
import com.cristo.scanf.features.admin.domain.usecase.AnswerMessageUseCase
import com.cristo.scanf.features.admin.domain.usecase.DeleteMessageUseCase
import com.cristo.scanf.features.admin.domain.usecase.GetAdminMessagesUseCase
import com.cristo.scanf.features.admin.domain.usecase.MarkMessageReadUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminMessagesUiState(
    val filter: MessageStatus = MessageStatus.NEW,
    val messages: List<AdminMessage> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val message: String? = null,
    val selected: AdminMessage? = null,
    val response: String = "",
    val formError: String? = null,
    val isSubmitting: Boolean = false,
)

@HiltViewModel
class AdminMessagesViewModel @Inject constructor(
    private val getMessages: GetAdminMessagesUseCase,
    private val markRead: MarkMessageReadUseCase,
    private val answerMessage: AnswerMessageUseCase,
    private val deleteMessage: DeleteMessageUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminMessagesUiState())
    val uiState: StateFlow<AdminMessagesUiState> = _uiState.asStateFlow()

    fun refresh() {
        val filter = _uiState.value.filter
        viewModelScope.launch {
            when (val result = getMessages(filter)) {
                is AppResult.Success -> _uiState.update {
                    if (it.filter != filter) it else it.copy(messages = result.data, isLoading = false, errorMessage = null)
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

    fun onFilterChange(status: MessageStatus) {
        _uiState.update { it.copy(filter = status, isLoading = true, messages = emptyList(), errorMessage = null) }
        refresh()
    }

    /** Al abrir un mensaje nuevo se marca como leído. */
    fun onSelect(item: AdminMessage) {
        _uiState.update { it.copy(selected = item, response = item.adminResponse.orEmpty(), formError = null) }
        if (item.status == MessageStatus.NEW) {
            viewModelScope.launch {
                (markRead(item.id) as? AppResult.Success)?.let { ok ->
                    _uiState.update { s ->
                        // Sale de "Nuevos" porque ya no tiene ese estado.
                        s.copy(
                            messages = if (s.filter == MessageStatus.NEW) s.messages.filterNot { it.id == item.id } else s.messages,
                            selected = if (s.selected?.id == item.id) ok.data else s.selected,
                        )
                    }
                }
            }
        }
    }

    fun onClose() {
        if (_uiState.value.isSubmitting) return
        _uiState.update { it.copy(selected = null, formError = null) }
    }

    fun onResponseChange(v: String) = _uiState.update { it.copy(response = v.take(1000), formError = null) }

    fun onAnswer() {
        val s = _uiState.value
        val item = s.selected ?: return
        if (s.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, formError = null) }
        viewModelScope.launch {
            when (val result = answerMessage(item.id, s.response)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        selected = null,
                        messages = it.messages.filterNot { m -> m.id == item.id },
                        message = "Respuesta guardada",
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSubmitting = false, formError = result.error.toMessage())
                }
            }
        }
    }

    fun onDelete() {
        val item = _uiState.value.selected ?: return
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            when (val result = deleteMessage(item.id)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isSubmitting = false, selected = null, messages = it.messages.filterNot { m -> m.id == item.id })
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSubmitting = false, formError = result.error.toMessage())
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
