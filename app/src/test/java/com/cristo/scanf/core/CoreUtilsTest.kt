package com.cristo.scanf.core

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.Validators
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.common.toMessage
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.core.util.formatScanDate
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ValidatorsTest {

    @Test
    fun `correos validos e invalidos`() {
        assertTrue(Validators.isValidEmail("user@scanf.com"))
        assertTrue(Validators.isValidEmail("  ana.lopez+tag@correo.mx  "))
        assertFalse(Validators.isValidEmail(""))
        assertFalse(Validators.isValidEmail("sin-arroba.com"))
        assertFalse(Validators.isValidEmail("a@b"))
    }

    @Test
    fun `la contrasena necesita al menos 6 caracteres`() {
        assertFalse(Validators.isValidPassword("12345"))
        assertTrue(Validators.isValidPassword("123456"))
    }

    @Test
    fun `codigos de barras de 8 a 14 digitos`() {
        assertTrue(Validators.isValidBarcode("7613034626844")) // EAN-13
        assertTrue(Validators.isValidBarcode("12345678"))       // EAN-8
        assertFalse(Validators.isValidBarcode("1234567"))       // muy corto
        assertFalse(Validators.isValidBarcode("123456789012345")) // muy largo
        assertFalse(Validators.isValidBarcode("76130346abcde"))
    }
}

class AppResultTest {

    @Test
    fun `map transforma el exito y conserva el fallo`() {
        assertEquals(AppResult.Success(4), AppResult.Success(2).map { it * 2 })

        val failure: AppResult<Int> = AppResult.Failure(AppError.Network)
        assertEquals(AppResult.Failure(AppError.Network), failure.map { it * 2 })
    }

    @Test
    fun `los errores tienen mensajes legibles`() {
        assertTrue(AppError.Network.toMessage().contains("conexión"))
        assertTrue(AppError.Unauthorized.toMessage().contains("sesión"))
        assertEquals("Mensaje del servidor", AppError.Server(400, "Mensaje del servidor").toMessage())
    }
}

class SafeApiCallTest {

    private fun httpError(code: Int, body: String) = HttpException(
        Response.error<Any>(code, body.toResponseBody("application/json".toMediaType())),
    )

    @Test
    fun `una respuesta correcta se devuelve como exito`() = runTest {
        assertEquals(AppResult.Success("ok"), safeApiCall { "ok" })
    }

    @Test
    fun `un fallo de red se convierte en error de red`() = runTest {
        val result = safeApiCall<String> { throw IOException("sin internet") }

        assertEquals(AppResult.Failure(AppError.Network), result)
    }

    @Test
    fun `401 con token vencido se convierte en no autorizado`() = runTest {
        val result = safeApiCall<String> { throw httpError(401, """{"error":{"code":"TOKEN_EXPIRED","message":"x"}}""") }

        assertEquals(AppResult.Failure(AppError.Unauthorized), result)
    }

    @Test
    fun `401 de credenciales incorrectas conserva el mensaje del servidor`() = runTest {
        val body = """{"error":{"code":"INVALID_CREDENTIALS","message":"Correo o contraseña incorrectos"}}"""

        val result = safeApiCall<String> { throw httpError(401, body) }

        assertEquals(AppResult.Failure(AppError.Server(401, "Correo o contraseña incorrectos")), result)
    }

    @Test
    fun `403 se convierte en prohibido`() = runTest {
        val result = safeApiCall<String> { throw httpError(403, """{"error":{"code":"FORBIDDEN_ROLE","message":"x"}}""") }

        assertEquals(AppResult.Failure(AppError.Forbidden), result)
    }

    @Test
    fun `404 con mensaje usa el mensaje del servidor`() = runTest {
        val body = """{"error":{"code":"PRODUCT_NOT_FOUND","message":"Producto no encontrado"}}"""

        val result = safeApiCall<String> { throw httpError(404, body) }

        assertEquals(AppResult.Failure(AppError.Server(404, "Producto no encontrado")), result)
    }

    @Test
    fun `404 sin cuerpo se convierte en no encontrado`() = runTest {
        val result = safeApiCall<String> { throw httpError(404, "") }

        assertEquals(AppResult.Failure(AppError.NotFound), result)
    }

    @Test
    fun `500 conserva el codigo`() = runTest {
        val result = safeApiCall<String> { throw httpError(500, """{"error":{"code":"INTERNAL_ERROR","message":"Falla interna"}}""") }

        assertEquals(AppResult.Failure(AppError.Server(500, "Falla interna")), result)
    }
}

class DateFormatterTest {

    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-11-27T12:00:00Z").toEpochMilli()

    private fun millis(iso: String) = Instant.parse(iso).toEpochMilli()

    @Test
    fun `mismo dia dice Hoy`() {
        assertEquals("Hoy · 10:32", formatScanDate(millis("2026-11-27T10:32:00Z"), now, zone))
    }

    @Test
    fun `dia anterior dice Ayer`() {
        assertEquals("Ayer · 18:40", formatScanDate(millis("2026-11-26T18:40:00Z"), now, zone))
    }

    @Test
    fun `dentro de la semana muestra el dia con la hora`() {
        val text = formatScanDate(millis("2026-11-24T17:20:00Z"), now, zone)

        assertTrue(text.endsWith(" · 17:20"))
        assertFalse(text.startsWith("Hoy"))
        assertFalse(text.startsWith("Ayer"))
    }

    @Test
    fun `mas de una semana muestra la fecha completa`() {
        assertEquals("05/11/2026", formatScanDate(millis("2026-11-05T09:00:00Z"), now, zone))
    }

    @Test
    fun `una fecha invalida no muestra nada`() {
        assertEquals("", formatScanDate(0L, now, zone))
    }
}
