package com.cristo.scanf.features.profile.domain.repository

import com.cristo.scanf.core.common.AppResult

interface ProfileRepository {
    /** Actualiza nombre y correo en el servidor y en la sesión guardada. */
    suspend fun updateProfile(name: String, email: String): AppResult<Unit>

    suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit>
}
