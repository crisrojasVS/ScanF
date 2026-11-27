package com.cristo.scanf.features.auth.presentation.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.Validators
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.auth.domain.usecase.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) =
        _uiState.update { it.copy(name = value, nameError = null, errorMessage = null) }

    fun onEmailChange(value: String) =
        _uiState.update { it.copy(email = value, emailError = null, errorMessage = null) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value, passwordError = null, errorMessage = null) }

    fun onConfirmChange(value: String) =
        _uiState.update { it.copy(confirmPassword = value, confirmError = null, errorMessage = null) }

    fun onRegisterClick() {
        val s = _uiState.value
        if (s.isLoading) return

        val nameError = if (s.name.trim().length < 2) "Ingresa tu nombre completo" else null
        val emailError = when {
            s.email.isBlank() -> "Ingresa tu correo"
            !Validators.isValidEmail(s.email) -> "Correo no válido"
            else -> null
        }
        val passwordError = if (!Validators.isValidPassword(s.password)) {
            "Mínimo ${Validators.MIN_PASSWORD_LENGTH} caracteres"
        } else {
            null
        }
        val confirmError = if (s.confirmPassword != s.password) "Las contraseñas no coinciden" else null

        if (listOf(nameError, emailError, passwordError, confirmError).any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmError = confirmError,
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = registerUseCase(s.name, s.email, s.password)) {
                // Tras registrarse se inicia sesión sola y AppViewModel navega al Home.
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false) }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }
}
