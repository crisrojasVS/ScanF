package com.cristo.scanf.features.admin.presentation.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.admin.domain.usecase.DeleteProductUseCase
import com.cristo.scanf.features.admin.domain.usecase.GetAdminProductsUseCase
import com.cristo.scanf.features.product.domain.model.Product
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminProductsUiState(
    val query: String = "",
    val products: List<Product> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val message: String? = null,
    val deleteTarget: Product? = null,
)

@HiltViewModel
class AdminProductsViewModel @Inject constructor(
    private val getProducts: GetAdminProductsUseCase,
    private val deleteProduct: DeleteProductUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminProductsUiState())
    val uiState: StateFlow<AdminProductsUiState> = _uiState.asStateFlow()

    fun refresh() {
        val query = _uiState.value.query
        viewModelScope.launch {
            when (val result = getProducts(query)) {
                is AppResult.Success -> _uiState.update {
                    if (it.query != query) it else it.copy(products = result.data, isLoading = false, errorMessage = null)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }

    fun retry() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        refresh()
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
        refresh()
    }

    fun onDeleteRequest(product: Product) = _uiState.update { it.copy(deleteTarget = product) }

    fun onDeleteDismiss() = _uiState.update { it.copy(deleteTarget = null) }

    fun onDeleteConfirm() {
        val target = _uiState.value.deleteTarget ?: return
        _uiState.update { it.copy(deleteTarget = null) }
        viewModelScope.launch {
            when (val result = deleteProduct(target.id)) {
                is AppResult.Success -> _uiState.update { s ->
                    s.copy(products = s.products.filterNot { it.id == target.id }, message = "Producto eliminado")
                }
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
