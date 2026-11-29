package com.myandroid.app.engine.theme

/**
 * Ein komplettes Design ("Theme") als reine Daten.
 *
 * Wichtig: Hier steht KEIN Code, der etwas zeichnet. Ein Theme ist nur eine
 * Beschreibung (Farben, Ecken, Schrift). Deshalb können wir Themes später
 * leicht kopieren, bearbeiten, speichern und als Datei exportieren.
 */
data class ThemeSpec(
    val id: String,
    val name: String,
    val description: String,
    /** Farben für den hellen Modus. */
    val light: ColorPalette,
    /** Farben für den dunklen Modus. */
    val dark: ColorPalette,
    /** true = Farben kommen aus dem Hintergrundbild (dann werden light/dark ignoriert). */
    val useWallpaperColors: Boolean = false,
    /** Wie rund Karten und Flächen sind, in dp. 0 = eckig. */
    val cornerRadiusDp: Int = 24,
    /** Schriftart für Überschriften. */
    val headingFont: HeadingFont = HeadingFont.SYSTEM,
    /** Dicke der Überschriften: 300 = dünn, 400 = normal, 600 = halbfett, 700 = fett. */
    val headingWeight: Int = 600,
    /** Form der App-Symbole im Launcher. */
    val iconShape: IconShape = IconShape.CIRCLE,
)

enum class HeadingFont { SYSTEM, SERIF, MONOSPACE }

/** Formen für App-Symbole: Kreis, "Squircle" (sehr rund), abgerundet, fast eckig. */
enum class IconShape { CIRCLE, SQUIRCLE, ROUNDED, SQUARE }

/**
 * Die Farben eines Themes. Farben sind als Zahl gespeichert: 0xAARRGGBB
 * (AA = Deckkraft, RR = Rot, GG = Grün, BB = Blau).
 */
data class ColorPalette(
    /** Akzentfarbe: Schalter, Buttons, Hervorhebungen. */
    val accent: Long,
    /** Text/Symbole AUF der Akzentfarbe. */
    val onAccent: Long,
    /** Sanfte Version der Akzentfarbe für hervorgehobene Karten. */
    val accentContainer: Long,
    val onAccentContainer: Long,
    /** Hintergrund des ganzen Bildschirms. */
    val background: Long,
    /** Farbe von Karten. */
    val surface: Long,
    /** Etwas stärkere Kartenfarbe (z. B. kleine Etiketten). */
    val surfaceHigh: Long,
    /** Haupttextfarbe. */
    val text: Long,
    /** Nebentext (Beschreibungen). */
    val textSecondary: Long,
    /** Trennlinien. */
    val divider: Long,
    /** Optionaler Farbverlauf als Hintergrund (mindestens 2 Farben). */
    val backgroundGradient: List<Long>? = null,
)
