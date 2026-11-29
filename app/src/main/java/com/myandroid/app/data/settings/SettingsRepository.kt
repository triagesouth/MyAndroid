package com.myandroid.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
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
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val ICON_SIZE = intPreferencesKey("icon_size_dp")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val HOME_STYLE = stringPreferencesKey("home_style")
        /** Uhr-Einstellungen, als JSON gespeichert */
        val CLOCK = stringPreferencesKey("clock")
        val AUTO_ADD_APPS = booleanPreferencesKey("auto_add_apps")
        val CC_HIDDEN = stringPreferencesKey("cc_hidden_tiles")
        val WORLD_CLOCK_ZONE = stringPreferencesKey("world_clock_zone")
        val WEATHER_PLACE = stringPreferencesKey("weather_place")
        val DRAWER_AS_LIST = booleanPreferencesKey("drawer_as_list")
        val DOCK_STYLE = stringPreferencesKey("dock_style")
        val ICON_PACK = stringPreferencesKey("icon_pack")
        val EXTRAS = stringPreferencesKey("launcher_extras")
    }

    /** Ein-/Aus-Schalter der Widgets – über ihre ID ansprechbar. */
    private val widgetKeys = mapOf(
        "calendar" to Keys.CALENDAR_WIDGET,
        "weather" to Keys.WEATHER_WIDGET,
        "battery" to booleanPreferencesKey("battery_widget"),
        "alarm" to booleanPreferencesKey("alarm_widget"),
        "music" to booleanPreferencesKey("music_widget"),
        "storage" to booleanPreferencesKey("storage_widget"),
        "world_clock" to booleanPreferencesKey("world_clock_widget"),
    )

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
                iconStyle = prefs[Keys.ICON_STYLE].toEnum(IconStyle.ORIGINAL),
                iconSizeDp = (prefs[Keys.ICON_SIZE] ?: 56).coerceIn(44, 72),
                showLabels = prefs[Keys.SHOW_LABELS] ?: true,
                homeStyle = prefs[Keys.HOME_STYLE].toEnum(HomeStyle.CLASSIC),
                clock = prefs[Keys.CLOCK]?.let { runCatching { ClockConfig.fromJson(JSONObject(it)) }.getOrNull() }
                    ?: ClockConfig(),
                autoAddNewApps = prefs[Keys.AUTO_ADD_APPS] ?: true,
                batteryWidget = prefs[widgetKeys.getValue("battery")] ?: false,
                alarmWidget = prefs[widgetKeys.getValue("alarm")] ?: false,
                musicWidget = prefs[widgetKeys.getValue("music")] ?: false,
                storageWidget = prefs[widgetKeys.getValue("storage")] ?: false,
                worldClockWidget = prefs[widgetKeys.getValue("world_clock")] ?: false,
                worldClockZone = prefs[Keys.WORLD_CLOCK_ZONE] ?: "America/New_York",
                weatherPlace = prefs[Keys.WEATHER_PLACE]?.takeIf { it.isNotBlank() },
                drawerAsList = prefs[Keys.DRAWER_AS_LIST] ?: false,
                dockStyle = prefs[Keys.DOCK_STYLE].toEnum(DockStyle.GLASS),
                iconPack = prefs[Keys.ICON_PACK]?.takeIf { it.isNotBlank() },
                extras = prefs[Keys.EXTRAS]?.let { runCatching { LauncherExtras.fromJson(JSONObject(it)) }.getOrNull() }
                    ?: LauncherExtras(),
                ccHiddenTiles = prefs[Keys.CC_HIDDEN]?.split('\n')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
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

    suspend fun setIconStyle(style: IconStyle) {
        dataStore.edit { it[Keys.ICON_STYLE] = style.name }
    }

    suspend fun setIconSize(dp: Int) {
        dataStore.edit { it[Keys.ICON_SIZE] = dp }
    }

    suspend fun setShowLabels(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_LABELS] = show }
    }

    suspend fun setClock(clock: ClockConfig) {
        dataStore.edit { it[Keys.CLOCK] = clock.toJson().toString() }
    }

    /** Schaltet ein Widget ein/aus (IDs: calendar, weather, battery, alarm, music, storage, world_clock). */
    suspend fun setWidget(id: String, enabled: Boolean) {
        val key = widgetKeys[id] ?: return
        dataStore.edit { it[key] = enabled }
    }

    suspend fun setWorldClockZone(zone: String) {
        dataStore.edit { it[Keys.WORLD_CLOCK_ZONE] = zone }
    }

    /** Fester Ort fürs Wetter ("Name|Breite|Länge") oder null = Handy-Standort. */
    suspend fun setWeatherPlace(place: String?) {
        dataStore.edit { it[Keys.WEATHER_PLACE] = place ?: "" }
    }

    suspend fun setDrawerAsList(asList: Boolean) {
        dataStore.edit { it[Keys.DRAWER_AS_LIST] = asList }
    }

    suspend fun setDockStyle(style: DockStyle) {
        dataStore.edit { it[Keys.DOCK_STYLE] = style.name }
    }

    /** Ändert die Feinschliff-Einstellungen (liest die aktuellen, lässt [change] sie anpassen). */
    suspend fun updateExtras(change: (LauncherExtras) -> LauncherExtras) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.EXTRAS]?.let { runCatching { LauncherExtras.fromJson(JSONObject(it)) }.getOrNull() }
                ?: LauncherExtras()
            prefs[Keys.EXTRAS] = change(current).toJson().toString()
        }
    }

    suspend fun setIconPack(packageName: String?) {
        dataStore.edit { it[Keys.ICON_PACK] = packageName ?: "" }
    }

    suspend fun setAutoAddNewApps(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_ADD_APPS] = enabled }
    }

    /** Blendet eine Control-Center-Kachel ein oder aus. */
    suspend fun setCcTileVisible(tileId: String, visible: Boolean) {
        dataStore.edit { prefs ->
            val hidden = prefs[Keys.CC_HIDDEN]?.split('\n')?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            if (visible) hidden.remove(tileId) else hidden.add(tileId)
            prefs[Keys.CC_HIDDEN] = hidden.joinToString("\n")
        }
    }

    suspend fun setHomeStyle(style: HomeStyle) {
        dataStore.edit { it[Keys.HOME_STYLE] = style.name }
    }

    /** Setzt mehrere Einstellungen auf einmal (für fertige Looks / Presets). */
    suspend fun applyLook(
        themeId: String,
        iconStyle: IconStyle,
        iconSizeDp: Int,
        showLabels: Boolean,
        homeStyle: HomeStyle,
        animationScale: Float,
        appOpenAnimation: AppOpenAnimation,
        clock: ClockConfig,
    ) {
        dataStore.edit {
            it[Keys.CLOCK] = clock.toJson().toString()
            it[Keys.ACTIVE_THEME_ID] = themeId
            it[Keys.ICON_STYLE] = iconStyle.name
            it[Keys.ICON_SIZE] = iconSizeDp
            it[Keys.SHOW_LABELS] = showLabels
            it[Keys.HOME_STYLE] = homeStyle.name
            it[Keys.ANIMATION_SCALE] = animationScale
            it[Keys.APP_OPEN_ANIMATION] = appOpenAnimation.name
        }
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
            .put("iconStyle", s.iconStyle.name)
            .put("iconSizeDp", s.iconSizeDp)
            .put("showLabels", s.showLabels)
            .put("homeStyle", s.homeStyle.name)
            .put("clock", s.clock.toJson())
            .put("autoAddNewApps", s.autoAddNewApps)
            .put("ccHiddenTiles", s.ccHiddenTiles.joinToString("\n"))
            .put("batteryWidget", s.batteryWidget)
            .put("alarmWidget", s.alarmWidget)
            .put("musicWidget", s.musicWidget)
            .put("storageWidget", s.storageWidget)
            .put("worldClockWidget", s.worldClockWidget)
            .put("worldClockZone", s.worldClockZone)
            .put("weatherPlace", s.weatherPlace ?: "")
            .put("drawerAsList", s.drawerAsList)
            .put("dockStyle", s.dockStyle.name)
            .put("iconPack", s.iconPack ?: "")
            .put("extras", s.extras.toJson())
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
            json.optString("iconStyle").takeIf { it.isNotEmpty() }?.let { prefs[Keys.ICON_STYLE] = it }
            if (json.has("iconSizeDp")) prefs[Keys.ICON_SIZE] = json.getInt("iconSizeDp")
            if (json.has("showLabels")) prefs[Keys.SHOW_LABELS] = json.getBoolean("showLabels")
            json.optString("homeStyle").takeIf { it.isNotEmpty() }?.let { prefs[Keys.HOME_STYLE] = it }
            json.optJSONObject("clock")?.let { prefs[Keys.CLOCK] = ClockConfig.fromJson(it).toJson().toString() }
            if (json.has("autoAddNewApps")) prefs[Keys.AUTO_ADD_APPS] = json.getBoolean("autoAddNewApps")
            if (json.has("ccHiddenTiles")) prefs[Keys.CC_HIDDEN] = json.getString("ccHiddenTiles")
            listOf("battery", "alarm", "music", "storage").forEach { id ->
                if (json.has("${id}Widget")) prefs[widgetKeys.getValue(id)] = json.getBoolean("${id}Widget")
            }
            if (json.has("worldClockWidget")) prefs[widgetKeys.getValue("world_clock")] = json.getBoolean("worldClockWidget")
            json.optString("worldClockZone").takeIf { it.isNotEmpty() }?.let { prefs[Keys.WORLD_CLOCK_ZONE] = it }
            if (json.has("weatherPlace")) prefs[Keys.WEATHER_PLACE] = json.getString("weatherPlace")
            if (json.has("drawerAsList")) prefs[Keys.DRAWER_AS_LIST] = json.getBoolean("drawerAsList")
            json.optString("dockStyle").takeIf { it.isNotEmpty() }?.let { prefs[Keys.DOCK_STYLE] = it }
            if (json.has("iconPack")) prefs[Keys.ICON_PACK] = json.getString("iconPack")
            json.optJSONObject("extras")?.let { prefs[Keys.EXTRAS] = LauncherExtras.fromJson(it).toJson().toString() }
        }
    }
}
