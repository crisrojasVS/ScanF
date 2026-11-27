package com.cristo.scanf.features.contact.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

@Serializable
data class ContactRequestDto(
    val name: String,
    val email: String,
    val subject: String,
    val message: String,
)

@Serializable
data class ContactResponseDto(
    val id: Int,
    val status: String,
)

interface ContactApi {

    @POST("contact")
    suspend fun sendMessage(@Body body: ContactRequestDto): ContactResponseDto
}
