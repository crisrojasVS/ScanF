package com.cristo.scanf.core.session

/** Datos de la sesión activa. Se guardan detrás de [SessionStorage]. */
data class UserSession(
    val token: String,
    val userId: Int,
    val name: String,
    val email: String,
    val role: UserRole,
)
