package com.cristo.scanf.features.lists.presentation

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.permissions.PermissionStatus
import com.cristo.scanf.core.permissions.rememberPermissionController
import com.cristo.scanf.core.ui.components.ErrorBanner
import com.cristo.scanf.core.ui.components.GradientHeader
import com.cristo.scanf.core.ui.components.PrimaryButton
import com.cristo.scanf.core.ui.components.TextInputDialog
import com.cristo.scanf.features.lists.domain.model.ListItem
import com.cristo.scanf.features.product.presentation.color
import com.cristo.scanf.ui.theme.ErrorRed
import com.cristo.scanf.ui.theme.Green

@Composable
fun ListDetailScreen(
    onBack: () -> Unit,
    onScanToAdd: (Int) -> Unit,
    viewModel: ListDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Micrófono: el permiso se pide solo al tocar "Dictar".
    val micPermission = rememberPermissionController(Manifest.permission.RECORD_AUDIO, requestOnStart = false)
    var wantsVoice by remember { mutableStateOf(false) }
    LaunchedEffect(micPermission.status) {
        if (!wantsVoice) return@LaunchedEffect
        when (micPermission.status) {
            PermissionStatus.GRANTED -> {
                wantsVoice = false
                viewModel.onVoiceStart()
            }
            PermissionStatus.PERMANENTLY_DENIED -> {
                wantsVoice = false
                viewModel.onVoicePermissionDenied()
            }
            PermissionStatus.DENIED -> Unit
        }
    }
    // El micrófono se apaga al salir de la pantalla o enviarla a segundo plano.
    LifecycleStartEffect(Unit) {
        onStopOrDispose { viewModel.onVoiceStop() }
    }

    // También se ejecuta al regresar del escáner, para ver lo recién agregado.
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
            GradientHeader {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                    if (!state.isLoading && state.errorMessage == null) {
                        IconButton(onClick = viewModel::onRenameClick) {
                            Icon(Icons.Filled.Edit, contentDescription = "Renombrar lista", tint = Color.White)
                        }
                    }
                }
                Text(
                    state.name.ifBlank { "Lista" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Text(
                    if (state.items.isEmpty()) "Sin artículos" else "${state.checkedCount} de ${state.items.size} comprados",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when {
                    state.isLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

                    state.errorMessage != null && state.items.isEmpty() -> Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ErrorBanner(state.errorMessage.orEmpty())
                        Button(onClick = viewModel::retry) { Text("Reintentar") }
                    }

                    state.items.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
                        Text(
                            "Tu lista está vacía.\nEscanea productos o agrégalos a mano.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            ListItemRow(
                                item = item,
                                onToggle = { viewModel.onToggle(item) },
                                onIncrease = { viewModel.onQuantityChange(item, +1) },
                                onDecrease = { viewModel.onQuantityChange(item, -1) },
                                onRemove = { viewModel.onRemove(item) },
                            )
                        }
                    }
                }
            }

            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PrimaryButton(
                        text = "Escanear para agregar",
                        onClick = { onScanToAdd(viewModel.listId) },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = viewModel::onAddManualClick,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text("  Agregar a mano")
                        }
                        OutlinedButton(
                            onClick = {
                                when (micPermission.status) {
                                    PermissionStatus.GRANTED -> viewModel.onVoiceStart()
                                    PermissionStatus.PERMANENTLY_DENIED -> {
                                        viewModel.onVoicePermissionDenied()
                                        micPermission.openSettings()
                                    }
                                    PermissionStatus.DENIED -> {
                                        wantsVoice = true
                                        micPermission.request()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !state.isListening && !state.isAddingSpoken,
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null)
                            Text("  Dictar")
                        }
                    }
                    if (state.checkedCount > 0) {
                        TextButton(onClick = viewModel::onClearChecked, modifier = Modifier.fillMaxWidth()) {
                            Text("Quitar comprados", color = ErrorRed)
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 160.dp),
        )
    }

    if (state.isListening || state.isAddingSpoken) {
        AlertDialog(
            onDismissRequest = viewModel::onVoiceStop,
            title = { Text(if (state.isAddingSpoken) "Agregando…" else "Escuchando…") },
            text = {
                Text(
                    state.heardText.ifBlank { "Di, por ejemplo: leche, pan y huevos" },
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::onVoiceStop, enabled = !state.isAddingSpoken) { Text("Cancelar") }
            },
        )
    }

    when (state.dialog) {
        ListDialog.ADD_ITEM -> TextInputDialog(
            title = "Agregar artículo",
            label = "Ej. Plátanos",
            value = state.dialogText,
            onValueChange = viewModel::onDialogTextChange,
            onConfirm = viewModel::onDialogConfirm,
            onDismiss = viewModel::onDialogDismiss,
            confirmText = "Agregar",
            error = state.dialogError,
            isLoading = state.isDialogBusy,
        )
        ListDialog.RENAME -> TextInputDialog(
            title = "Renombrar lista",
            label = "Nombre",
            value = state.dialogText,
            onValueChange = viewModel::onDialogTextChange,
            onConfirm = viewModel::onDialogConfirm,
            onDismiss = viewModel::onDialogDismiss,
            error = state.dialogError,
            isLoading = state.isDialogBusy,
        )
        ListDialog.NONE -> Unit
    }
}

@Composable
private fun ListItemRow(
    item: ListItem,
    onToggle: () -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = item.isChecked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = Green),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else null,
                    color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!item.brand.isNullOrBlank()) {
                    Text(
                        item.brand,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            if (item.nutriScore != null) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(item.nutriScore.color()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(item.nutriScore.letter, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }

            IconButton(onClick = onDecrease, modifier = Modifier.size(32.dp), enabled = item.quantity > 1) {
                Icon(Icons.Filled.Remove, contentDescription = "Menos")
            }
            Text("${item.quantity}", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onIncrease, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Add, contentDescription = "Más")
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Quitar", tint = ErrorRed)
            }
        }
    }
}
