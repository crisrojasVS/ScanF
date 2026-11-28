package com.cristo.scanf.features.admin.presentation.products

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.ui.components.ErrorBanner
import com.cristo.scanf.core.ui.components.ErrorRetryView
import com.cristo.scanf.core.ui.components.FilterChipRow
import com.cristo.scanf.core.ui.components.GradientHeader
import com.cristo.scanf.core.ui.components.LoadingView
import com.cristo.scanf.core.ui.components.PrimaryButton
import com.cristo.scanf.core.ui.components.ScanFTextField

@Composable
fun ProductFormScreen(
    onBack: () -> Unit,
    viewModel: ProductFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
            }
            Text(
                if (state.isEditing) "Editar producto" else "Nuevo producto",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }

        when {
            state.isLoading -> LoadingView()
            state.isEditing && state.barcode.isEmpty() && state.errorMessage != null ->
                ErrorRetryView(state.errorMessage.orEmpty(), onRetry = { viewModel.load() })
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ScanFTextField(
                    state.barcode, viewModel::onBarcodeChange, "Código de barras",
                    placeholder = "8 a 14 dígitos", keyboardType = KeyboardType.Number, enabled = !state.isSaving,
                )
                ScanFTextField(state.name, viewModel::onNameChange, "Nombre", enabled = !state.isSaving)
                ScanFTextField(state.brand, viewModel::onBrandChange, "Marca", enabled = !state.isSaving)
                ScanFTextField(state.quantity, viewModel::onQuantityChange, "Cantidad", placeholder = "330 ml", enabled = !state.isSaving)
                ScanFTextField(
                    state.imageUrl, viewModel::onImageUrlChange, "URL de la imagen",
                    keyboardType = KeyboardType.Uri, enabled = !state.isSaving,
                )

                Text("Nutri-Score", style = MaterialTheme.typography.titleMedium)
                FilterChipRow(
                    options = listOf<Pair<String?, String>>(null to "—") + listOf("A", "B", "C", "D", "E").map { it to it },
                    selected = state.nutriScore,
                    onSelect = viewModel::onNutriScoreChange,
                )
                Text("NOVA", style = MaterialTheme.typography.titleMedium)
                FilterChipRow(
                    options = listOf<Pair<Int?, String>>(null to "—") + (1..4).map { it to it.toString() },
                    selected = state.novaGroup,
                    onSelect = viewModel::onNovaChange,
                )

                Text("Valores por 100 g", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScanFTextField(state.calories, viewModel::onCaloriesChange, "Calorías (kcal)", Modifier.weight(1f), keyboardType = KeyboardType.Decimal, enabled = !state.isSaving)
                    ScanFTextField(state.fat, viewModel::onFatChange, "Grasas (g)", Modifier.weight(1f), keyboardType = KeyboardType.Decimal, enabled = !state.isSaving)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScanFTextField(state.sugars, viewModel::onSugarsChange, "Azúcares (g)", Modifier.weight(1f), keyboardType = KeyboardType.Decimal, enabled = !state.isSaving)
                    ScanFTextField(state.salt, viewModel::onSaltChange, "Sal (g)", Modifier.weight(1f), keyboardType = KeyboardType.Decimal, enabled = !state.isSaving)
                    ScanFTextField(state.proteins, viewModel::onProteinsChange, "Proteínas (g)", Modifier.weight(1f), keyboardType = KeyboardType.Decimal, enabled = !state.isSaving)
                }

                ScanFTextField(
                    state.ingredients, viewModel::onIngredientsChange, "Ingredientes",
                    minLines = 3, imeAction = androidx.compose.ui.text.input.ImeAction.Default, enabled = !state.isSaving,
                )

                state.errorMessage?.let { ErrorBanner(it) }
                PrimaryButton(text = "Guardar producto", onClick = viewModel::onSave, loading = state.isSaving)
            }
        }
    }
}
