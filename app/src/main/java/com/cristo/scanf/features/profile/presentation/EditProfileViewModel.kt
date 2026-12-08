package com.cristo.scanf.features.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.Validators
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.auth.domain.usecase.ObserveSessionUseCase
import com.cristo.scanf.features.profile.domain.usecase.ChangePasswordUseCase
import com.cristo.scanf.features.profile.domain.usecase.UpdateProfileUseCase
import com.cristo.scanf.features.security.domain.model.BiometricResult
import com.cristo.scanf.features.security.domain.model.allowsProceeding
import com.cristo.scanf.features.security.domain.usecase.AuthenticateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditProfileUiState(
    val name: String = "",
    val email: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val isSavingProfile: Boolean = false,

    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val currentPasswordError: String? = null,
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val isSavingPassword: Boolean = false,

    val errorMessage: String? = null,
    val message: String? = null,
)

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    private val updateProfile: UpdateProfileUseCase,
    private val changePassword: ChangePasswordUseCase,
    private val authenticate: AuthenticateUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    init {
        // Los campos arrancan con los datos de la sesión (una sola vez).
        viewModelScope.launch {
            observeSession().first()?.let { s ->
                _uiState.update { it.copy(name = s.name, email = s.email) }
            }
        }
    }

    fun onNameChange(v: String) = _uiState.update { it.copy(name = v, nameError = null, errorMessage = null) }
    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, emailError = null, errorMessage = null) }
    fun onCurrentPasswordChange(v: String) =
        _uiState.update { it.copy(currentPassword = v, currentPasswordError = null, errorMessage = null) }
    fun onNewPasswordChange(v: String) =
        _uiState.update { it.copy(newPassword = v, newPasswordError = null, errorMessage = null) }
    fun onConfirmPasswordChange(v: String) =
        _uiState.update { it.copy(confirmPassword = v, confirmPasswordError = null, errorMessage = null) }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    fun onSaveProfile() {
        val s = _uiState.value
        if (s.isSavingProfile) return

        val nameError = if (s.name.trim().length < 2) "Ingresa tu nombre completo" else null
        val emailError = if (!Validators.isValidEmail(s.email)) "Correo no válido" else null
        if (nameError != null || emailError != null) {
            _uiState.update { it.copy(nameError = nameError, emailError = emailError) }
            return
        }

        _uiState.update { it.copy(isSavingProfile = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = updateProfile(s.name, s.email)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isSavingProfile = false, message = "Perfil actualizado")
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSavingProfile = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }

    fun onSavePassword() {
        val s = _uiState.value
        if (s.isSavingPassword) return

        val currentError = if (s.currentPassword.isBlank()) "Ingresa tu contraseña actual" else null
        val newError = if (!Validators.isValidPassword(s.newPassword)) {
            "Mínimo ${Validators.MIN_PASSWORD_LENGTH} caracteres"
        } else {
            null
        }
        val confirmError = if (s.confirmPassword != s.newPassword) "Las contraseñas no coinciden" else null
        if (currentError != null || newError != null || confirmError != null) {
            _uiState.update {
                it.copy(
                    currentPasswordError = currentError,
                    newPasswordError = newError,
                    confirmPasswordError = confirmError,
                )
            }
            return
        }

        _uiState.update { it.copy(isSavingPassword = true, errorMessage = null) }
        viewModelScope.launch {
            // Acción sensible: se confirma con huella/rostro/PIN (si el teléfono lo permite).
            val auth = authenticate("Cambiar contraseña", "Confirma tu identidad para continuar")
            if (!auth.allowsProceeding) {
                _uiState.update {
                    it.copy(
                        isSavingPassword = false,
                        errorMessage = if (auth is BiometricResult.Error) auth.message else "Verificación cancelada",
                    )
                }
                return@launch
            }
            when (val result = changePassword(s.currentPassword, s.newPassword)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isSavingPassword = false,
                        currentPassword = "",
                        newPassword = "",
                        confirmPassword = "",
                        message = "Contraseña actualizada",
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSavingPassword = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }
}
