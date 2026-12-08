package com.cristo.scanf.core.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.features.auth.domain.usecase.LogoutUseCase
import com.cristo.scanf.features.auth.domain.usecase.ObserveSessionExpiredUseCase
import com.cristo.scanf.features.auth.domain.usecase.ObserveSessionUseCase
import com.cristo.scanf.features.notifications.domain.usecase.RegisterDeviceUseCase
import com.cristo.scanf.features.security.domain.usecase.ObserveAppLockedUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SessionStatus { LOADING, LOGGED_OUT, USER, ADMIN }

data class AppUiState(
    val status: SessionStatus = SessionStatus.LOADING,
    val sessionExpired: Boolean = false,
    /** La app está bloqueada: se muestra la pantalla de verificación. */
    val locked: Boolean = false,
)

/**
 * Fuente única de verdad de la sesión para la navegación:
 * si cambia la sesión (login, logout, 401) el NavHost redirige solo.
 * También asocia el dispositivo (token FCM) al usuario que inicia sesión.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    observeSessionExpired: ObserveSessionExpiredUseCase,
    private val registerDevice: RegisterDeviceUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val deepLinkHandler: DeepLinkHandler,
    observeAppLocked: ObserveAppLockedUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    /** Ruta pendiente tras tocar una notificación (reporte resuelto, alerta de producto). */
    val pendingRoute: StateFlow<String?> = deepLinkHandler.pendingRoute

    private var registeredUserId: Int? = null

    init {
        observeSession()
            .onEach { session ->
                val status = when (session?.role) {
                    null -> SessionStatus.LOGGED_OUT
                    UserRole.USER -> SessionStatus.USER
                    UserRole.ADMIN -> SessionStatus.ADMIN
                }
                _uiState.update { it.copy(status = status) }

                // Registra el dispositivo una vez por inicio de sesión.
                if (session == null) {
                    registeredUserId = null
                } else if (session.userId != registeredUserId) {
                    registeredUserId = session.userId
                    viewModelScope.launch { registerDevice() }
                }
            }
            .launchIn(viewModelScope)

        observeAppLocked()
            .onEach { locked -> _uiState.update { it.copy(locked = locked) } }
            .launchIn(viewModelScope)

        observeSessionExpired()
            .onEach { _uiState.update { it.copy(sessionExpired = true) } }
            .launchIn(viewModelScope)
    }

    fun onSessionExpiredShown() {
        _uiState.update { it.copy(sessionExpired = false) }
    }

    fun onDeepLinkConsumed() = deepLinkHandler.consume()

    fun logout() {
        viewModelScope.launch { logoutUseCase() }
    }
}
