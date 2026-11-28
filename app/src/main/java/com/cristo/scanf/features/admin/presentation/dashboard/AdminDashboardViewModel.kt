package com.cristo.scanf.features.admin.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.admin.domain.model.AdminStats
import com.cristo.scanf.features.admin.domain.usecase.GetAdminStatsUseCase
import com.cristo.scanf.features.admin.domain.usecase.SendAlertUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDashboardUiState(
    val stats: AdminStats? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val message: String? = null,
    // Diálogo de alerta push
    val showAlertDialog: Boolean = false,
    val alertTitle: String = "",
    val alertBody: String = "",
    val alertBarcode: String = "",
    val alertError: String? = null,
    val isSendingAlert: Boolean = false,
)

@HiltViewModel
class AdminDashboardViewModel @Inject constructor(
    private val getStats: GetAdminStatsUseCase,
    private val sendAlert: SendAlertUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            when (val result = getStats()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(stats = result.data, isLoading = false, errorMessage = null)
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

    // --- Alerta push ---------------------------------------------------

    fun onAlertClick() = _uiState.update {
        it.copy(showAlertDialog = true, alertTitle = "", alertBody = "", alertBarcode = "", alertError = null)
    }

    fun onAlertDismiss() = _uiState.update { it.copy(showAlertDialog = false) }

    fun onAlertTitleChange(v: String) = _uiState.update { it.copy(alertTitle = v.take(120), alertError = null) }
    fun onAlertBodyChange(v: String) = _uiState.update { it.copy(alertBody = v.take(300), alertError = null) }
    fun onAlertBarcodeChange(v: String) =
        _uiState.update { it.copy(alertBarcode = v.filter(Char::isDigit).take(14), alertError = null) }

    fun onAlertSend() {
        val s = _uiState.value
        if (s.isSendingAlert) return
        _uiState.update { it.copy(isSendingAlert = true, alertError = null) }
        viewModelScope.launch {
            when (val result = sendAlert(s.alertTitle, s.alertBody, s.alertBarcode)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isSendingAlert = false,
                        showAlertDialog = false,
                        message = if (s.alertBarcode.isBlank()) {
                            "Alerta enviada a todos los usuarios"
                        } else {
                            "Alerta enviada a quienes escanearon ese producto"
                        },
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSendingAlert = false, alertError = result.error.toMessage())
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
