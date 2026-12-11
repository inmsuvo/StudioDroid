package com.studiodroid.ide.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "studiodroid_settings",
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

@Immutable
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val editorFontSizeSp: Int = 13,
    val wordWrap: Boolean = false,
    val autosaveEnabled: Boolean = true,
    val activeProjectId: Long? = null,
    val githubClientId: String = "",
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val EDITOR_FONT_SIZE_SP = intPreferencesKey("editor_font_size_sp")
        val WORD_WRAP = booleanPreferencesKey("word_wrap")
        val AUTOSAVE_ENABLED = booleanPreferencesKey("autosave_enabled")
        val ACTIVE_PROJECT_ID = longPreferencesKey("active_project_id")
        val GITHUB_CLIENT_ID = stringPreferencesKey("github_client_id")
    }

    val settingsFlow: Flow<UserSettings> = context.studioDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
            val themeMode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.SYSTEM
            UserSettings(
                themeMode = themeMode,
                dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
                editorFontSizeSp = (prefs[Keys.EDITOR_FONT_SIZE_SP] ?: 13).coerceIn(10, 24),
                wordWrap = prefs[Keys.WORD_WRAP] ?: false,
                autosaveEnabled = prefs[Keys.AUTOSAVE_ENABLED] ?: true,
                activeProjectId = prefs[Keys.ACTIVE_PROJECT_ID],
                githubClientId = prefs[Keys.GITHUB_CLIENT_ID] ?: "",
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.studioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setEditorFontSizeSp(sizeSp: Int) {
        context.studioDataStore.edit { it[Keys.EDITOR_FONT_SIZE_SP] = sizeSp.coerceIn(10, 24) }
    }

    suspend fun setWordWrap(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.WORD_WRAP] = enabled }
    }

    suspend fun setAutosaveEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTOSAVE_ENABLED] = enabled }
    }

    suspend fun setActiveProjectId(projectId: Long?) {
        context.studioDataStore.edit { prefs ->
            if (projectId == null) {
                prefs.remove(Keys.ACTIVE_PROJECT_ID)
            } else {
                prefs[Keys.ACTIVE_PROJECT_ID] = projectId
            }
        }
    }

    suspend fun setGithubClientId(clientId: String) {
        context.studioDataStore.edit { it[Keys.GITHUB_CLIENT_ID] = clientId.trim() }
    }
}
