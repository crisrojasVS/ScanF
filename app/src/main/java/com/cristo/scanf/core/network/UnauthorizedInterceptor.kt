package com.cristo.scanf.core.network

import com.cristo.scanf.core.session.SessionDataCleaner
import com.cristo.scanf.core.session.SessionEvents
import com.cristo.scanf.core.session.SessionStorage
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Si la API responde 401 a una petición que llevaba token (sesión vencida o inválida),
 * limpia la sesión y avisa para volver al Login. Un 401 de /auth/login (credenciales
 * incorrectas) no pasa por aquí porque esa petición no lleva token.
 */
@Singleton
class UnauthorizedInterceptor @Inject constructor(
    private val sessionStorage: SessionStorage,
    private val sessionEvents: SessionEvents,
    private val dataCleaner: SessionDataCleaner,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code == 401 && chain.request().header("Authorization") != null) {
            runBlocking {
                sessionStorage.clear()
                dataCleaner.clearUserData()
            }
            sessionEvents.notifyUnauthorized()
        }
        return response
    }
}
