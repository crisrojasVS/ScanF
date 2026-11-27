package com.cristo.scanf.features.auth.presentation.register

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.ui.components.ErrorBanner
import com.cristo.scanf.core.ui.components.GradientHeader
import com.cristo.scanf.core.ui.components.PrimaryButton
import com.cristo.scanf.core.ui.components.ScanFTextField
import com.cristo.scanf.ui.theme.ScanFTheme

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RegisterContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmChange = viewModel::onConfirmChange,
        onRegisterClick = viewModel::onRegisterClick,
        onBack = onBack,
    )
}

@Composable
fun RegisterContent(
    state: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onRegisterClick: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GradientHeader(modifier = Modifier.height(210.dp)) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color.White,
                    )
                }
                Text("Crear cuenta", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "Es gratis y toma un minuto",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 170.dp, start = 20.dp, end = 20.dp, bottom = 24.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ScanFTextField(
                        value = state.name,
                        onValueChange = onNameChange,
                        label = "Nombre completo",
                        placeholder = "Tu nombre",
                        error = state.nameError,
                        enabled = !state.isLoading,
                    )
                    ScanFTextField(
                        value = state.email,
                        onValueChange = onEmailChange,
                        label = "Correo electrónico",
                        placeholder = "correo@ejemplo.com",
                        error = state.emailError,
                        keyboardType = KeyboardType.Email,
                        enabled = !state.isLoading,
                    )
                    ScanFTextField(
                        value = state.password,
                        onValueChange = onPasswordChange,
                        label = "Contraseña",
                        placeholder = "Mínimo 6 caracteres",
                        error = state.passwordError,
                        isPassword = true,
                        enabled = !state.isLoading,
                    )
                    ScanFTextField(
                        value = state.confirmPassword,
                        onValueChange = onConfirmChange,
                        label = "Confirmar contraseña",
                        placeholder = "Repite tu contraseña",
                        error = state.confirmError,
                        isPassword = true,
                        imeAction = ImeAction.Done,
                        onImeAction = onRegisterClick,
                        enabled = !state.isLoading,
                    )

                    state.errorMessage?.let { ErrorBanner(it) }

                    PrimaryButton(
                        text = "Registrarme",
                        onClick = onRegisterClick,
                        loading = state.isLoading,
                    )

                    Row(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "¿Ya tienes cuenta?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = onBack) {
                            Text("Inicia sesión", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterPreview() {
    ScanFTheme {
        RegisterContent(RegisterUiState(), {}, {}, {}, {}, {}, {})
    }
}
