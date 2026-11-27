package com.cristo.scanf.features.auth.data.mapper

import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.core.session.UserSession
import com.cristo.scanf.features.auth.data.remote.dto.LoginResponseDto

/** Convierte la respuesta del login en la sesión de dominio. El DTO no sale de data/. */
fun LoginResponseDto.toSession(): UserSession = UserSession(
    token = token,
    userId = user.id,
    name = user.name,
    email = user.email,
    role = UserRole.fromValue(user.role),
)
