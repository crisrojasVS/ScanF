package com.cristo.scanf.core.network

import com.cristo.scanf.core.session.SessionStorage
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/** Añade Authorization: Bearer <token> a cada petición cuando hay sesión. */
@Singleton
class AuthInterceptor @Inject constructor(
    private val sessionStorage: SessionStorage,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        // OkHttp ejecuta esto en un hilo de red, por eso es válido bloquear aquí.
        val token = runBlocking { sessionStorage.getToken() }
        val request = if (token.isNullOrBlank()) {
            original
        } else {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}
