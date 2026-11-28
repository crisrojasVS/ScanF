package com.cristo.scanf.features.admin.presentation.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.admin.domain.model.AdminReport
import com.cristo.scanf.features.admin.domain.model.NutritionChanges
import com.cristo.scanf.features.admin.domain.usecase.DeleteReportUseCase
import com.cristo.scanf.features.admin.domain.usecase.GetAdminReportsUseCase
import com.cristo.scanf.features.admin.domain.usecase.ResolveReportUseCase
import com.cristo.scanf.features.reports.domain.model.ReportStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminReportsUiState(
    val filter: ReportStatus = ReportStatus.PENDING,
    val reports: List<AdminReport> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val message: String? = null,
    // Reporte abierto en la hoja de detalle
    val selected: AdminReport? = null,
    val response: String = "",
    val calories: String = "",
    val fat: String = "",
    val sugars: String = "",
    val salt: String = "",
    val proteins: String = "",
    val formError: String? = null,
    val isSubmitting: Boolean = false,
)

@HiltViewModel
class AdminReportsViewModel @Inject constructor(
    private val getReports: GetAdminReportsUseCase,
    private val resolveReport: ResolveReportUseCase,
    private val deleteReport: DeleteReportUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminReportsUiState())
    val uiState: StateFlow<AdminReportsUiState> = _uiState.asStateFlow()

    fun refresh() {
        val filter = _uiState.value.filter
        viewModelScope.launch {
            when (val result = getReports(filter)) {
                is AppResult.Success -> _uiState.update {
                    // Si el filtro cambió mientras cargaba, se descarta la respuesta vieja.
                    if (it.filter != filter) it else it.copy(reports = result.data, isLoading = false, errorMessage = null)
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

    fun onFilterChange(status: ReportStatus) {
        _uiState.update { it.copy(filter = status, isLoading = true, reports = emptyList(), errorMessage = null) }
        refresh()
    }

    // --- Detalle -------------------------------------------------------

    fun onSelect(report: AdminReport) = _uiState.update {
        it.copy(
            selected = report,
            response = "",
            calories = "", fat = "", sugars = "", salt = "", proteins = "",
            formError = null,
        )
    }

    fun onCloseDetail() {
        if (_uiState.value.isSubmitting) return
        _uiState.update { it.copy(selected = null, formError = null) }
    }

    fun onResponseChange(v: String) = _uiState.update { it.copy(response = v.take(500), formError = null) }
    fun onCaloriesChange(v: String) = _uiState.update { it.copy(calories = v, formError = null) }
    fun onFatChange(v: String) = _uiState.update { it.copy(fat = v, formError = null) }
    fun onSugarsChange(v: String) = _uiState.update { it.copy(sugars = v, formError = null) }
    fun onSaltChange(v: String) = _uiState.update { it.copy(salt = v, formError = null) }
    fun onProteinsChange(v: String) = _uiState.update { it.copy(proteins = v, formError = null) }

    /** Resuelve (con correcciones opcionales) o rechaza. La API notifica por push al usuario. */
    fun onResolve(status: ReportStatus) {
        val s = _uiState.value
        val report = s.selected ?: return
        if (s.isSubmitting) return

        val changes = if (status == ReportStatus.RESOLVED) {
            val fields = listOf(s.calories, s.fat, s.sugars, s.salt, s.proteins)
            val parsed = fields.map { it.trim().replace(',', '.').let { t -> if (t.isEmpty()) null else t.toDoubleOrNull() } }
            if (fields.indices.any { fields[it].isNotBlank() && parsed[it] == null || (parsed[it] ?: 0.0) < 0.0 }) {
                _uiState.update { it.copy(formError = "Los valores deben ser números positivos") }
                return
            }
            NutritionChanges(parsed[0], parsed[1], parsed[2], parsed[3], parsed[4])
        } else {
            null
        }

        _uiState.update { it.copy(isSubmitting = true, formError = null) }
        viewModelScope.launch {
            when (val result = resolveReport(report.id, status, s.response, changes)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selected = null,
                            reports = it.reports.filterNot { r -> r.id == report.id },
                            message = if (status == ReportStatus.RESOLVED) {
                                "Reporte resuelto. Se notificó al usuario."
                            } else {
                                "Reporte rechazado. Se notificó al usuario."
                            },
                        )
                    }
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSubmitting = false, formError = result.error.toMessage())
                }
            }
        }
    }

    fun onDelete() {
        val report = _uiState.value.selected ?: return
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            when (val result = deleteReport(report.id)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        selected = null,
                        reports = it.reports.filterNot { r -> r.id == report.id },
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSubmitting = false, formError = result.error.toMessage())
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
