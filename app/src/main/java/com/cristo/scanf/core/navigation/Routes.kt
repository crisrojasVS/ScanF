package com.cristo.scanf.core.navigation

/** Rutas de la app. Se irán completando conforme se agreguen las pantallas. */
object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CONTACT = "contact"

    // Usuario
    const val HOME = "home"
    const val SCANNER = "scanner"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val PRODUCT_DETAIL = "product/{barcode}"

    // Admin
    const val ADMIN_HOME = "admin_home"

    fun productDetail(barcode: String) = "product/$barcode"
}
