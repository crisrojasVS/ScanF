package com.cristo.scanf.features.auth.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequestDto(
    val name: String,
    val email: String,
    val password: String,
)

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
)

@Serializable
data class UserDto(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
)

@Serializable
data class LoginResponseDto(
    val token: String,
    val expiresIn: Long = 0,
    val user: UserDto,
)
