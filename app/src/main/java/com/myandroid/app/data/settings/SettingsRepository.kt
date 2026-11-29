package com.myandroid.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myandroid.app.engine.theme.BuiltInThemes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Eine kleine Datei auf dem Handy ("settings"), in der die Einstellungen liegen.
// "by preferencesDataStore" sorgt dafür, dass es davon nur EINE gibt.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Liest und speichert die App-Einstellungen dauerhaft.
 * Der Rest der App fragt nur hier – so bleibt das Speichern an einer Stelle.
 */
class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
    }

    /** Die aktuellen Einstellungen. Ändert sich etwas, kommt automatisch ein neuer Wert. */
    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            // Wenn die Datei nicht lesbar ist, mit Standardwerten weitermachen statt abzustürzen.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppSettings(
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { saved -> ThemeMode.entries.firstOrNull { it.name == saved } }
                    ?: ThemeMode.SYSTEM,
                activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: BuiltInThemes.DEFAULT_ID,
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setActiveTheme(themeId: String) {
        dataStore.edit { it[Keys.ACTIVE_THEME_ID] = themeId }
    }
}
