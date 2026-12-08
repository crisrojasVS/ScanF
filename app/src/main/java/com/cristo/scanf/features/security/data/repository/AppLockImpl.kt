package com.cristo.scanf.features.security.data.repository

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.cristo.scanf.core.preferences.AppPreferences
import com.cristo.scanf.core.session.SessionStorage
import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.features.security.domain.model.BiometricAvailability
import com.cristo.scanf.features.security.domain.repository.AppLock
import com.cristo.scanf.features.security.domain.repository.BiometricRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

@Singleton
class AppLockImpl @Inject constructor(
    sessionStorage: SessionStorage,
    preferences: AppPreferences,
    private val biometric: BiometricRepository,
) : AppLock {

    /** Arranca bloqueada: al abrir la app en frío hay que verificar. */
    private val lockRequested = MutableStateFlow(true)
    private var backgroundedAt = 0L

    override val isLocked: Flow<Boolean> = combine(
        lockRequested,
        sessionStorage.session,
        preferences.biometricLockEnabled,
    ) { requested, session, userOptIn ->
        val required = session != null && (session.role == UserRole.ADMIN || userOptIn)
        // Si el teléfono no puede autenticar, no se bloquea (evita dejar a alguien fuera).
        requested && required && biometric.availability() == BiometricAvailability.AVAILABLE
    }

    init {
        Handler(Looper.getMainLooper()).post {
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    backgroundedAt = System.currentTimeMillis()
                }

                override fun onStart(owner: LifecycleOwner) {
                    val away = backgroundedAt
                    if (away != 0L && shouldRelock(System.currentTimeMillis() - away)) {
                        lockRequested.value = true
                    }
                    backgroundedAt = 0L
                }
            })
        }
    }

    override fun markUnlocked() {
        lockRequested.value = false
    }

    companion object {
        const val RELOCK_AFTER_MS = 60_000L

        /** true si estuvo en segundo plano el tiempo suficiente para volver a pedir verificación. */
        fun shouldRelock(awayMs: Long): Boolean = awayMs >= RELOCK_AFTER_MS
    }
}
