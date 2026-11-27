package com.cristo.scanf.features.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Pantalla provisional del usuario. Se reemplaza por el Home real en la Parte 5. */
@Composable
fun HomeScreen(onScan: () -> Unit, onLogout: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text("Bienvenido a ScanF", style = MaterialTheme.typography.headlineMedium)
        Text("Rol: usuario", style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onScan) { Text("Escanear producto") }
        OutlinedButton(onClick = onLogout) { Text("Cerrar sesión") }
    }
}
