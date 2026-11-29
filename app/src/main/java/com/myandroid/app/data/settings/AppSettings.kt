package com.myandroid.app.data.settings

import com.myandroid.app.engine.theme.BuiltInThemes

/**
 * Wie die App hell oder dunkel aussehen soll.
 * SYSTEM = so wie am Handy eingestellt.
 */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Alle Einstellungen der App an einem Ort.
 * Das ist nur "Daten" – kein Code, der etwas anzeigt oder speichert.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Welches Design gerade aktiv ist (siehe BuiltInThemes). */
    val activeThemeId: String = BuiltInThemes.DEFAULT_ID,
)
