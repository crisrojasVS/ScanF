package com.cristo.scanf.features.product.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cristo.scanf.core.permissions.PermissionStatus
import com.cristo.scanf.core.permissions.rememberNotificationPermissionController
import com.cristo.scanf.features.reports.domain.model.ReportType
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.cristo.scanf.core.ui.components.ErrorBanner
import com.cristo.scanf.core.ui.components.GradientHeader
import com.cristo.scanf.core.ui.components.PrimaryButton
import com.cristo.scanf.features.product.domain.model.NutriScore
import com.cristo.scanf.features.product.domain.model.Product
import com.cristo.scanf.features.product.domain.model.novaLabel
import com.cristo.scanf.ui.theme.Green
import com.cristo.scanf.ui.theme.NutriA
import com.cristo.scanf.ui.theme.NutriB
import com.cristo.scanf.ui.theme.NutriC
import com.cristo.scanf.ui.theme.NutriD
import com.cristo.scanf.ui.theme.NutriE
import com.cristo.scanf.ui.theme.Orange
import com.cristo.scanf.ui.theme.OrangeDark

fun NutriScore?.color(): Color = when (this) {
    NutriScore.A -> NutriA
    NutriScore.B -> NutriB
    NutriScore.C -> NutriC
    NutriScore.D -> NutriD
    NutriScore.E -> NutriE
    null -> Color(0xFF94A3B8)
}

@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
    onScanAnother: () -> Unit,
    viewModel: ProductDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val notificationPermission = rememberNotificationPermissionController()
    var showNotificationPrompt by remember { mutableStateOf(false) }

    // Tras enviar un reporte: se confirma y, si hace falta, se ofrece activar los avisos (en contexto).
    LaunchedEffect(state.reportSent) {
        if (state.reportSent) {
            viewModel.onReportSentHandled()
            if (notificationPermission.status != PermissionStatus.GRANTED) {
                showNotificationPrompt = true
            } else {
                snackbarHostState.showSnackbar("Reporte enviado. Te avisaremos cuando lo revisemos.")
            }
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        val product = state.product
        Box(modifier = Modifier.fillMaxWidth()) {
            GradientHeader(modifier = Modifier.height(190.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                    if (product != null) {
                        IconButton(onClick = viewModel::onToggleFavorite, enabled = !state.isFavoriteBusy) {
                            Icon(
                                imageVector = if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (state.isFavorite) "Quitar de favoritos" else "Agregar a favoritos",
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 110.dp)
                    .size(width = 150.dp, height = 130.dp),
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 6.dp,
            ) {
                if (product?.imageUrl.isNullOrBlank()) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.ShoppingBasket,
                            contentDescription = null,
                            tint = Green,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                } else {
                    AsyncImage(
                        model = product?.imageUrl,
                        contentDescription = product?.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                    )
                }
            }
        }

        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            product == null -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ErrorBanner(state.errorMessage ?: "No se pudo cargar el producto")
                Button(onClick = viewModel::load, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
            }

            else -> ProductContent(product, onScanAnother, onReport = viewModel::onReportClick)
        }
    }

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding(),
    )
    }

    if (state.showReportDialog) {
        ReportDialog(
            state = state,
            onTypeChange = viewModel::onReportTypeChange,
            onDescriptionChange = viewModel::onReportDescriptionChange,
            onSubmit = viewModel::onReportSubmit,
            onDismiss = viewModel::onReportDismiss,
        )
    }

    if (showNotificationPrompt) {
        val blocked = notificationPermission.status == PermissionStatus.PERMANENTLY_DENIED
        AlertDialog(
            onDismissRequest = { showNotificationPrompt = false },
            title = { Text("Reporte enviado") },
            text = { Text("¿Quieres que te avisemos cuando un administrador lo revise? Necesitamos permiso para mostrar notificaciones.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotificationPrompt = false
                        if (blocked) notificationPermission.openSettings() else notificationPermission.request()
                    },
                ) { Text(if (blocked) "Abrir ajustes" else "Activar avisos") }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationPrompt = false }) { Text("Ahora no") }
            },
        )
    }
}

@Composable
private fun ReportDialog(
    state: ProductDetailUiState,
    onTypeChange: (ReportType) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!state.isSendingReport) onDismiss() },
        title = { Text("Reportar dato incorrecto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("¿Qué dato está mal?", style = MaterialTheme.typography.labelSmall)
                ReportType.entries.forEach { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !state.isSendingReport) { onTypeChange(type) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = state.reportType == type,
                            onClick = { onTypeChange(type) },
                            enabled = !state.isSendingReport,
                        )
                        Text(type.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = state.reportDescription,
                    onValueChange = onDescriptionChange,
                    label = { Text("Describe el problema") },
                    minLines = 3,
                    isError = state.reportError != null,
                    enabled = !state.isSendingReport,
                )
                state.reportError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSubmit, enabled = !state.isSendingReport) {
                if (state.isSendingReport) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Enviar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSendingReport) { Text("Cancelar") }
        },
    )
}

@Composable
private fun ProductContent(product: Product, onScanAnother: () -> Unit, onReport: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                product.name,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            if (product.subtitle.isNotBlank()) {
                Text(
                    product.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Nutri-Score", Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(product.nutriScore.color()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        product.nutriScore?.letter ?: "?",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(
                    product.nutriScore?.label ?: "Sin dato",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatCard("Calorías", Modifier.weight(1f)) {
                Text(
                    formatValue(product.nutrition.calories, decimals = 0),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    "kcal / 100 g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatCard("NOVA", Modifier.weight(1f)) {
                Text(
                    product.novaGroup?.toString() ?: "–",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if ((product.novaGroup ?: 0) >= 4) NutriE else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    novaLabel(product.novaGroup),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Text("Valores por 100 g", style = MaterialTheme.typography.titleMedium)
        NutrientBar("Grasas", product.nutrition.fat, max = 40.0, color = Orange)
        NutrientBar("Azúcares", product.nutrition.sugars, max = 50.0, color = NutriE)
        NutrientBar("Sal", product.nutrition.salt, max = 3.0, color = Green)
        NutrientBar("Proteínas", product.nutrition.proteins, max = 30.0, color = Green)

        if (!product.ingredients.isNullOrBlank()) {
            Text("Ingredientes", style = MaterialTheme.typography.titleMedium)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    product.ingredients,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        PrimaryButton(text = "Escanear otro producto", onClick = onScanAnother)
        TextButton(onClick = onReport, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("¿Algún dato está mal? Reportarlo", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
private fun NutrientBar(label: String, value: Double?, max: Double, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (value == null) "–" else "${formatValue(value, decimals = 1)} g",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        LinearProgressIndicator(
            progress = { ((value ?: 0.0) / max).coerceIn(0.0, 1.0).toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.outline,
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

private fun formatValue(value: Double?, decimals: Int): String {
    if (value == null) return "–"
    return if (decimals == 0 || value % 1.0 == 0.0) value.toInt().toString() else "%.${decimals}f".format(value)
}
