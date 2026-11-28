package com.cristo.scanf.features.auth

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.auth.domain.usecase.LoginUseCase
import com.cristo.scanf.features.auth.domain.usecase.LogoutUseCase
import com.cristo.scanf.features.auth.domain.usecase.RegisterUseCase
import com.cristo.scanf.features.notifications.domain.usecase.UnregisterDeviceUseCase
import com.cristo.scanf.testutil.FakeAuthRepository
import com.cristo.scanf.testutil.FakeDeviceRepository
import com.cristo.scanf.testutil.testSession
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthUseCasesTest {

    private val repository = FakeAuthRepository()

    @Test
    fun `login recorta el correo antes de llamar al repositorio`() = runTest {
        val result = LoginUseCase(repository)("  user@scanf.com  ", "User123!")

        assertEquals("user@scanf.com", repository.lastLoginEmail)
        assertEquals(AppResult.Success(testSession), result)
    }

    @Test
    fun `login devuelve el error del servidor sin transformarlo`() = runTest {
        val error = AppResult.Failure(AppError.Server(401, "Correo o contraseña incorrectos"))
        repository.loginResult = error

        val result = LoginUseCase(repository)("user@scanf.com", "mala")

        assertEquals(error, result)
    }

    @Test
    fun `registro exitoso inicia sesion automaticamente`() = runTest {
        val result = RegisterUseCase(repository)(" Ana ", "ana@correo.com", "secreto1")

        assertEquals(listOf("register", "login"), repository.calls)
        assertEquals("Ana", repository.lastRegisterName)
        assertTrue(result is AppResult.Success)
    }

    @Test
    fun `registro fallido no intenta iniciar sesion`() = runTest {
        repository.registerResult = AppResult.Failure(AppError.Server(409, "El correo ya existe"))

        val result = RegisterUseCase(repository)("Ana", "ana@correo.com", "secreto1")

        assertEquals(listOf("register"), repository.calls)
        assertEquals(AppResult.Failure(AppError.Server(409, "El correo ya existe")), result)
    }

    @Test
    fun `logout desasocia el dispositivo ANTES de cerrar la sesion`() = runTest {
        val log = mutableListOf<String>()
        val authRepository = object : com.cristo.scanf.features.auth.domain.repository.AuthRepository by repository {
            override suspend fun logout() {
                log += "logout"
            }
        }
        val unregister = UnregisterDeviceUseCase(FakeDeviceRepository(log))

        LogoutUseCase(authRepository, unregister)()

        assertEquals(listOf("unregisterDevice", "logout"), log)
    }
}
