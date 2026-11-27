package com.cristo.scanf.features.auth.presentation.login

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
import com.cristo.scanf.core.ui.components.ScanFLogo
import com.cristo.scanf.core.ui.components.ScanFTextField
import com.cristo.scanf.ui.theme.ScanFTheme

@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit,
    onNavigateToContact: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onLoginClick = viewModel::onLoginClick,
        onNavigateToRegister = onNavigateToRegister,
        onNavigateToContact = onNavigateToContact,
    )
}

@Composable
fun LoginContent(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToContact: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GradientHeader(
                modifier = Modifier.height(300.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top,
            ) {
                Spacer(Modifier.height(16.dp))
                ScanFLogo(size = 64.dp)
                Spacer(Modifier.height(12.dp))
                Text("ScanF", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "Escanea, conoce y elige mejor",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 230.dp, start = 20.dp, end = 20.dp, bottom = 24.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("Iniciar sesión", style = MaterialTheme.typography.titleLarge)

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
                        placeholder = "Tu contraseña",
                        error = state.passwordError,
                        isPassword = true,
                        imeAction = ImeAction.Done,
                        onImeAction = onLoginClick,
                        enabled = !state.isLoading,
                    )

                    state.errorMessage?.let { ErrorBanner(it) }

                    PrimaryButton(
                        text = "Iniciar sesión",
                        onClick = onLoginClick,
                        loading = state.isLoading,
                    )

                    Row(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "¿No tienes cuenta?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = onNavigateToRegister) {
                            Text("Regístrate", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    TextButton(
                        onClick = onNavigateToContact,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text("¿Necesitas ayuda? Contáctanos", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginPreview() {
    ScanFTheme {
        LoginContent(LoginUiState(), {}, {}, {}, {}, {})
    }
}
