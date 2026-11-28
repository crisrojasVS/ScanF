package com.cristo.scanf.core.network

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException

private val errorJson = Json { ignoreUnknownKeys = true }

/**
 * Ejecuta una llamada de Retrofit y convierte excepciones en [AppResult.Failure].
 * Los repositorios en data/ la usan para que ViewModels y UI nunca vean excepciones.
 */
suspend fun <T> safeApiCall(block: suspend () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    AppResult.Failure(e.toAppError())
} catch (e: IOException) {
    AppResult.Failure(AppError.Network)
} catch (e: Exception) {
    AppResult.Failure(AppError.Unknown(e.message))
}

private fun HttpException.toAppError(): AppError {
    val body = runCatching {
        response()?.errorBody()?.string()?.let { errorJson.decodeFromString<ApiErrorResponse>(it) }
    }.getOrNull()?.error

    val message = body?.message ?: "Error del servidor (${code()})"

    return when (code()) {
        // Credenciales incorrectas en login: se muestra el mensaje del servidor.
        401 -> if (body?.code == "INVALID_CREDENTIALS") {
            AppError.Server(401, message)
        } else {
            AppError.Unauthorized
        }
        403 -> AppError.Forbidden
        404 -> if (body?.message != null) AppError.Server(404, message) else AppError.NotFound
        else -> AppError.Server(code(), message)
    }
}
