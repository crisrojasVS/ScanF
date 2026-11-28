package com.cristo.scanf.features

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.auth.domain.usecase.LoginUseCase
import com.cristo.scanf.features.auth.domain.usecase.RegisterUseCase
import com.cristo.scanf.features.auth.presentation.login.LoginViewModel
import com.cristo.scanf.features.auth.presentation.register.RegisterViewModel
import com.cristo.scanf.features.lists.domain.model.ShoppingList
import com.cristo.scanf.features.lists.domain.usecase.CreateListUseCase
import com.cristo.scanf.features.lists.domain.usecase.DeleteListUseCase
import com.cristo.scanf.features.lists.domain.usecase.GetListsUseCase
import com.cristo.scanf.features.lists.presentation.ListsViewModel
import com.cristo.scanf.testutil.FakeAuthRepository
import com.cristo.scanf.testutil.FakeListsRepository
import com.cristo.scanf.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private fun viewModel() = LoginViewModel(LoginUseCase(repository))

    @Test
    fun `correo vacio muestra error y no llama al servidor`() {
        val vm = viewModel()
        vm.onPasswordChange("User123!")

        vm.onLoginClick()

        assertEquals("Ingresa tu correo", vm.uiState.value.emailError)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `correo con formato incorrecto muestra error`() {
        val vm = viewModel()
        vm.onEmailChange("no-es-correo")
        vm.onPasswordChange("User123!")

        vm.onLoginClick()

        assertEquals("Correo no válido", vm.uiState.value.emailError)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `contrasena vacia muestra error`() {
        val vm = viewModel()
        vm.onEmailChange("user@scanf.com")

        vm.onLoginClick()

        assertEquals("Ingresa tu contraseña", vm.uiState.value.passwordError)
        assertNull(vm.uiState.value.emailError)
    }

    @Test
    fun `login correcto termina la carga sin errores`() {
        val vm = viewModel()
        vm.onEmailChange("user@scanf.com")
        vm.onPasswordChange("User123!")

        vm.onLoginClick()

        assertEquals(listOf("login"), repository.calls)
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `error del servidor se muestra en la interfaz`() {
        repository.loginResult = AppResult.Failure(AppError.Server(401, "Correo o contraseña incorrectos"))
        val vm = viewModel()
        vm.onEmailChange("user@scanf.com")
        vm.onPasswordChange("mala")

        vm.onLoginClick()

        assertEquals("Correo o contraseña incorrectos", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `sin conexion se muestra un mensaje legible`() {
        repository.loginResult = AppResult.Failure(AppError.Network)
        val vm = viewModel()
        vm.onEmailChange("user@scanf.com")
        vm.onPasswordChange("User123!")

        vm.onLoginClick()

        assertNotNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.errorMessage!!.contains("conexión"))
    }

    @Test
    fun `escribir en un campo limpia el error anterior`() {
        val vm = viewModel()
        vm.onLoginClick()
        assertNotNull(vm.uiState.value.emailError)

        vm.onEmailChange("a")

        assertNull(vm.uiState.value.emailError)
    }
}

class RegisterViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private fun viewModel() = RegisterViewModel(RegisterUseCase(repository))

    @Test
    fun `contrasenas distintas muestran error de confirmacion`() {
        val vm = viewModel()
        vm.onNameChange("Ana López")
        vm.onEmailChange("ana@correo.com")
        vm.onPasswordChange("secreto1")
        vm.onConfirmChange("otra-cosa")

        vm.onRegisterClick()

        assertEquals("Las contraseñas no coinciden", vm.uiState.value.confirmError)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `contrasena corta muestra el minimo de caracteres`() {
        val vm = viewModel()
        vm.onNameChange("Ana López")
        vm.onEmailChange("ana@correo.com")
        vm.onPasswordChange("123")
        vm.onConfirmChange("123")

        vm.onRegisterClick()

        assertEquals("Mínimo 6 caracteres", vm.uiState.value.passwordError)
    }

    @Test
    fun `registro valido llama a registrar y luego a iniciar sesion`() {
        val vm = viewModel()
        vm.onNameChange("Ana López")
        vm.onEmailChange("ana@correo.com")
        vm.onPasswordChange("secreto1")
        vm.onConfirmChange("secreto1")

        vm.onRegisterClick()

        assertEquals(listOf("register", "login"), repository.calls)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `correo repetido muestra el mensaje del servidor`() {
        repository.registerResult = AppResult.Failure(AppError.Server(409, "El correo ya está registrado"))
        val vm = viewModel()
        vm.onNameChange("Ana López")
        vm.onEmailChange("ana@correo.com")
        vm.onPasswordChange("secreto1")
        vm.onConfirmChange("secreto1")

        vm.onRegisterClick()

        assertEquals("El correo ya está registrado", vm.uiState.value.errorMessage)
    }
}

class ListsViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = FakeListsRepository()
    private fun viewModel() = ListsViewModel(
        GetListsUseCase(repository),
        CreateListUseCase(repository),
        DeleteListUseCase(repository),
    )

    @Test
    fun `al refrescar muestra las listas del servidor`() {
        repository.lists += ShoppingList(1, "Compra de la semana", itemCount = 3, checkedCount = 1)
        val vm = viewModel()

        vm.refresh()

        assertEquals(1, vm.uiState.value.lists.size)
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `si falla la red muestra el error y deja de cargar`() {
        repository.failure = AppResult.Failure(AppError.Network)
        val vm = viewModel()

        vm.refresh()

        assertFalse(vm.uiState.value.isLoading)
        assertNotNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.lists.isEmpty())
    }

    @Test
    fun `crear una lista sin nombre muestra error`() {
        val vm = viewModel()
        vm.onCreateClick()

        vm.onCreateConfirm()

        assertEquals("Escribe un nombre", vm.uiState.value.newNameError)
        assertTrue(repository.lists.isEmpty())
    }

    @Test
    fun `crear una lista la agrega al inicio y cierra el dialogo`() {
        repository.lists += ShoppingList(1, "Vieja", 0, 0)
        val vm = viewModel()
        vm.refresh()
        vm.onCreateClick()
        vm.onNewNameChange("Fiesta")

        vm.onCreateConfirm()

        assertEquals("Fiesta", vm.uiState.value.lists.first().name)
        assertFalse(vm.uiState.value.showCreateDialog)
    }

    @Test
    fun `eliminar una lista la quita de la pantalla`() {
        repository.lists += ShoppingList(1, "Compra", 0, 0)
        val vm = viewModel()
        vm.refresh()

        vm.onDeleteRequest(vm.uiState.value.lists.first())
        vm.onDeleteConfirm()

        assertTrue(vm.uiState.value.lists.isEmpty())
        assertNull(vm.uiState.value.deleteTarget)
    }
}
