package com.cristo.scanf.features.admin.presentation.products

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.admin.domain.model.ProductDraft
import com.cristo.scanf.features.admin.domain.usecase.GetAdminProductUseCase
import com.cristo.scanf.features.admin.domain.usecase.SaveProductUseCase
import com.cristo.scanf.features.product.domain.model.Product
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val barcode: String = "",
    val name: String = "",
    val brand: String = "",
    val quantity: String = "",
    val imageUrl: String = "",
    val nutriScore: String? = null,
    val novaGroup: Int? = null,
    val calories: String = "",
    val fat: String = "",
    val sugars: String = "",
    val salt: String = "",
    val proteins: String = "",
    val ingredients: String = "",
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
)

@HiltViewModel
class ProductFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getProduct: GetAdminProductUseCase,
    private val saveProduct: SaveProductUseCase,
) : ViewModel() {

    /** null = producto nuevo. */
    private val productId: Int? = savedStateHandle.get<Int>("productId")?.takeIf { it >= 0 }

    private val _uiState = MutableStateFlow(ProductFormUiState(isEditing = productId != null, isLoading = productId != null))
    val uiState: StateFlow<ProductFormUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val id = productId ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = getProduct(id)) {
                is AppResult.Success -> _uiState.value = result.data.toFormState()
                is AppResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }

    private fun change(block: ProductFormUiState.() -> ProductFormUiState) =
        _uiState.update { it.block().copy(errorMessage = null) }

    fun onBarcodeChange(v: String) = change { copy(barcode = v.filter(Char::isDigit).take(14)) }
    fun onNameChange(v: String) = change { copy(name = v) }
    fun onBrandChange(v: String) = change { copy(brand = v) }
    fun onQuantityChange(v: String) = change { copy(quantity = v) }
    fun onImageUrlChange(v: String) = change { copy(imageUrl = v) }
    fun onNutriScoreChange(v: String?) = change { copy(nutriScore = v) }
    fun onNovaChange(v: Int?) = change { copy(novaGroup = v) }
    fun onCaloriesChange(v: String) = change { copy(calories = v) }
    fun onFatChange(v: String) = change { copy(fat = v) }
    fun onSugarsChange(v: String) = change { copy(sugars = v) }
    fun onSaltChange(v: String) = change { copy(salt = v) }
    fun onProteinsChange(v: String) = change { copy(proteins = v) }
    fun onIngredientsChange(v: String) = change { copy(ingredients = v) }

    fun onSave() {
        val s = _uiState.value
        if (s.isSaving) return

        val numbers = listOf(s.calories, s.fat, s.sugars, s.salt, s.proteins)
            .map { it.trim().replace(',', '.') }
        val parsed = numbers.map { if (it.isEmpty()) null else it.toDoubleOrNull() }
        if (numbers.indices.any { numbers[it].isNotEmpty() && (parsed[it] == null || parsed[it]!! < 0.0) }) {
            _uiState.update { it.copy(errorMessage = "Los valores nutricionales deben ser números positivos") }
            return
        }

        val draft = ProductDraft(
            barcode = s.barcode,
            name = s.name,
            brand = s.brand.trim().ifEmpty { null },
            quantity = s.quantity.trim().ifEmpty { null },
            imageUrl = s.imageUrl.trim().ifEmpty { null },
            nutriScore = s.nutriScore,
            novaGroup = s.novaGroup,
            calories = parsed[0],
            fat = parsed[1],
            sugars = parsed[2],
            salt = parsed[3],
            proteins = parsed[4],
            ingredients = s.ingredients.trim().ifEmpty { null },
        )

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = saveProduct(productId, draft)) {
                is AppResult.Success -> _uiState.update { it.copy(isSaving = false, saved = true) }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSaving = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }

    private fun Product.toFormState() = ProductFormUiState(
        isEditing = true,
        barcode = barcode,
        name = name,
        brand = brand.orEmpty(),
        quantity = quantity.orEmpty(),
        imageUrl = imageUrl.orEmpty(),
        nutriScore = nutriScore?.letter,
        novaGroup = novaGroup,
        calories = nutrition.calories.format(),
        fat = nutrition.fat.format(),
        sugars = nutrition.sugars.format(),
        salt = nutrition.salt.format(),
        proteins = nutrition.proteins.format(),
        ingredients = ingredients.orEmpty(),
    )

    private fun Double?.format(): String = when {
        this == null -> ""
        this % 1.0 == 0.0 -> toInt().toString()
        else -> toString()
    }
}
