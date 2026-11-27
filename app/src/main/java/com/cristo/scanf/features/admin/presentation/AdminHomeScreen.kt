package com.cristo.scanf.features.admin.presentation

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

/** Pantalla provisional del administrador. Se reemplaza por el panel real en la Parte 7. */
@Composable
fun AdminHomeScreen(onLogout: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Panel de administración", style = MaterialTheme.typography.headlineMedium)
        Text("Rol: admin", style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onLogout, modifier = Modifier.padding(top = 24.dp)) {
            Text("Cerrar sesión")
        }
    }
}
