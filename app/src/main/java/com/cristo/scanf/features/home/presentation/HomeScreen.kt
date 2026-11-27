package com.cristo.scanf.features.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Pantalla provisional del usuario. Se reemplaza por el Home real en la Parte 4. */
@Composable
fun HomeScreen(onLogout: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Bienvenido a ScanF", style = MaterialTheme.typography.headlineMedium)
        Text("Rol: usuario", style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onLogout, modifier = Modifier.padding(top = 24.dp)) {
            Text("Cerrar sesión")
        }
    }
}
