package com.cristo.scanf.features.scanner.presentation

import android.Manifest
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristo.scanf.core.permissions.PermissionController
import com.cristo.scanf.core.permissions.PermissionStatus
import com.cristo.scanf.core.permissions.rememberPermissionController
import com.cristo.scanf.ui.theme.Orange
import com.cristo.scanf.ui.theme.ScanBackground
import com.cristo.scanf.ui.theme.ScanFrame

@Composable
fun ScannerScreen(
    onBack: () -> Unit,
    onProductScanned: (String) -> Unit,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cameraPermission = rememberPermissionController(Manifest.permission.CAMERA)
    val granted = cameraPermission.status == PermissionStatus.GRANTED

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ScannerEvent.ProductScanned -> onProductScanned(event.barcode)
            }
        }
    }

    // El análisis solo corre mientras la pantalla está visible y hay permiso.
    LifecycleStartEffect(granted) {
        if (granted) viewModel.startScanning()
        onStopOrDispose { viewModel.stopScanning() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScanBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
            }
            Text(
                if (state.listMode) "Agregar a la lista" else "Escanear producto",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            if (state.torchAvailable && granted) {
                IconButton(onClick = viewModel::onToggleTorch) {
                    Icon(
                        imageVector = if (state.torchOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                        contentDescription = if (state.torchOn) "Apagar linterna" else "Encender linterna",
                        tint = if (state.torchOn) Orange else Color.White,
                    )
                }
            } else {
                Spacer(Modifier.padding(24.dp))
            }
        }

        Spacer(Modifier.height(32.dp))

        if (granted) {
            ScanFrameView(viewModel = viewModel, isProcessing = state.isProcessing)
            Spacer(Modifier.height(24.dp))
            Text(
                "Coloca el código de barras dentro del marco",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            state.addedMessage?.let { message ->
                Spacer(Modifier.height(16.dp))
                Text(
                    "✓ $message",
                    style = MaterialTheme.typography.titleMedium,
                    color = ScanFrame,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            state.errorMessage?.let { message ->
                Spacer(Modifier.height(16.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFFCA5A5),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = viewModel::onDismissError,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text("Reintentar", color = Orange) }
            }
        } else {
            PermissionPanel(cameraPermission)
        }

        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = viewModel::onOpenManual,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            shape = RoundedCornerShape(24.dp),
        ) {
            Text("Escribir código manualmente", color = Color.White)
        }
    }

    if (state.showManualDialog) {
        ManualCodeDialog(
            code = state.manualCode,
            isProcessing = state.isProcessing,
            errorMessage = state.errorMessage,
            onCodeChange = viewModel::onManualCodeChange,
            onConfirm = viewModel::onManualSubmit,
            onDismiss = {
                viewModel.onDismissError()
                viewModel.onDismissManual()
            },
        )
    }
}

@Composable
private fun ScanFrameView(viewModel: ScannerViewModel, isProcessing: Boolean) {
    val transition = rememberInfiniteTransition(label = "scanline")
    val progress by transition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
        label = "progress",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp),
        contentAlignment = Alignment.Center,
    ) {
        CameraPreview(
            binder = viewModel.previewBinder,
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 6.dp.toPx()
            val len = 36.dp.toPx()
            val w = size.width
            val h = size.height
            val c = ScanFrame
            fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                drawLine(c, Offset(x, y), Offset(x + dx * len, y), stroke, StrokeCap.Round)
                drawLine(c, Offset(x, y), Offset(x, y + dy * len), stroke, StrokeCap.Round)
            }
            corner(0f, 0f, 1f, 1f)
            corner(w, 0f, -1f, 1f)
            corner(0f, h, 1f, -1f)
            corner(w, h, -1f, -1f)

            if (!isProcessing) {
                val y = h * progress
                drawLine(Orange, Offset(16.dp.toPx(), y), Offset(w - 16.dp.toPx(), y), 3.dp.toPx(), StrokeCap.Round)
            }
        }
        if (isProcessing) {
            CircularProgressIndicator(color = Orange)
        }
    }
}

@Composable
private fun PermissionPanel(permission: PermissionController) {
    val permanentlyDenied = permission.status == PermissionStatus.PERMANENTLY_DENIED
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Necesitamos la cámara para leer el código de barras de los productos.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        if (permanentlyDenied) {
            Text(
                "Bloqueaste el permiso. Actívalo desde los ajustes de la app.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
            Button(onClick = permission.openSettings) { Text("Abrir ajustes") }
        } else {
            Button(onClick = permission.request) { Text("Conceder permiso") }
        }
        Text(
            "También puedes escribir el código manualmente.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ManualCodeDialog(
    code: String,
    isProcessing: Boolean,
    errorMessage: String?,
    onCodeChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Código de barras") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = onCodeChange,
                    label = { Text("Ej. 7613034626844") },
                    singleLine = true,
                    enabled = !isProcessing,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = code.length >= 8 && !isProcessing) {
                if (isProcessing) CircularProgressIndicator(modifier = Modifier.padding(2.dp).height(18.dp)) else Text("Buscar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isProcessing) { Text("Cancelar") }
        },
    )
}
