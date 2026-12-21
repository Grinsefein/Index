package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kinbook_prefs")

class ThemePreferences(private val context: Context) {
    private val keyDarkMode = booleanPreferencesKey("dark_mode")
    private val keyHasThemeOverride = booleanPreferencesKey("has_theme_override")
    private val keyDynamicColor = booleanPreferencesKey("dynamic_color")
    private val keyCompactDensity = booleanPreferencesKey("compact_density")
    private val keyPasscodeHash = stringPreferencesKey("passcode_hash")
    private val keyPasscodeEnabled = booleanPreferencesKey("passcode_enabled")

    val darkModeOverride: Flow<Boolean?> = context.dataStore.data.map { prefs ->
        if (prefs[keyHasThemeOverride] == true) prefs[keyDarkMode] else null
    }

    val dynamicColorEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyDynamicColor] ?: false
    }

    val compactDensity: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyCompactDensity] ?: false
    }

    val passcodeEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyPasscodeEnabled] ?: false
    }

    val passcodeHash: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[keyPasscodeHash]
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyHasThemeOverride] = true
            prefs[keyDarkMode] = enabled
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyDynamicColor] = enabled
        }
    }

    suspend fun setCompactDensity(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyCompactDensity] = enabled
        }
    }

    suspend fun setPasscode(enabled: Boolean, hash: String?) {
        context.dataStore.edit { prefs ->
            prefs[keyPasscodeEnabled] = enabled
            if (hash != null) prefs[keyPasscodeHash] = hash else prefs.remove(keyPasscodeHash)
        }
    }
}
