package com.cristo.scanf.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cristo.scanf.features.admin.presentation.dashboard.AdminDashboardScreen
import com.cristo.scanf.features.admin.presentation.messages.AdminMessagesScreen
import com.cristo.scanf.features.admin.presentation.products.AdminProductsScreen
import com.cristo.scanf.features.admin.presentation.products.ProductFormScreen
import com.cristo.scanf.features.admin.presentation.reports.AdminReportsScreen
import com.cristo.scanf.features.admin.presentation.users.AdminUsersScreen
import com.cristo.scanf.features.auth.presentation.login.LoginScreen
import com.cristo.scanf.features.auth.presentation.register.RegisterScreen
import com.cristo.scanf.features.contact.presentation.ContactScreen
import com.cristo.scanf.features.history.presentation.HistoryScreen
import com.cristo.scanf.features.notifications.presentation.NotificationsScreen
import com.cristo.scanf.features.profile.presentation.EditProfileScreen
import com.cristo.scanf.features.reports.presentation.MyReportsScreen
import com.cristo.scanf.features.home.presentation.HomeScreen
import com.cristo.scanf.features.lists.presentation.ListDetailScreen
import com.cristo.scanf.features.lists.presentation.ListsScreen
import com.cristo.scanf.features.profile.presentation.ProfileScreen
import com.cristo.scanf.features.product.presentation.ProductDetailScreen
import com.cristo.scanf.features.scanner.presentation.ScannerScreen
import com.cristo.scanf.features.security.presentation.LockScreen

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

    // Al tocar una notificación: se abre la pantalla que corresponde (solo con sesión de usuario).
    val pendingRoute by viewModel.pendingRoute.collectAsStateWithLifecycle()
    LaunchedEffect(state.status, pendingRoute) {
        val route = pendingRoute ?: return@LaunchedEffect
        // Cada rol solo puede ir a sus propias pantallas: un aviso de otro rol se descarta.
        when (state.status) {
            SessionStatus.USER -> {
                if (!Routes.isAdminRoute(route)) navController.navigate(route)
                viewModel.onDeepLinkConsumed()
            }
            SessionStatus.ADMIN -> {
                if (Routes.isAdminRoute(route)) navController.navigateAdminTab(route)
                viewModel.onDeepLinkConsumed()
            }
            else -> Unit // se conserva hasta que haya una sesión
        }
    }

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) {
            snackbarHostState.showSnackbar("Tu sesión expiró. Inicia sesión de nuevo.")
            viewModel.onSessionExpiredShown()
        }
    }

    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val showBottomBar = currentRoute == Routes.HOME ||
        currentRoute == Routes.LISTS ||
        currentRoute == Routes.PROFILE ||
        currentRoute?.startsWith("history") == true

    val showAdminBar = currentRoute in setOf(
        Routes.ADMIN_HOME,
        Routes.ADMIN_REPORTS,
        Routes.ADMIN_USERS,
        Routes.ADMIN_PRODUCTS,
        Routes.ADMIN_MESSAGES,
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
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
                    onScan = { navController.navigate(Routes.scanner()) },
                    onSeeAll = { navController.navigateTopLevel(Routes.history()) },
                    onOpenFavorites = { navController.navigateTopLevel(Routes.history(onlyFavorites = true)) },
                    onProfile = { navController.navigateTopLevel(Routes.PROFILE) },
                    onOpenProduct = { barcode -> navController.navigate(Routes.productDetail(barcode)) },
                )
            }
            composable(
                route = Routes.HISTORY,
                arguments = listOf(
                    navArgument("favorites") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
            ) {
                HistoryScreen(
                    onOpenProduct = { barcode -> navController.navigate(Routes.productDetail(barcode)) },
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFavorites = { navController.navigateTopLevel(Routes.history(onlyFavorites = true)) },
                    onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                    onOpenReports = { navController.navigate(Routes.MY_REPORTS) },
                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                    onOpenContact = { navController.navigate(Routes.CONTACT) },
                )
            }
            composable(Routes.EDIT_PROFILE) {
                EditProfileScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.MY_REPORTS) {
                MyReportsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenReports = { navController.navigate(Routes.MY_REPORTS) },
                    onOpenProduct = { barcode -> navController.navigate(Routes.productDetail(barcode)) },
                )
            }
            composable(Routes.LISTS) {
                ListsScreen(onOpenList = { id -> navController.navigate(Routes.listDetail(id)) })
            }
            composable(
                route = Routes.LIST_DETAIL,
                arguments = listOf(navArgument("listId") { type = NavType.IntType }),
            ) {
                ListDetailScreen(
                    onBack = { navController.popBackStack() },
                    onScanToAdd = { id -> navController.navigate(Routes.scanner(id)) },
                )
            }
            composable(
                route = Routes.SCANNER,
                arguments = listOf(
                    navArgument("listId") {
                        type = NavType.IntType
                        defaultValue = -1
                    },
                ),
            ) {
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
                            navController.navigate(Routes.scanner())
                        }
                    },
                )
            }

            // Destinos del administrador
            composable(Routes.ADMIN_HOME) {
                AdminDashboardScreen(
                    onLogout = viewModel::logout,
                    onOpenReports = { navController.navigateAdminTab(Routes.ADMIN_REPORTS) },
                    onOpenMessages = { navController.navigateAdminTab(Routes.ADMIN_MESSAGES) },
                    onOpenUsers = { navController.navigateAdminTab(Routes.ADMIN_USERS) },
                    onOpenProducts = { navController.navigateAdminTab(Routes.ADMIN_PRODUCTS) },
                )
            }
            composable(Routes.ADMIN_REPORTS) { AdminReportsScreen() }
            composable(Routes.ADMIN_USERS) { AdminUsersScreen() }
            composable(Routes.ADMIN_MESSAGES) { AdminMessagesScreen() }
            composable(Routes.ADMIN_PRODUCTS) {
                AdminProductsScreen(
                    onAddProduct = { navController.navigate(Routes.adminProductForm()) },
                    onEditProduct = { id -> navController.navigate(Routes.adminProductForm(id)) },
                )
            }
            composable(
                route = Routes.ADMIN_PRODUCT_FORM,
                arguments = listOf(
                    navArgument("productId") {
                        type = NavType.IntType
                        defaultValue = -1
                    },
                ),
            ) {
                ProductFormScreen(onBack = { navController.popBackStack() })
            }
        }

        if (showAdminBar) {
            AdminBottomBar(
                currentRoute = currentRoute,
                onNavigate = { route -> navController.navigateAdminTab(route) },
            )
        }

        if (showBottomBar) {
            UserBottomBar(
                currentRoute = currentRoute,
                onHome = { navController.navigateTopLevel(Routes.HOME) },
                onLists = { navController.navigateTopLevel(Routes.LISTS) },
                onScan = { navController.navigate(Routes.scanner()) },
                onHistory = { navController.navigateTopLevel(Routes.history()) },
                onProfile = { navController.navigateTopLevel(Routes.PROFILE) },
            )
        }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )

        // Cubre toda la app mientras esté bloqueada (huella/rostro/PIN).
        if (state.locked) {
            LockScreen()
        }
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

/** Cambio entre pestañas (Inicio / Historial): no apila pantallas repetidas. */
private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { inclusive = route == Routes.HOME }
        launchSingleTop = true
    }
}

/** Cambio de pestaña del administrador: el Panel es la raíz y no se apilan pantallas repetidas. */
private fun NavHostController.navigateAdminTab(route: String) {
    navigate(route) {
        popUpTo(Routes.ADMIN_HOME) { inclusive = route == Routes.ADMIN_HOME }
        launchSingleTop = true
    }
}

/** Navega y borra todo el historial: con Atrás no se puede volver a la pantalla anterior. */
private fun NavHostController.navigateClearingStack(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
