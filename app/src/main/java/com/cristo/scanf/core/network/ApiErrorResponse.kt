package com.cristo.scanf.core.network

import kotlinx.serialization.Serializable

/** Formato de error de la API: { "error": { "code", "message" } }. */
@Serializable
data class ApiErrorResponse(val error: ApiErrorBody? = null)

@Serializable
data class ApiErrorBody(
    val code: String? = null,
    val message: String? = null,
)
