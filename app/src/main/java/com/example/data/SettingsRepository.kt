package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fm21_editor_settings")

data class EditorSettings(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val autoBackupEnabled: Boolean = true,
    val strictValidationEnabled: Boolean = true
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val AUTO_BACKUP = booleanPreferencesKey("auto_backup_enabled")
        val STRICT_VALIDATION = booleanPreferencesKey("strict_validation_enabled")
    }

    val settingsFlow: Flow<EditorSettings> = context.dataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME] ?: ThemePreference.DARK.name
            val theme = runCatching { ThemePreference.valueOf(themeName) }.getOrDefault(ThemePreference.DARK)
            EditorSettings(
                themePreference = theme,
                autoBackupEnabled = prefs[Keys.AUTO_BACKUP] ?: true,
                strictValidationEnabled = prefs[Keys.STRICT_VALIDATION] ?: true
            )
        }
        .catch { emit(EditorSettings()) }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP] = enabled }
    }

    suspend fun setStrictValidationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STRICT_VALIDATION] = enabled }
    }
}
