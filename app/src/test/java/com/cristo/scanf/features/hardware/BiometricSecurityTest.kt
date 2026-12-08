package com.cristo.scanf.features.hardware

import com.cristo.scanf.core.preferences.AppPreferences
import com.cristo.scanf.features.security.data.repository.AppLockImpl
import com.cristo.scanf.features.security.domain.model.BiometricAvailability
import com.cristo.scanf.features.security.domain.model.BiometricResult
import com.cristo.scanf.features.security.domain.model.allowsProceeding
import com.cristo.scanf.features.security.domain.repository.AppLock
import com.cristo.scanf.features.security.domain.repository.BiometricRepository
import com.cristo.scanf.features.security.domain.usecase.AuthenticateUseCase
import com.cristo.scanf.features.security.domain.usecase.SetBiometricLockUseCase
import com.cristo.scanf.features.security.domain.usecase.UnlockAppUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeBiometricRepository(
    var availability: BiometricAvailability = BiometricAvailability.AVAILABLE,
    var result: BiometricResult = BiometricResult.Success,
) : BiometricRepository {
    var prompts = 0
    override fun availability() = availability
    override suspend fun authenticate(title: String, subtitle: String): BiometricResult {
        prompts++
        return result
    }
}

private class FakePreferences : AppPreferences {
    private val biometric = MutableStateFlow(false)
    override val biometricLockEnabled: Flow<Boolean> = biometric
    override suspend fun setBiometricLockEnabled(enabled: Boolean) { biometric.value = enabled }
}

private class FakeAppLock : AppLock {
    override val isLocked: Flow<Boolean> = MutableStateFlow(true)
    var unlocked = false
    override fun markUnlocked() { unlocked = true }
}

class BiometricSecurityTest {

    // --- Biometría ---------------------------------------------------------

    @Test
    fun `autenticar sin hardware no muestra el dialogo y permite continuar`() = runTest {
        val repo = FakeBiometricRepository(availability = BiometricAvailability.NONE_ENROLLED)
        val result = AuthenticateUseCase(repo)()
        assertEquals(BiometricResult.Unavailable, result)
        assertEquals(0, repo.prompts)
        assertTrue(result.allowsProceeding)
    }

    @Test
    fun `autenticar cancelado no permite continuar`() = runTest {
        val repo = FakeBiometricRepository(result = BiometricResult.Cancelled)
        val result = AuthenticateUseCase(repo)()
        assertEquals(1, repo.prompts)
        assertFalse(result.allowsProceeding)
    }

    @Test
    fun `desbloquear con exito marca la app como desbloqueada`() = runTest {
        val lock = FakeAppLock()
        UnlockAppUseCase(AuthenticateUseCase(FakeBiometricRepository()), lock)()
        assertTrue(lock.unlocked)
    }

    @Test
    fun `desbloquear cancelado deja la app bloqueada`() = runTest {
        val lock = FakeAppLock()
        UnlockAppUseCase(AuthenticateUseCase(FakeBiometricRepository(result = BiometricResult.Cancelled)), lock)()
        assertFalse(lock.unlocked)
    }

    @Test
    fun `activar bloqueo guarda la preferencia solo si se autentica`() = runTest {
        val prefs = FakePreferences()
        SetBiometricLockUseCase(FakeBiometricRepository(result = BiometricResult.Cancelled), prefs)(true)
        assertFalse(prefs.biometricLockEnabled.first())

        SetBiometricLockUseCase(FakeBiometricRepository(), prefs)(true)
        assertTrue(prefs.biometricLockEnabled.first())
    }

    @Test
    fun `activar bloqueo sin huella registrada devuelve no disponible y no guarda`() = runTest {
        val prefs = FakePreferences()
        val result = SetBiometricLockUseCase(
            FakeBiometricRepository(availability = BiometricAvailability.NO_HARDWARE),
            prefs,
        )(true)
        assertEquals(BiometricResult.Unavailable, result)
        assertFalse(prefs.biometricLockEnabled.first())
    }

    @Test
    fun `la app se vuelve a bloquear tras un minuto en segundo plano`() {
        assertFalse(AppLockImpl.shouldRelock(10_000))
        assertTrue(AppLockImpl.shouldRelock(AppLockImpl.RELOCK_AFTER_MS))
    }

}
