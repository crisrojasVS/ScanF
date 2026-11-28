package com.cristo.scanf.features.profile.data.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.common.onSuccess
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.core.session.SessionStorage
import com.cristo.scanf.features.profile.data.remote.ChangePasswordRequestDto
import com.cristo.scanf.features.profile.data.remote.ProfileApi
import com.cristo.scanf.features.profile.data.remote.UpdateProfileRequestDto
import com.cristo.scanf.features.profile.domain.repository.ProfileRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val api: ProfileApi,
    private val sessionStorage: SessionStorage,
) : ProfileRepository {

    override suspend fun updateProfile(name: String, email: String): AppResult<Unit> =
        safeApiCall { api.updateProfile(UpdateProfileRequestDto(name, email)) }
            .onSuccess { updated ->
                // La sesión guardada se actualiza para que Inicio y Perfil muestren el nombre nuevo.
                sessionStorage.getSession()?.let { current ->
                    sessionStorage.save(current.copy(name = updated.name, email = updated.email))
                }
            }
            .map { }

    override suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit> =
        safeApiCall { api.changePassword(ChangePasswordRequestDto(currentPassword, newPassword)) }
}
