package com.cristo.scanf.features.admin.presentation.users

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.core.ui.components.EmptyView
import com.cristo.scanf.core.ui.components.ErrorRetryView
import com.cristo.scanf.core.ui.components.FilterChipRow
import com.cristo.scanf.core.ui.components.LoadingView
import com.cristo.scanf.features.admin.domain.model.AdminUser
import com.cristo.scanf.features.admin.presentation.AdminHeader
import com.cristo.scanf.ui.theme.ErrorRed
import com.cristo.scanf.ui.theme.Green
import com.cristo.scanf.ui.theme.Orange

@Composable
fun AdminUsersScreen(viewModel: AdminUsersViewModel = hiltViewModel()) {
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
            AdminHeader("Usuarios", "Cuentas, roles y accesos")

            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Buscar por nombre o correo") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )

            when {
                state.isLoading -> LoadingView()
                state.errorMessage != null && state.users.isEmpty() ->
                    ErrorRetryView(state.errorMessage.orEmpty(), viewModel::retry)
                state.users.isEmpty() -> EmptyView("No se encontraron usuarios.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.users, key = { it.id }) { user ->
                        UserRow(
                            user = user,
                            isMe = user.id == state.currentUserId,
                            onToggleActive = { viewModel.onToggleActive(user) },
                            onToggleRole = { viewModel.onToggleRole(user) },
                            onDelete = { viewModel.onDeleteRequest(user) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = viewModel::onCreateClick,
            containerColor = Green,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) { Icon(Icons.Filled.Add, contentDescription = "Nuevo usuario") }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (state.showCreateDialog) {
        CreateUserDialog(state, viewModel)
    }

    state.deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = viewModel::onDeleteDismiss,
            title = { Text("Eliminar usuario") },
            text = { Text("¿Eliminar a ${target.name}? Se borrarán también su historial y sus listas.") },
            confirmButton = { TextButton(onClick = viewModel::onDeleteConfirm) { Text("Eliminar", color = ErrorRed) } },
            dismissButton = { TextButton(onClick = viewModel::onDeleteDismiss) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun UserRow(
    user: AdminUser,
    isMe: Boolean,
    onToggleActive: () -> Unit,
    onToggleRole: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isMe) "${user.name} (tú)" else user.name, style = MaterialTheme.typography.titleMedium)
                    Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = (if (user.role == UserRole.ADMIN) Orange else Green).copy(alpha = 0.15f),
                ) {
                    Text(
                        if (user.role == UserRole.ADMIN) "Admin" else "Usuario",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (user.role == UserRole.ADMIN) Orange else Green,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            if (!isMe) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = user.isActive, onCheckedChange = { onToggleActive() })
                    Text(
                        if (user.isActive) "  Activo" else "  Desactivado",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onToggleRole) {
                        Text(if (user.role == UserRole.ADMIN) "Quitar admin" else "Hacer admin")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = ErrorRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateUserDialog(state: AdminUsersUiState, viewModel: AdminUsersViewModel) {
    AlertDialog(
        onDismissRequest = { if (!state.isCreating) viewModel.onCreateDismiss() },
        title = { Text("Nuevo usuario") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.newName, onValueChange = viewModel::onNewNameChange,
                    label = { Text("Nombre") }, singleLine = true, enabled = !state.isCreating,
                )
                OutlinedTextField(
                    value = state.newEmail, onValueChange = viewModel::onNewEmailChange,
                    label = { Text("Correo") }, singleLine = true, enabled = !state.isCreating,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                OutlinedTextField(
                    value = state.newPassword, onValueChange = viewModel::onNewPasswordChange,
                    label = { Text("Contraseña") }, singleLine = true, enabled = !state.isCreating,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                FilterChipRow(
                    options = listOf(UserRole.USER to "Usuario", UserRole.ADMIN to "Administrador"),
                    selected = state.newRole,
                    onSelect = viewModel::onNewRoleChange,
                )
                state.createError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::onCreateConfirm, enabled = !state.isCreating) { Text("Crear") }
        },
        dismissButton = {
            TextButton(onClick = viewModel::onCreateDismiss, enabled = !state.isCreating) { Text("Cancelar") }
        },
    )
}
