package com.cristo.scanf.features.profile.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.PUT

@Serializable
data class UpdateProfileRequestDto(val name: String, val email: String)

@Serializable
data class ProfileDto(
    val id: Int,
    val name: String,
    val email: String,
    val role: String = "user",
)

@Serializable
data class ChangePasswordRequestDto(val currentPassword: String, val newPassword: String)

interface ProfileApi {

    @PUT("users/me")
    suspend fun updateProfile(@Body body: UpdateProfileRequestDto): ProfileDto

    @PUT("users/me/password")
    suspend fun changePassword(@Body body: ChangePasswordRequestDto)
}
