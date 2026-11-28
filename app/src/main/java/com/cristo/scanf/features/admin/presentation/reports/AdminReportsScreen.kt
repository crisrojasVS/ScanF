package com.cristo.scanf.features.admin.presentation.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.ui.components.EmptyView
import com.cristo.scanf.core.ui.components.ErrorBanner
import com.cristo.scanf.core.ui.components.ErrorRetryView
import com.cristo.scanf.core.ui.components.FilterChipRow
import com.cristo.scanf.core.ui.components.LoadingView
import com.cristo.scanf.core.util.formatScanDate
import com.cristo.scanf.features.admin.domain.model.AdminReport
import com.cristo.scanf.features.admin.presentation.AdminHeader
import com.cristo.scanf.features.reports.domain.model.ReportStatus
import com.cristo.scanf.ui.theme.ErrorRed
import com.cristo.scanf.ui.theme.Green

@Composable
fun AdminReportsScreen(viewModel: AdminReportsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            AdminHeader("Reportes", "Datos incorrectos reportados por usuarios")

            FilterChipRow(
                options = listOf(
                    ReportStatus.PENDING to "Pendientes",
                    ReportStatus.RESOLVED to "Resueltos",
                    ReportStatus.REJECTED to "Rechazados",
                ),
                selected = state.filter,
                onSelect = viewModel::onFilterChange,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )

            when {
                state.isLoading -> LoadingView()
                state.errorMessage != null && state.reports.isEmpty() ->
                    ErrorRetryView(state.errorMessage.orEmpty(), viewModel::retry)
                state.reports.isEmpty() -> EmptyView("No hay reportes en esta categoría.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.reports, key = { it.id }) { report ->
                        ReportRow(report, onClick = { viewModel.onSelect(report) })
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    state.selected?.let { report ->
        ReportSheet(report = report, state = state, viewModel = viewModel)
    }
}

@Composable
private fun ReportRow(report: AdminReport, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(report.productName.ifBlank { "Producto" }, style = MaterialTheme.typography.titleMedium)
            Text(
                "${report.type.label} · ${report.userName.ifBlank { "Usuario" }} · ${formatScanDate(report.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(report.description, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportSheet(report: AdminReport, state: AdminReportsUiState, viewModel: AdminReportsViewModel) {
    ModalBottomSheet(
        onDismissRequest = viewModel::onCloseDetail,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(report.productName.ifBlank { "Producto" }, style = MaterialTheme.typography.titleLarge)
            report.barcode?.let {
                Text("Código: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${report.userName} (${report.userEmail})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                    Text(report.type.label, style = MaterialTheme.typography.labelSmall, color = Green)
                    Text(report.description, style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (report.status == ReportStatus.PENDING) {
                OutlinedTextField(
                    value = state.response,
                    onValueChange = viewModel::onResponseChange,
                    label = { Text("Respuesta para el usuario") },
                    minLines = 2,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Corregir valores por 100 g (opcional)", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Calorías", state.calories, viewModel::onCaloriesChange, Modifier.weight(1f), !state.isSubmitting)
                    NumberField("Grasas", state.fat, viewModel::onFatChange, Modifier.weight(1f), !state.isSubmitting)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Azúcares", state.sugars, viewModel::onSugarsChange, Modifier.weight(1f), !state.isSubmitting)
                    NumberField("Sal", state.salt, viewModel::onSaltChange, Modifier.weight(1f), !state.isSubmitting)
                    NumberField("Proteínas", state.proteins, viewModel::onProteinsChange, Modifier.weight(1f), !state.isSubmitting)
                }

                state.formError?.let { ErrorBanner(it) }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.onResolve(ReportStatus.REJECTED) },
                        enabled = !state.isSubmitting,
                        modifier = Modifier.weight(1f),
                    ) { Text("Rechazar", color = ErrorRed) }
                    Button(
                        onClick = { viewModel.onResolve(ReportStatus.RESOLVED) },
                        enabled = !state.isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = Green),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = androidx.compose.ui.graphics.Color.White)
                        } else {
                            Text("Resolver")
                        }
                    }
                }
            } else {
                report.adminResponse?.takeIf { it.isNotBlank() }?.let {
                    Text("Respuesta enviada: $it", style = MaterialTheme.typography.bodyMedium)
                }
                state.formError?.let { ErrorBanner(it) }
                TextButton(
                    onClick = viewModel::onDelete,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.padding(bottom = 16.dp),
                ) { Text("Eliminar reporte", color = ErrorRed) }
            }
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}
