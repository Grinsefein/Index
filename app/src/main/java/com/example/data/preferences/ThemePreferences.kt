package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.sync.SelfHostedSyncConfig
import com.example.data.sync.SyncMode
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
    private val keySyncMode = stringPreferencesKey("sync_mode")
    private val keySyncUrl = stringPreferencesKey("sync_url")
    private val keySyncUser = stringPreferencesKey("sync_user")
    private val keySyncSecret = stringPreferencesKey("sync_secret")
    private val keyLastSyncAt = stringPreferencesKey("last_sync_at")
    private val keyLastSyncSummary = stringPreferencesKey("last_sync_summary")
    private val keyLastSyncError = stringPreferencesKey("last_sync_error")

    val darkModeOverride: Flow<Boolean?> = context.dataStore.data.map { prefs ->
        if (prefs[keyHasThemeOverride] == true) prefs[keyDarkMode] else null
    }

    val dynamicColorEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyDynamicColor] ?: false
    }

    val compactDensity: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyCompactDensity] ?: false
    }

    val syncConfig: Flow<SelfHostedSyncConfig> = context.dataStore.data.map { prefs ->
        val mode = runCatching { SyncMode.valueOf(prefs[keySyncMode] ?: SyncMode.LOCAL_ONLY.name) }
            .getOrDefault(SyncMode.LOCAL_ONLY)
        SelfHostedSyncConfig(
            mode = mode,
            serverUrl = prefs[keySyncUrl].orEmpty(),
            username = prefs[keySyncUser].orEmpty(),
            secret = prefs[keySyncSecret].orEmpty(),
            lastSyncAt = prefs[keyLastSyncAt].orEmpty(),
            lastSyncSummary = prefs[keyLastSyncSummary].orEmpty(),
            lastSyncError = prefs[keyLastSyncError].orEmpty(),
        )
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

    suspend fun saveSyncConfig(mode: SyncMode, url: String, username: String, secret: String) {
        context.dataStore.edit { prefs ->
            prefs[keySyncMode] = mode.name
            prefs[keySyncUrl] = url.trim()
            prefs[keySyncUser] = username.trim()
            prefs[keySyncSecret] = secret
            prefs.remove(keyLastSyncError)
        }
    }

    suspend fun updateSyncStatus(lastSyncAt: String, summary: String, error: String) {
        context.dataStore.edit { prefs ->
            if (lastSyncAt.isNotEmpty()) prefs[keyLastSyncAt] = lastSyncAt
            prefs[keyLastSyncSummary] = summary
            prefs[keyLastSyncError] = error
        }
    }

    suspend fun clearSyncConfig() {
        context.dataStore.edit { prefs ->
            prefs[keySyncMode] = SyncMode.LOCAL_ONLY.name
            prefs.remove(keySyncUrl)
            prefs.remove(keySyncUser)
            prefs.remove(keySyncSecret)
            prefs.remove(keyLastSyncAt)
            prefs.remove(keyLastSyncSummary)
            prefs.remove(keyLastSyncError)
        }
    }
}
