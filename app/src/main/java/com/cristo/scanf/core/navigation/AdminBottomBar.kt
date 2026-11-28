package com.cristo.scanf.core.navigation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Barra inferior del administrador: Panel · Reportes · Usuarios · Productos · Mensajes. */
@Composable
fun AdminBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarItem(Icons.Filled.Dashboard, "Panel", currentRoute == Routes.ADMIN_HOME) { onNavigate(Routes.ADMIN_HOME) }
            BarItem(Icons.Filled.Flag, "Reportes", currentRoute == Routes.ADMIN_REPORTS) { onNavigate(Routes.ADMIN_REPORTS) }
            BarItem(Icons.Filled.People, "Usuarios", currentRoute == Routes.ADMIN_USERS) { onNavigate(Routes.ADMIN_USERS) }
            BarItem(Icons.Filled.Inventory2, "Productos", currentRoute == Routes.ADMIN_PRODUCTS) { onNavigate(Routes.ADMIN_PRODUCTS) }
            BarItem(Icons.Filled.Email, "Mensajes", currentRoute == Routes.ADMIN_MESSAGES) { onNavigate(Routes.ADMIN_MESSAGES) }
        }
    }
}
