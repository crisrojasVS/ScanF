package com.cristo.scanf.features.admin.presentation.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.Validators
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.features.admin.domain.model.AdminUser
import com.cristo.scanf.features.admin.domain.usecase.CreateUserUseCase
import com.cristo.scanf.features.admin.domain.usecase.DeleteUserUseCase
import com.cristo.scanf.features.admin.domain.usecase.GetUsersUseCase
import com.cristo.scanf.features.admin.domain.usecase.UpdateUserUseCase
import com.cristo.scanf.features.auth.domain.usecase.ObserveSessionUseCase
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

data class AdminUsersUiState(
    val query: String = "",
    val users: List<AdminUser> = emptyList(),
    val currentUserId: Int? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val message: String? = null,
    val deleteTarget: AdminUser? = null,
    // Crear usuario
    val showCreateDialog: Boolean = false,
    val newName: String = "",
    val newEmail: String = "",
    val newPassword: String = "",
    val newRole: UserRole = UserRole.USER,
    val createError: String? = null,
    val isCreating: Boolean = false,
)

@HiltViewModel
class AdminUsersViewModel @Inject constructor(
    private val observeSession: ObserveSessionUseCase,
    private val getUsers: GetUsersUseCase,
    private val createUser: CreateUserUseCase,
    private val updateUser: UpdateUserUseCase,
    private val deleteUser: DeleteUserUseCase,
    private val authenticate: AuthenticateUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUsersUiState())
    val uiState: StateFlow<AdminUsersUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val me = observeSession().first()?.userId
            when (val result = getUsers(_uiState.value.query)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(users = result.data, currentUserId = me, isLoading = false, errorMessage = null)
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

    /** Activa o desactiva la cuenta. Un administrador no puede desactivarse a sí mismo. */
    fun onToggleActive(user: AdminUser) = applyUserChange(user) { updateUser(user.id, isActive = !user.isActive) }

    fun onToggleRole(user: AdminUser) {
        val next = if (user.role == UserRole.ADMIN) UserRole.USER else UserRole.ADMIN
        applyUserChange(user) { updateUser(user.id, role = next) }
    }

    private fun applyUserChange(user: AdminUser, call: suspend () -> AppResult<AdminUser>) {
        if (user.id == _uiState.value.currentUserId) {
            _uiState.update { it.copy(message = "No puedes modificar tu propia cuenta") }
            return
        }
        viewModelScope.launch {
            when (val result = call()) {
                is AppResult.Success -> _uiState.update { s ->
                    s.copy(users = s.users.map { if (it.id == result.data.id) result.data else it })
                }
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    // --- Eliminar --------------------------------------------------------

    fun onDeleteRequest(user: AdminUser) {
        if (user.id == _uiState.value.currentUserId) {
            _uiState.update { it.copy(message = "No puedes eliminar tu propia cuenta") }
        } else {
            _uiState.update { it.copy(deleteTarget = user) }
        }
    }

    fun onDeleteDismiss() = _uiState.update { it.copy(deleteTarget = null) }

    fun onDeleteConfirm() {
        val target = _uiState.value.deleteTarget ?: return
        _uiState.update { it.copy(deleteTarget = null) }
        viewModelScope.launch {
            // Acción destructiva: se confirma con huella/rostro/PIN (si el teléfono lo permite).
            val auth = authenticate("Eliminar usuario", "Confirma tu identidad para continuar")
            if (!auth.allowsProceeding) {
                _uiState.update {
                    it.copy(message = if (auth is BiometricResult.Error) auth.message else "Verificación cancelada")
                }
                return@launch
            }
            when (val result = deleteUser(target.id)) {
                is AppResult.Success -> _uiState.update { s -> s.copy(users = s.users.filterNot { it.id == target.id }) }
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toMessage()) }
            }
        }
    }

    // --- Crear -----------------------------------------------------------

    fun onCreateClick() = _uiState.update {
        it.copy(
            showCreateDialog = true, newName = "", newEmail = "", newPassword = "",
            newRole = UserRole.USER, createError = null,
        )
    }

    fun onCreateDismiss() = _uiState.update { it.copy(showCreateDialog = false) }
    fun onNewNameChange(v: String) = _uiState.update { it.copy(newName = v, createError = null) }
    fun onNewEmailChange(v: String) = _uiState.update { it.copy(newEmail = v, createError = null) }
    fun onNewPasswordChange(v: String) = _uiState.update { it.copy(newPassword = v, createError = null) }
    fun onNewRoleChange(role: UserRole) = _uiState.update { it.copy(newRole = role) }

    fun onCreateConfirm() {
        val s = _uiState.value
        val error = when {
            s.newName.trim().length < 2 -> "Ingresa el nombre"
            !Validators.isValidEmail(s.newEmail) -> "Correo no válido"
            !Validators.isValidPassword(s.newPassword) -> "Contraseña de mínimo ${Validators.MIN_PASSWORD_LENGTH} caracteres"
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(createError = error) }
            return
        }
        _uiState.update { it.copy(isCreating = true) }
        viewModelScope.launch {
            when (val result = createUser(s.newName, s.newEmail, s.newPassword, s.newRole)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isCreating = false, showCreateDialog = false, users = listOf(result.data) + it.users)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isCreating = false, createError = result.error.toMessage())
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
