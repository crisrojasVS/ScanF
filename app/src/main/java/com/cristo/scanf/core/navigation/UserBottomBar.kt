package com.cristo.scanf.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cristo.scanf.ui.theme.Green
import com.cristo.scanf.ui.theme.Orange
import com.cristo.scanf.ui.theme.OrangeDark

/** Barra inferior del usuario: Inicio · Listas · Escanear (central) · Historial · Perfil. */
@Composable
fun UserBottomBar(
    currentRoute: String?,
    onHome: () -> Unit,
    onLists: () -> Unit,
    onScan: () -> Unit,
    onHistory: () -> Unit,
    onProfile: () -> Unit,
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
            BarItem(Icons.Filled.Home, "Inicio", currentRoute == Routes.HOME, onHome)
            BarItem(Icons.Filled.ShoppingCart, "Listas", currentRoute?.startsWith("lists") == true, onLists)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .offset(y = (-14).dp)
                    .clickable(onClick = onScan),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Orange, OrangeDark))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Escanear", tint = Color.White)
                }
                Text("Escanear", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            }

            BarItem(Icons.Filled.History, "Historial", currentRoute?.startsWith("history") == true, onHistory)
            BarItem(Icons.Filled.Person, "Perfil", currentRoute == Routes.PROFILE, onProfile)
        }
    }
}

@Composable
internal fun RowScope.BarItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) Green else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .weight(1f)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}
