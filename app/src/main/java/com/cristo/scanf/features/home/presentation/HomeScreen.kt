package com.cristo.scanf.features.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.ui.components.ErrorBanner
import com.cristo.scanf.core.ui.components.GradientHeader
import com.cristo.scanf.features.history.presentation.ScanItemRow
import com.cristo.scanf.ui.theme.Green
import com.cristo.scanf.ui.theme.Orange
import com.cristo.scanf.ui.theme.OrangeDark

@Composable
fun HomeScreen(
    onScan: () -> Unit,
    onSeeAll: () -> Unit,
    onOpenFavorites: () -> Unit,
    onProfile: () -> Unit,
    onOpenProduct: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GradientHeader(modifier = Modifier.height(230.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column {
                        Text("¡Hola! 👋", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                        Text(
                            state.userName.ifBlank { "Bienvenido" },
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                        )
                        Text(
                            "Escanea un producto para conocerlo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.3f))
                            .clickable(onClick = onProfile),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            state.userName.firstOrNull()?.uppercase() ?: "U",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }

            ScanBanner(
                onScan = onScan,
                modifier = Modifier
                    .padding(top = 165.dp, start = 16.dp, end = 16.dp),
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    value = state.totalScans.toString(),
                    label = "Productos\nescaneados",
                    color = Green,
                    modifier = Modifier.weight(1f),
                    onClick = onSeeAll,
                )
                StatCard(
                    value = state.totalFavorites.toString(),
                    label = "Favoritos ♥",
                    color = OrangeDark,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenFavorites,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Últimos escaneos", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onSeeAll) { Text("Ver todo", color = Green) }
            }

            when {
                state.recent.isNotEmpty() -> {
                    state.recent.forEach { item ->
                        ScanItemRow(
                            item = item,
                            subtitle = item.subtitle,
                            onClick = { onOpenProduct(item.barcode) },
                        )
                    }
                    state.errorMessage?.let { ErrorBanner("$it Mostrando datos guardados.") }
                }

                !state.hasLoaded -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                    CircularProgressIndicator()
                }

                state.errorMessage != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ErrorBanner(state.errorMessage.orEmpty())
                    Button(onClick = viewModel::refresh) { Text("Reintentar") }
                }

                else -> Text(
                    "Aún no has escaneado productos.\nToca \"Abrir cámara\" para empezar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun ScanBanner(onScan: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .background(Brush.horizontalGradient(listOf(Orange, OrangeDark)))
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Escanear producto", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    "Apunta la cámara al código de barras",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onScan,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = OrangeDark),
                    shape = RoundedCornerShape(20.dp),
                ) { Text("Abrir cámara") }
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
        }
    }
}

@Composable
private fun StatCard(
    value: String,
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineLarge, color = color)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
