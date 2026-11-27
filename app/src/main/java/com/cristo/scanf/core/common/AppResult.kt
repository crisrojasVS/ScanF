package com.cristo.scanf.core.common

/**
 * Resultado de una operación de dominio. Los errores de red/servidor se convierten
 * aquí para que la UI nunca vea excepciones ni DTOs.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
    /** Sin conexión o servidor inalcanzable. */
    data object Network : AppError

    /** 401: token inválido o expirado. Debe regresar al Login. */
    data object Unauthorized : AppError

    /** 403: el rol no tiene permiso. */
    data object Forbidden : AppError

    /** 404. */
    data object NotFound : AppError

    /** Error de negocio devuelto por el servidor (400, 409, 422...). */
    data class Server(val code: Int, val message: String) : AppError

    data class Unknown(val message: String? = null) : AppError
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(data)
    return this
}

inline fun <T> AppResult<T>.onFailure(action: (AppError) -> Unit): AppResult<T> {
    if (this is AppResult.Failure) action(error)
    return this
}

/** Mensaje legible para mostrar en la UI. */
fun AppError.toMessage(): String = when (this) {
    AppError.Network -> "Sin conexión. Revisa tu internet e inténtalo de nuevo."
    AppError.Unauthorized -> "Tu sesión expiró. Inicia sesión de nuevo."
    AppError.Forbidden -> "No tienes permiso para realizar esta acción."
    AppError.NotFound -> "No se encontró el recurso solicitado."
    is AppError.Server -> message
    is AppError.Unknown -> message ?: "Ocurrió un error inesperado."
}
