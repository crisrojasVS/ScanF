package com.cristo.scanf.features.security.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.features.auth.domain.usecase.LogoutUseCase
import com.cristo.scanf.features.security.domain.model.BiometricResult
import com.cristo.scanf.features.security.domain.usecase.UnlockAppUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LockUiState(
    val isAuthenticating: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class LockViewModel @Inject constructor(
    private val unlockApp: UnlockAppUseCase,
    private val logout: LogoutUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LockUiState())
    val uiState: StateFlow<LockUiState> = _uiState.asStateFlow()

    fun onUnlockClick() {
        if (_uiState.value.isAuthenticating) return
        _uiState.update { it.copy(isAuthenticating = true, errorMessage = null) }
        viewModelScope.launch {
            val result = unlockApp()
            _uiState.update {
                it.copy(
                    isAuthenticating = false,
                    errorMessage = (result as? BiometricResult.Error)?.message,
                )
            }
        }
    }

    fun onLogoutClick() {
        viewModelScope.launch { logout() }
    }
}
