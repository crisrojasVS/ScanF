package com.cristo.scanf.features.admin.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.ui.components.ErrorRetryView
import com.cristo.scanf.core.ui.components.LoadingView
import com.cristo.scanf.core.ui.components.PrimaryButton
import com.cristo.scanf.features.admin.domain.model.AdminStats
import com.cristo.scanf.features.admin.presentation.AdminHeader
import com.cristo.scanf.ui.theme.Green
import com.cristo.scanf.ui.theme.NutriE
import com.cristo.scanf.ui.theme.OrangeDark

@Composable
fun AdminDashboardScreen(
    onLogout: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenProducts: () -> Unit,
    viewModel: AdminDashboardViewModel = hiltViewModel(),
) {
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
            AdminHeader(title = "Panel de administración", subtitle = "Resumen de ScanF") {
                IconButton(onClick = onLogout) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión", tint = Color.White)
                }
            }

            val stats = state.stats
            when {
                state.isLoading -> LoadingView()
                stats == null -> ErrorRetryView(state.errorMessage ?: "No se pudo cargar", viewModel::retry)
                else -> DashboardContent(
                    stats = stats,
                    onAlert = viewModel::onAlertClick,
                    onOpenReports = onOpenReports,
                    onOpenMessages = onOpenMessages,
                    onOpenUsers = onOpenUsers,
                    onOpenProducts = onOpenProducts,
                )
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (state.showAlertDialog) {
        AlertDialog(
            onDismissRequest = { if (!state.isSendingAlert) viewModel.onAlertDismiss() },
            title = { Text("Enviar alerta push") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.alertTitle,
                        onValueChange = viewModel::onAlertTitleChange,
                        label = { Text("Título") },
                        singleLine = true,
                        enabled = !state.isSendingAlert,
                    )
                    OutlinedTextField(
                        value = state.alertBody,
                        onValueChange = viewModel::onAlertBodyChange,
                        label = { Text("Mensaje") },
                        minLines = 2,
                        enabled = !state.isSendingAlert,
                    )
                    OutlinedTextField(
                        value = state.alertBarcode,
                        onValueChange = viewModel::onAlertBarcodeChange,
                        label = { Text("Código del producto (opcional)") },
                        supportingText = {
                            Text(
                                if (state.alertBarcode.isBlank()) "Vacío: se envía a todos los usuarios"
                                else "Solo a quienes escanearon este producto",
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !state.isSendingAlert,
                    )
                    state.alertError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::onAlertSend, enabled = !state.isSendingAlert) {
                    if (state.isSendingAlert) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Enviar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onAlertDismiss, enabled = !state.isSendingAlert) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun DashboardContent(
    stats: AdminStats,
    onAlert: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenProducts: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Usuarios", stats.totalUsers, Green, Modifier.weight(1f), onOpenUsers)
            StatCard("Productos", stats.totalProducts, Green, Modifier.weight(1f), onOpenProducts)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Reportes pendientes", stats.pendingReports, NutriE, Modifier.weight(1f), onOpenReports)
            StatCard("Mensajes nuevos", stats.newMessages, OrangeDark, Modifier.weight(1f), onOpenMessages)
        }
        StatCard("Escaneos totales", stats.totalScans, Green, Modifier.fillMaxWidth(), onClick = null)

        PrimaryButton(text = "Enviar alerta push", onClick = onAlert)

        Text("Productos más escaneados", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
        if (stats.topProducts.isEmpty()) {
            Text(
                "Aún no hay escaneos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        stats.topProducts.forEachIndexed { index, product ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}", style = MaterialTheme.typography.titleMedium, color = Green)
                    Text(
                        product.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    )
                    Text("${product.scans} escaneos", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: Int,
    color: Color,
    modifier: Modifier,
    onClick: (() -> Unit)?,
) {
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineLarge, color = color)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
