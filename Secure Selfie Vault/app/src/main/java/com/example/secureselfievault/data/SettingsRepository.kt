package com.example.secureselfievault.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.secureselfievault.core.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "vault_settings")

class SettingsRepository(private val context: Context) {

    private val lockTimeoutKey = longPreferencesKey(Constants.PREFS_LOCK_TIMEOUT)

    val lockTimeoutSeconds: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[lockTimeoutKey] ?: Constants.DEFAULT_LOCK_TIMEOUT_SECONDS
    }

    suspend fun setLockTimeout(seconds: Long) {
        context.dataStore.edit { it[lockTimeoutKey] = seconds }
    }
}
