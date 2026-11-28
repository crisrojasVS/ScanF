package com.cristo.scanf.features.admin.presentation.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.ui.components.EmptyView
import com.cristo.scanf.core.ui.components.ErrorBanner
import com.cristo.scanf.core.ui.components.ErrorRetryView
import com.cristo.scanf.core.ui.components.FilterChipRow
import com.cristo.scanf.core.ui.components.LoadingView
import com.cristo.scanf.core.ui.components.PrimaryButton
import com.cristo.scanf.core.util.formatScanDate
import com.cristo.scanf.features.admin.domain.model.AdminMessage
import com.cristo.scanf.features.admin.domain.model.MessageStatus
import com.cristo.scanf.features.admin.presentation.AdminHeader
import com.cristo.scanf.ui.theme.ErrorRed

@Composable
fun AdminMessagesScreen(viewModel: AdminMessagesViewModel = hiltViewModel()) {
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
            AdminHeader("Mensajes", "Formularios de Contáctame")

            FilterChipRow(
                options = MessageStatus.entries.map { it to it.label },
                selected = state.filter,
                onSelect = viewModel::onFilterChange,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )

            when {
                state.isLoading -> LoadingView()
                state.errorMessage != null && state.messages.isEmpty() ->
                    ErrorRetryView(state.errorMessage.orEmpty(), viewModel::retry)
                state.messages.isEmpty() -> EmptyView("No hay mensajes en esta categoría.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.messages, key = { it.id }) { item ->
                        MessageRow(item, onClick = { viewModel.onSelect(item) })
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    state.selected?.let { item -> MessageSheet(item, state, viewModel) }
}

@Composable
private fun MessageRow(item: AdminMessage, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.subject, style = MaterialTheme.typography.titleMedium)
            Text(
                "${item.name} · ${formatScanDate(item.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(item.message, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageSheet(item: AdminMessage, state: AdminMessagesUiState, viewModel: AdminMessagesViewModel) {
    ModalBottomSheet(
        onDismissRequest = viewModel::onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(item.subject, style = MaterialTheme.typography.titleLarge)
            Text(
                "${item.name} · ${item.email}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(item.message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(12.dp).fillMaxWidth())
            }

            OutlinedTextField(
                value = state.response,
                onValueChange = viewModel::onResponseChange,
                label = { Text("Tu respuesta") },
                minLines = 3,
                enabled = !state.isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "La respuesta se guarda en el mensaje; para contestar al usuario escríbele a ${item.email}.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.formError?.let { ErrorBanner(it) }

            PrimaryButton(text = "Guardar respuesta", onClick = viewModel::onAnswer, loading = state.isSubmitting)
            TextButton(
                onClick = viewModel::onDelete,
                enabled = !state.isSubmitting,
                modifier = Modifier.padding(bottom = 16.dp),
            ) { Text("Eliminar mensaje", color = ErrorRed) }
        }
    }
}
