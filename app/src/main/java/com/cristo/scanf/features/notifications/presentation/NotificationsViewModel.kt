package com.cristo.scanf.features.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.notifications.domain.model.AppNotification
import com.cristo.scanf.features.notifications.domain.usecase.DeleteNotificationUseCase
import com.cristo.scanf.features.notifications.domain.usecase.GetNotificationsUseCase
import com.cristo.scanf.features.notifications.domain.usecase.MarkNotificationReadUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val items: List<AppNotification> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val message: String? = null,
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val getNotifications: GetNotificationsUseCase,
    private val markRead: MarkNotificationReadUseCase,
    private val deleteNotification: DeleteNotificationUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            when (val result = getNotifications()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(items = result.data, isLoading = false, errorMessage = null)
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

    /** Marca como leída (si no lo estaba) y devuelve la notificación para que la UI navegue. */
    fun onOpen(item: AppNotification) {
        if (item.isRead) return
        _uiState.update { s -> s.copy(items = s.items.map { if (it.id == item.id) it.copy(isRead = true) else it }) }
        viewModelScope.launch { markRead(item.id) }
    }

    fun onDelete(item: AppNotification) {
        viewModelScope.launch {
            when (val result = deleteNotification(item.id)) {
                is AppResult.Success -> _uiState.update { s -> s.copy(items = s.items.filterNot { it.id == item.id }) }
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
