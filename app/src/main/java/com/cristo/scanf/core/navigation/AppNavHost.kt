package com.cristo.scanf.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cristo.scanf.features.admin.presentation.AdminHomeScreen
import com.cristo.scanf.features.auth.presentation.login.LoginScreen
import com.cristo.scanf.features.auth.presentation.register.RegisterScreen
import com.cristo.scanf.features.contact.presentation.ContactScreen
import com.cristo.scanf.features.home.presentation.HomeScreen
import com.cristo.scanf.features.product.presentation.ProductDetailScreen
import com.cristo.scanf.features.scanner.presentation.ScannerScreen

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    viewModel: AppViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Redirección por sesión/rol. Se ejecuta al iniciar, al hacer login, logout o 401.
    LaunchedEffect(state.status) {
        val target = redirectTarget(state.status, navController.currentDestination?.route)
        if (target != null) navController.navigateClearingStack(target)
    }

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) {
            snackbarHostState.showSnackbar("Tu sesión expiró. Inicia sesión de nuevo.")
            viewModel.onSessionExpiredShown()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(Routes.SPLASH) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                    onNavigateToContact = { navController.navigate(Routes.CONTACT) },
                )
            }
            composable(Routes.REGISTER) {
                RegisterScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.CONTACT) {
                ContactScreen(onBack = { navController.popBackStack() })
            }

            // Destinos del usuario
            composable(Routes.HOME) {
                HomeScreen(
                    onScan = { navController.navigate(Routes.SCANNER) },
                    onLogout = viewModel::logout,
                )
            }
            composable(Routes.SCANNER) {
                ScannerScreen(
                    onBack = { navController.popBackStack() },
                    onProductScanned = { barcode ->
                        navController.navigate(Routes.productDetail(barcode))
                    },
                )
            }
            composable(
                route = Routes.PRODUCT_DETAIL,
                arguments = listOf(navArgument("barcode") { type = NavType.StringType }),
            ) {
                ProductDetailScreen(
                    onBack = { navController.popBackStack() },
                    onScanAnother = {
                        // Si venimos del escáner, regresamos a él; si no (historial), lo abrimos.
                        if (!navController.popBackStack(Routes.SCANNER, inclusive = false)) {
                            navController.navigate(Routes.SCANNER)
                        }
                    },
                )
            }

            // Destinos del administrador
            composable(Routes.ADMIN_HOME) {
                AdminHomeScreen(onLogout = viewModel::logout)
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }
}

/**
 * Devuelve a dónde mandar al usuario según su sesión, o null si ya está en un
 * destino permitido para su rol.
 */
private fun redirectTarget(status: SessionStatus, route: String?): String? = when (status) {
    SessionStatus.LOADING -> null
    SessionStatus.LOGGED_OUT ->
        if (route in Routes.GUEST_ROUTES) null else Routes.LOGIN
    SessionStatus.USER ->
        if (route == null || route in Routes.AUTH_ROUTES || Routes.isAdminRoute(route)) Routes.HOME else null
    SessionStatus.ADMIN ->
        if (route == null || route in Routes.AUTH_ROUTES ||
            (!Routes.isAdminRoute(route) && route != Routes.CONTACT)
        ) {
            Routes.ADMIN_HOME
        } else {
            null
        }
}

/** Navega y borra todo el historial: con Atrás no se puede volver a la pantalla anterior. */
private fun NavHostController.navigateClearingStack(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
