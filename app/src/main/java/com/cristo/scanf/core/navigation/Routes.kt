package com.cristo.scanf.core.navigation

/** Rutas de la app. Se irán completando conforme se agreguen las pantallas. */
object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CONTACT = "contact"

    // Usuario
    const val HOME = "home"
    const val SCANNER = "scanner?listId={listId}"
    const val LISTS = "lists"
    const val LIST_DETAIL = "lists/{listId}"
    const val HISTORY = "history?favorites={favorites}"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "profile/edit"
    const val NOTIFICATIONS = "notifications"
    const val MY_REPORTS = "reports"
    const val PRODUCT_DETAIL = "product/{barcode}"

    // Admin (todas las rutas de admin empiezan con "admin")
    const val ADMIN_HOME = "admin_home"
    const val ADMIN_REPORTS = "admin_reports"
    const val ADMIN_USERS = "admin_users"
    const val ADMIN_PRODUCTS = "admin_products"
    const val ADMIN_MESSAGES = "admin_messages"
    const val ADMIN_PRODUCT_FORM = "admin_product_form?productId={productId}"

    /** Rutas visibles sin sesión. */
    val GUEST_ROUTES = setOf(LOGIN, REGISTER, CONTACT)

    /** Rutas que una sesión ya iniciada no debe ver. */
    val AUTH_ROUTES = setOf(SPLASH, LOGIN, REGISTER)

    fun isAdminRoute(route: String?): Boolean = route?.startsWith("admin") == true

    fun productDetail(barcode: String) = "product/$barcode"

    fun listDetail(listId: Int) = "lists/$listId"

    /** Sin id: producto nuevo. Con id: edición. */
    fun adminProductForm(productId: Int? = null) = "admin_product_form?productId=${productId ?: -1}"

    /** Sin listId: escanea y abre la ficha. Con listId: agrega cada producto a esa lista. */
    fun scanner(listId: Int? = null) = "scanner?listId=${listId ?: -1}"

    fun history(onlyFavorites: Boolean = false) = "history?favorites=$onlyFavorites"
}
