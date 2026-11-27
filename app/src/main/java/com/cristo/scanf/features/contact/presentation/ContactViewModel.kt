package com.cristo.scanf.features.contact.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.Validators
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.features.contact.domain.model.ContactMessage
import com.cristo.scanf.features.contact.domain.usecase.SendContactMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContactUiState(
    val name: String = "",
    val email: String = "",
    val subject: String = "",
    val message: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val subjectError: String? = null,
    val messageError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val sent: Boolean = false,
)

@HiltViewModel
class ContactViewModel @Inject constructor(
    private val sendContactMessage: SendContactMessageUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactUiState())
    val uiState: StateFlow<ContactUiState> = _uiState.asStateFlow()

    fun onNameChange(v: String) = _uiState.update { it.copy(name = v, nameError = null, errorMessage = null) }
    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, emailError = null, errorMessage = null) }
    fun onSubjectChange(v: String) = _uiState.update { it.copy(subject = v, subjectError = null, errorMessage = null) }
    fun onMessageChange(v: String) = _uiState.update { it.copy(message = v, messageError = null, errorMessage = null) }

    fun onSentShown() = _uiState.update { it.copy(sent = false) }

    fun onSendClick() {
        val s = _uiState.value
        if (s.isLoading) return

        val nameError = if (s.name.trim().length < 2) "Ingresa tu nombre" else null
        val emailError = if (!Validators.isValidEmail(s.email)) "Correo no válido" else null
        val subjectError = if (s.subject.isBlank()) "Escribe un asunto" else null
        val messageError = if (s.message.trim().length < 10) "Cuéntanos un poco más (mín. 10 caracteres)" else null

        if (listOf(nameError, emailError, subjectError, messageError).any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    emailError = emailError,
                    subjectError = subjectError,
                    messageError = messageError,
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = sendContactMessage(ContactMessage(s.name, s.email, s.subject, s.message))
            when (result) {
                is AppResult.Success -> _uiState.value = ContactUiState(sent = true)
                is AppResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.error.toMessage())
                }
            }
        }
    }
}
