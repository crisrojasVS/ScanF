package com.cristo.scanf.features.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.session.UserSession
import com.cristo.scanf.features.auth.domain.usecase.LogoutUseCase
import com.cristo.scanf.features.auth.domain.usecase.ObserveSessionUseCase
import com.cristo.scanf.features.security.domain.model.BiometricResult
import com.cristo.scanf.features.security.domain.usecase.ObserveBiometricLockUseCase
import com.cristo.scanf.features.security.domain.usecase.SetBiometricLockUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val session: UserSession? = null,
    val isLoggingOut: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    private val logoutUseCase: LogoutUseCase,
    observeBiometricLock: ObserveBiometricLockUseCase,
    private val setBiometricLock: SetBiometricLockUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        observeSession()
            .onEach { s -> _uiState.update { it.copy(session = s) } }
            .launchIn(viewModelScope)
        observeBiometricLock()
            .onEach { v -> _uiState.update { it.copy(biometricLockEnabled = v) } }
            .launchIn(viewModelScope)
    }

    /** Activar/desactivar el bloqueo con huella: pide verificarse primero. */
    fun onBiometricLockToggle(enabled: Boolean) {
        viewModelScope.launch {
            val message = when (val result = setBiometricLock(enabled)) {
                BiometricResult.Success -> if (enabled) "Bloqueo con huella activado" else "Bloqueo desactivado"
                BiometricResult.Cancelled -> null
                BiometricResult.Unavailable -> "Configura una huella, rostro o PIN en los ajustes del teléfono"
                is BiometricResult.Error -> result.message
            }
            _uiState.update { it.copy(message = message) }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    /** Al limpiar la sesión, AppViewModel redirige solo al Login. */
    fun logout() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(isLoggingOut = true) }
        viewModelScope.launch { logoutUseCase() }
    }
}
