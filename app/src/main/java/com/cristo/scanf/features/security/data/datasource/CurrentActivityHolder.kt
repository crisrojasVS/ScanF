package com.cristo.scanf.features.security.data.datasource

import androidx.fragment.app.FragmentActivity
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

/** Guarda la actividad visible: BiometricPrompt necesita una para mostrar su diálogo. */
@Singleton
class CurrentActivityHolder @Inject constructor() {
    private var ref: WeakReference<FragmentActivity>? = null

    val activity: FragmentActivity? get() = ref?.get()

    fun set(activity: FragmentActivity) {
        ref = WeakReference(activity)
    }

    fun clear(activity: FragmentActivity) {
        if (ref?.get() === activity) ref = null
    }
}
