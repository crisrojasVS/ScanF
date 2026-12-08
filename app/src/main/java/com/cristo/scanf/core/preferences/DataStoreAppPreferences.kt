package com.cristo.scanf.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.preferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "scanf_preferences")

@Singleton
class DataStoreAppPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) : AppPreferences {

    private object Keys {
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
    }

    override val biometricLockEnabled: Flow<Boolean> =
        context.preferencesDataStore.data.map { it[Keys.BIOMETRIC_LOCK] ?: false }

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.preferencesDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }
}
