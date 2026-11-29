package com.myandroid.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myandroid.app.engine.theme.BuiltInThemes
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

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
        val ANIMATION_SCALE = floatPreferencesKey("animation_scale")
        val APP_OPEN_ANIMATION = stringPreferencesKey("app_open_animation")
        val CALENDAR_WIDGET = booleanPreferencesKey("calendar_widget")
        val WEATHER_WIDGET = booleanPreferencesKey("weather_widget")
    }

    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
        this?.let { saved -> enumValues<T>().firstOrNull { it.name == saved } } ?: default

    /** Die aktuellen Einstellungen. Ändert sich etwas, kommt automatisch ein neuer Wert. */
    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            // Wenn die Datei nicht lesbar ist, mit Standardwerten weitermachen statt abzustürzen.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppSettings(
                themeMode = prefs[Keys.THEME_MODE].toEnum(ThemeMode.SYSTEM),
                activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: BuiltInThemes.DEFAULT_ID,
                animationScale = prefs[Keys.ANIMATION_SCALE] ?: 1f,
                appOpenAnimation = prefs[Keys.APP_OPEN_ANIMATION].toEnum(AppOpenAnimation.SCALE),
                calendarWidget = prefs[Keys.CALENDAR_WIDGET] ?: false,
                weatherWidget = prefs[Keys.WEATHER_WIDGET] ?: false,
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setActiveTheme(themeId: String) {
        dataStore.edit { it[Keys.ACTIVE_THEME_ID] = themeId }
    }

    suspend fun setAnimationScale(scale: Float) {
        dataStore.edit { it[Keys.ANIMATION_SCALE] = scale }
    }

    suspend fun setAppOpenAnimation(animation: AppOpenAnimation) {
        dataStore.edit { it[Keys.APP_OPEN_ANIMATION] = animation.name }
    }

    suspend fun setCalendarWidget(enabled: Boolean) {
        dataStore.edit { it[Keys.CALENDAR_WIDGET] = enabled }
    }

    suspend fun setWeatherWidget(enabled: Boolean) {
        dataStore.edit { it[Keys.WEATHER_WIDGET] = enabled }
    }

    // ---------- Sicherung ----------

    /** Alle Einstellungen als JSON (für die Sicherung). */
    suspend fun exportJson(): JSONObject {
        val s = settings.first()
        return JSONObject()
            .put("themeMode", s.themeMode.name)
            .put("activeThemeId", s.activeThemeId)
            .put("animationScale", s.animationScale.toDouble())
            .put("appOpenAnimation", s.appOpenAnimation.name)
            .put("calendarWidget", s.calendarWidget)
            .put("weatherWidget", s.weatherWidget)
    }

    /** Stellt Einstellungen aus einer Sicherung wieder her. Fehlende Werte bleiben, wie sie sind. */
    suspend fun importJson(json: JSONObject) {
        dataStore.edit { prefs ->
            json.optString("themeMode").takeIf { it.isNotEmpty() }?.let { prefs[Keys.THEME_MODE] = it }
            json.optString("activeThemeId").takeIf { it.isNotEmpty() }?.let { prefs[Keys.ACTIVE_THEME_ID] = it }
            if (json.has("animationScale")) prefs[Keys.ANIMATION_SCALE] = json.getDouble("animationScale").toFloat()
            json.optString("appOpenAnimation").takeIf { it.isNotEmpty() }?.let { prefs[Keys.APP_OPEN_ANIMATION] = it }
            if (json.has("calendarWidget")) prefs[Keys.CALENDAR_WIDGET] = json.getBoolean("calendarWidget")
            if (json.has("weatherWidget")) prefs[Keys.WEATHER_WIDGET] = json.getBoolean("weatherWidget")
        }
    }
}
