package com.cristo.scanf.features.notifications.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.permissions.PermissionController
import com.cristo.scanf.core.permissions.PermissionStatus
import com.cristo.scanf.core.permissions.rememberNotificationPermissionController
import com.cristo.scanf.core.ui.components.ErrorBanner
import com.cristo.scanf.core.ui.components.GradientHeader
import com.cristo.scanf.core.util.formatScanDate
import com.cristo.scanf.features.notifications.domain.model.AppNotification
import com.cristo.scanf.features.notifications.domain.model.NotificationType
import com.cristo.scanf.ui.theme.ErrorRed
import com.cristo.scanf.ui.theme.Orange
import com.cristo.scanf.ui.theme.OrangeContainer

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenProduct: (String) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permission = rememberNotificationPermissionController()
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
            GradientHeader {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Text("Notificaciones", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "Respuestas a tus reportes y alertas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            if (permission.status != PermissionStatus.GRANTED) {
                PermissionBanner(permission, modifier = Modifier.padding(16.dp))
            }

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
                        "No tienes notificaciones todavía.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.items, key = { it.id }) { item ->
                        NotificationCard(
                            item = item,
                            onClick = {
                                viewModel.onOpen(item)
                                when (item.type) {
                                    NotificationType.REPORT_RESOLVED -> onOpenReports()
                                    NotificationType.PRODUCT_ALERT -> item.barcode?.let(onOpenProduct)
                                    NotificationType.SYSTEM -> Unit
                                }
                            },
                            onDelete = { viewModel.onDelete(item) },
                        )
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun PermissionBanner(permission: PermissionController, modifier: Modifier = Modifier) {
    val blocked = permission.status == PermissionStatus.PERMANENTLY_DENIED
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = OrangeContainer) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Las notificaciones están desactivadas",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF7C2D12),
            )
            Text(
                "Actívalas para enterarte cuando revisemos tus reportes.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF7C2D12),
            )
            Button(onClick = if (blocked) permission.openSettings else permission.request) {
                Text(if (blocked) "Abrir ajustes" else "Activar notificaciones")
            }
        }
    }
}

@Composable
private fun NotificationCard(item: AppNotification, onClick: () -> Unit, onDelete: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (item.isRead) Color.Transparent else Orange),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.Bold,
                )
                Text(item.body, style = MaterialTheme.typography.bodyMedium)
                Text(
                    formatScanDate(item.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Close, contentDescription = "Eliminar", tint = ErrorRed)
            }
        }
    }
}
