package com.cristo.scanf.features.auth.data.remote

import com.cristo.scanf.features.auth.data.remote.dto.LoginRequestDto
import com.cristo.scanf.features.auth.data.remote.dto.LoginResponseDto
import com.cristo.scanf.features.auth.data.remote.dto.RegisterRequestDto
import com.cristo.scanf.features.auth.data.remote.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): UserDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): LoginResponseDto

    @POST("auth/logout")
    suspend fun logout()
}
