package com.cristo.scanf.features.profile.domain.usecase

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.profile.domain.repository.ProfileRepository
import javax.inject.Inject

class UpdateProfileUseCase @Inject constructor(private val repository: ProfileRepository) {
    suspend operator fun invoke(name: String, email: String): AppResult<Unit> =
        repository.updateProfile(name.trim(), email.trim())
}

class ChangePasswordUseCase @Inject constructor(private val repository: ProfileRepository) {
    suspend operator fun invoke(currentPassword: String, newPassword: String): AppResult<Unit> =
        repository.changePassword(currentPassword, newPassword)
}
