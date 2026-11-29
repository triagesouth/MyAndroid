package com.myandroid.app.data.settings

import com.myandroid.app.engine.theme.IconShape
import org.json.JSONArray
import org.json.JSONObject

/** Was ein Doppeltipp auf eine freie Stelle des Startbildschirms macht. */
enum class DoubleTapAction { NONE, CONTROL_CENTER, APP_LIST, MY_ANDROID, RECENTS }

/** Wie Symbole auf Berührung reagieren. */
enum class IconAnimation {
    NONE,
    /** Federt beim Antippen ein. */
    BOUNCE,
    /** Federt + ein Lichtschimmer läuft ab und zu über die Symbole. */
    SHINE,
}

/**
 * Weitere Launcher-Einstellungen (Feinschliff). Als ein Paket gespeichert,
 * damit neue Optionen leicht dazukommen können.
 */
data class LauncherExtras(
    val homeColumns: Int = 4,
    val drawerColumns: Int = 4,
    /** Eigene Symbol-Form statt der vom Theme (null = wie Theme). */
    val iconShapeOverride: IconShape? = null,
    val labelShadow: Boolean = true,
    val haptics: Boolean = true,
    val doubleTap: DoubleTapAction = DoubleTapAction.CONTROL_CENTER,
    /** Hintergrundbild abdunkeln: 0 = gar nicht … 0.6 = stark. */
    val wallpaperDim: Float = 0f,
    /** Ausgeblendete Apps (nirgends sichtbar, außer bei der Suche). */
    val hiddenApps: Set<String> = emptySet(),
    val iconAnimation: IconAnimation = IconAnimation.BOUNCE,
    val showSearchPill: Boolean = true,
    val showPageDots: Boolean = true,
    /** Apps im privaten Ordner (nur nach Entsperren sichtbar). */
    val privateApps: Set<String> = emptySet(),
    /** Privaten Ordner in der App-Liste verstecken (dann nur über die Suche "privat"). */
    val privateFolderHidden: Boolean = false,
    /** Roter Punkt an Symbolen mit neuen Mitteilungen. */
    val showBadges: Boolean = true,
    /** Animierte Insel oben bei neuen Mitteilungen. */
    val notificationIsland: Boolean = false,
    /** Auf dem Startbildschirm: Wischen vom oberen Rand öffnet das MyAndroid Control Center statt Samsungs Menü. */
    val replaceShade: Boolean = true,
    /** Samsungs "Sicherer Ordner" auf dem Startbildschirm zeigen (im Control Center umschaltbar). */
    val secureFolderShown: Boolean = false,
    /** Zuletzt gesehener Zustand von Samsungs "Sicherer Ordner anzeigen" (um Änderungen zu bemerken). */
    val samsungSecureVisible: Boolean = false,
    /** Eigener MyAndroid-Sperrbildschirm (vor Samsungs Sperre). */
    val customLockScreen: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("homeColumns", homeColumns)
        .put("drawerColumns", drawerColumns)
        .put("iconShapeOverride", iconShapeOverride?.name ?: "")
        .put("labelShadow", labelShadow)
        .put("haptics", haptics)
        .put("doubleTap", doubleTap.name)
        .put("wallpaperDim", wallpaperDim.toDouble())
        .put("hiddenApps", JSONArray(hiddenApps.toList()))
        .put("iconAnimation", iconAnimation.name)
        .put("showSearchPill", showSearchPill)
        .put("showPageDots", showPageDots)
        .put("privateApps", JSONArray(privateApps.toList()))
        .put("privateFolderHidden", privateFolderHidden)
        .put("showBadges", showBadges)
        .put("notificationIsland", notificationIsland)
        .put("replaceShade", replaceShade)
        .put("secureFolderShown", secureFolderShown)
        .put("samsungSecureVisible", samsungSecureVisible)
        .put("customLockScreen", customLockScreen)

    companion object {
        private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? =
            enumValues<T>().firstOrNull { it.name == name }

        fun fromJson(json: JSONObject?): LauncherExtras {
            val d = LauncherExtras()
            if (json == null) return d
            val hidden = json.optJSONArray("hiddenApps")
            return LauncherExtras(
                homeColumns = json.optInt("homeColumns", d.homeColumns).coerceIn(3, 6),
                drawerColumns = json.optInt("drawerColumns", d.drawerColumns).coerceIn(3, 6),
                iconShapeOverride = enumOrNull<IconShape>(json.optString("iconShapeOverride")),
                labelShadow = json.optBoolean("labelShadow", d.labelShadow),
                haptics = json.optBoolean("haptics", d.haptics),
                doubleTap = enumOrNull<DoubleTapAction>(json.optString("doubleTap")) ?: d.doubleTap,
                wallpaperDim = json.optDouble("wallpaperDim", 0.0).toFloat().coerceIn(0f, 0.7f),
                hiddenApps = hidden?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet(),
                iconAnimation = enumOrNull<IconAnimation>(json.optString("iconAnimation")) ?: d.iconAnimation,
                showSearchPill = json.optBoolean("showSearchPill", d.showSearchPill),
                showPageDots = json.optBoolean("showPageDots", d.showPageDots),
                privateApps = json.optJSONArray("privateApps")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
                    ?: emptySet(),
                privateFolderHidden = json.optBoolean("privateFolderHidden", false),
                showBadges = json.optBoolean("showBadges", true),
                notificationIsland = json.optBoolean("notificationIsland", false),
                replaceShade = json.optBoolean("replaceShade", true),
                secureFolderShown = json.optBoolean("secureFolderShown", false),
                samsungSecureVisible = json.optBoolean("samsungSecureVisible", false),
                customLockScreen = json.optBoolean("customLockScreen", false),
            )
        }
    }
}
