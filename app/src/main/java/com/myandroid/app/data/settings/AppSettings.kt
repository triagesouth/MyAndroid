package com.myandroid.app.data.settings

import com.myandroid.app.engine.theme.BuiltInThemes

/**
 * Wie die App hell oder dunkel aussehen soll.
 * SYSTEM = so wie am Handy eingestellt.
 */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Wie sich eine App öffnet, wenn man sie im Launcher antippt. */
enum class AppOpenAnimation {
    /** Wächst aus dem Symbol heraus. */
    SCALE,
    /** Wird vom Symbol aus "aufgedeckt". */
    REVEAL,
    /** Samsungs normale Animation. */
    SYSTEM,
}

/** Wie App-Symbole aussehen. */
enum class IconStyle {
    /** Originale, bunte Symbole. */
    ORIGINAL,
    /** Alle Symbole in der Akzentfarbe des Themes (wie "getönt" beim iPhone). */
    TINTED,
    /** Alle Symbole weiß auf mattem Glas. */
    MONO,
    /** Klares Glas mit Glanz – wie gläserne Symbole. */
    GLASS,
}

/** Aufbau des Startbildschirms. */
enum class HomeStyle {
    /** Große Uhr oben, Apps unten über dem Dock. */
    CLASSIC,
    /** Wie beim iPhone: Widget-Karte oben, App-Raster darunter, Suche + Glas-Dock unten. */
    IOS,
}

/**
 * Alle Einstellungen der App an einem Ort.
 * Das ist nur "Daten" – kein Code, der etwas anzeigt oder speichert.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Welches Design gerade aktiv ist (eingebaut oder selbst erstellt). */
    val activeThemeId: String = BuiltInThemes.DEFAULT_ID,
    /** Tempo der MyAndroid-Animationen: 0 = aus, 0.6 = schnell, 1 = normal, 1.5 = langsam. */
    val animationScale: Float = 1f,
    val appOpenAnimation: AppOpenAnimation = AppOpenAnimation.SCALE,
    /** Widgets auf dem Startbildschirm. */
    val calendarWidget: Boolean = false,
    val weatherWidget: Boolean = false,
    /** Launcher-Aussehen */
    val iconStyle: IconStyle = IconStyle.ORIGINAL,
    val iconSizeDp: Int = 56,
    val showLabels: Boolean = true,
    val homeStyle: HomeStyle = HomeStyle.CLASSIC,
    /** Aussehen der Uhr auf dem Startbildschirm */
    val clock: ClockConfig = ClockConfig(),
    /** Neu installierte Apps automatisch auf den Startbildschirm legen (wie beim iPhone). */
    val autoAddNewApps: Boolean = true,
    /** Kacheln, die im Control Center ausgeblendet sind. */
    val ccHiddenTiles: Set<String> = emptySet(),
    /** Weitere Widgets */
    val batteryWidget: Boolean = false,
    val alarmWidget: Boolean = false,
    val musicWidget: Boolean = false,
    val storageWidget: Boolean = false,
    val worldClockWidget: Boolean = false,
    /** Zeitzone für die Weltuhr, z. B. "America/New_York". */
    val worldClockZone: String = "America/New_York",
    /** Fest eingestellter Ort fürs Wetter ("Name|Breite|Länge") – null = Standort des Handys. */
    val weatherPlace: String? = null,
    /** App-Liste als Raster oder als Liste A–Z. */
    val drawerAsList: Boolean = false,
    /** Hintergrund des Docks. */
    val dockStyle: DockStyle = DockStyle.GLASS,
    /** Installiertes Symbolpaket (Paketname) – null = keins. */
    val iconPack: String? = null,
    /** Feinschliff: Spalten, Form, Vibration, Doppeltipp, ausgeblendete Apps … */
    val extras: LauncherExtras = LauncherExtras(),
)

/** Wie das Dock unten aussieht. */
enum class DockStyle { GLASS, SOLID, TRANSPARENT }
