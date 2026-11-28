package com.cristo.scanf.features.contact.presentation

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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.cristo.scanf.R
import com.cristo.scanf.core.ui.components.ErrorBanner
import com.cristo.scanf.core.ui.components.GradientHeader
import com.cristo.scanf.core.ui.components.PrimaryButton
import com.cristo.scanf.core.ui.components.ScanFTextField
import com.cristo.scanf.core.util.openDialer
import com.cristo.scanf.core.util.openEmail
import com.cristo.scanf.core.util.openWhatsApp
import kotlinx.coroutines.launch

@Composable
fun ContactScreen(
    onBack: () -> Unit,
    viewModel: ContactViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.sent) {
        if (state.sent) {
            snackbarHostState.showSnackbar("¡Mensaje enviado! Te responderemos pronto.")
            viewModel.onSentShown()
        }
    }

    // Los datos de contacto se editan en res/values/contact_info.xml (un valor vacío oculta el botón).
    val email = stringResource(R.string.contact_email).trim()
    val phone = stringResource(R.string.contact_phone).trim()
    val whatsapp = stringResource(R.string.contact_whatsapp).trim()
    val emailSubject = stringResource(R.string.contact_email_subject)
    val whatsappMessage = stringResource(R.string.contact_whatsapp_message)

    fun notifyNoApp() {
        scope.launch { snackbarHostState.showSnackbar("No hay una app disponible para esta acción.") }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GradientHeader(modifier = Modifier.height(200.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                    Text("Contáctanos", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "Escríbenos o usa un medio directo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 160.dp, start = 20.dp, end = 20.dp, bottom = 24.dp),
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
                            onValueChange = viewModel::onNameChange,
                            label = "Nombre",
                            placeholder = "Tu nombre",
                            error = state.nameError,
                            enabled = !state.isLoading,
                        )
                        ScanFTextField(
                            value = state.email,
                            onValueChange = viewModel::onEmailChange,
                            label = "Correo electrónico",
                            placeholder = "correo@ejemplo.com",
                            error = state.emailError,
                            keyboardType = KeyboardType.Email,
                            enabled = !state.isLoading,
                        )
                        ScanFTextField(
                            value = state.subject,
                            onValueChange = viewModel::onSubjectChange,
                            label = "Asunto",
                            placeholder = "¿En qué podemos ayudarte?",
                            error = state.subjectError,
                            enabled = !state.isLoading,
                        )
                        ScanFTextField(
                            value = state.message,
                            onValueChange = viewModel::onMessageChange,
                            label = "Mensaje",
                            placeholder = "Escribe tu mensaje",
                            error = state.messageError,
                            minLines = 4,
                            imeAction = ImeAction.Default,
                            enabled = !state.isLoading,
                        )

                        state.errorMessage?.let { ErrorBanner(it) }

                        PrimaryButton(
                            text = "Enviar mensaje",
                            onClick = viewModel::onSendClick,
                            loading = state.isLoading,
                        )

                        if (email.isNotEmpty() || phone.isNotEmpty() || whatsapp.isNotEmpty()) {
                            Text(
                                "O contáctanos directamente",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (email.isNotEmpty()) {
                                    ContactAction(Icons.Filled.Email, "Correo", Modifier.weight(1f)) {
                                        if (!context.openEmail(email, emailSubject)) notifyNoApp()
                                    }
                                }
                                if (phone.isNotEmpty()) {
                                    ContactAction(Icons.Filled.Phone, "Llamar", Modifier.weight(1f)) {
                                        if (!context.openDialer(phone)) notifyNoApp()
                                    }
                                }
                                if (whatsapp.isNotEmpty()) {
                                    ContactAction(Icons.AutoMirrored.Filled.Chat, "WhatsApp", Modifier.weight(1f)) {
                                        if (!context.openWhatsApp(whatsapp, whatsappMessage)) notifyNoApp()
                                    }
                                }
                            }
                            Text(
                                listOf(email, phone).filter { it.isNotEmpty() }.joinToString("  ·  "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding())
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}

@Composable
private fun ContactAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
