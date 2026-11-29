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
)
