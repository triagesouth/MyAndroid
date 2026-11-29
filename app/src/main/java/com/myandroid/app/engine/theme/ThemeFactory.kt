package com.myandroid.app.engine.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import java.util.UUID

/**
 * Werkzeuge, um eigene Themes zu bauen: kopieren, Akzentfarbe ändern, Farbverlauf an/aus.
 */
object ThemeFactory {

    private const val WHITE = 0xFFFFFFFF
    private const val BLACK = 0xFF000000

    /** Akzentfarben zur Auswahl im Editor. */
    val accentChoices: List<Long> = listOf(
        0xFF0A84FF, 0xFF5B4BFF, 0xFFAF52DE, 0xFFFF2D55, 0xFFFF3B30, 0xFFFF9500,
        0xFFFFCC00, 0xFF34C759, 0xFF30B0C7, 0xFF32ADE6, 0xFFA2845E, 0xFF6E6E73,
    )

    /**
     * Erstellt eine bearbeitbare Kopie. Beim "Wallpaper"-Theme werden die aktuellen
     * Hintergrundbild-Farben als feste Farben übernommen.
     */
    fun copyOf(base: ThemeSpec, newName: String, context: Context): ThemeSpec {
        val (light, dark) = if (base.useWallpaperColors) {
            paletteFrom(dynamicLightColorScheme(context)) to paletteFrom(dynamicDarkColorScheme(context))
        } else {
            base.light to base.dark
        }
        return base.copy(
            id = "custom_" + UUID.randomUUID().toString(),
            name = newName,
            description = "",
            light = light,
            dark = dark,
            useWallpaperColors = false,
        )
    }

    /** Neue ID, z. B. für importierte Themes (damit nichts überschrieben wird). */
    fun withNewId(spec: ThemeSpec): ThemeSpec = spec.copy(id = "custom_" + UUID.randomUUID().toString())

    /** Die Akzentfarbe, wie sie im Editor angezeigt wird. */
    fun accentOf(spec: ThemeSpec): Long = spec.light.accent

    /** Setzt eine neue Akzentfarbe und berechnet passende Begleitfarben für hell und dunkel. */
    fun withAccent(spec: ThemeSpec, accent: Long): ThemeSpec {
        val darkAccent = mix(accent, WHITE, 0.2f)
        val updated = spec.copy(
            light = spec.light.copy(
                accent = accent,
                onAccent = onColorFor(accent),
                accentContainer = mix(accent, WHITE, 0.78f),
                onAccentContainer = mix(accent, BLACK, 0.55f),
            ),
            dark = spec.dark.copy(
                accent = darkAccent,
                onAccent = onColorFor(darkAccent),
                accentContainer = mix(accent, BLACK, 0.6f),
                onAccentContainer = mix(accent, WHITE, 0.75f),
            ),
        )
        return if (hasGradient(spec)) withGradient(updated, true) else updated
    }

    fun hasGradient(spec: ThemeSpec): Boolean = spec.light.backgroundGradient != null

    /** Farbverlauf im Hintergrund an oder aus (aus der Akzentfarbe berechnet). */
    fun withGradient(spec: ThemeSpec, enabled: Boolean): ThemeSpec {
        if (!enabled) {
            return spec.copy(
                light = spec.light.copy(backgroundGradient = null),
                dark = spec.dark.copy(backgroundGradient = null),
            )
        }
        val accent = spec.light.accent
        val lightBg = spec.light.background or 0xFF000000
        val darkBg = spec.dark.background or 0xFF000000
        return spec.copy(
            light = spec.light.copy(
                backgroundGradient = listOf(mix(lightBg, accent, 0.14f), lightBg, mix(lightBg, accent, 0.24f)),
            ),
            dark = spec.dark.copy(
                backgroundGradient = listOf(darkBg, mix(darkBg, accent, 0.28f), mix(darkBg, accent, 0.12f)),
            ),
        )
    }

    /** Macht aus einem Compose-Farbschema eine Theme-Palette. */
    private fun paletteFrom(cs: ColorScheme): ColorPalette = ColorPalette(
        accent = cs.primary.toArgb().toLong() and 0xFFFFFFFF,
        onAccent = cs.onPrimary.toArgb().toLong() and 0xFFFFFFFF,
        accentContainer = cs.primaryContainer.toArgb().toLong() and 0xFFFFFFFF,
        onAccentContainer = cs.onPrimaryContainer.toArgb().toLong() and 0xFFFFFFFF,
        background = cs.background.toArgb().toLong() and 0xFFFFFFFF,
        surface = cs.surfaceContainer.toArgb().toLong() and 0xFFFFFFFF,
        surfaceHigh = cs.surfaceContainerHighest.toArgb().toLong() and 0xFFFFFFFF,
        text = cs.onBackground.toArgb().toLong() and 0xFFFFFFFF,
        textSecondary = cs.onSurfaceVariant.toArgb().toLong() and 0xFFFFFFFF,
        divider = cs.outlineVariant.toArgb().toLong() and 0xFFFFFFFF,
    )

    /** Mischt zwei Farben: t = 0 → nur a, t = 1 → nur b. */
    fun mix(a: Long, b: Long, t: Float): Long {
        fun ch(c: Long, shift: Int) = ((c shr shift) and 0xFF).toFloat()
        fun blend(shift: Int) = (ch(a, shift) * (1 - t) + ch(b, shift) * t).toLong().coerceIn(0, 255) shl shift
        return (0xFFL shl 24) or blend(16) or blend(8) or blend(0)
    }

    /** Weiß oder fast Schwarz – je nachdem, was auf der Farbe besser lesbar ist. */
    private fun onColorFor(color: Long): Long {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        val luminance = 0.299f * r + 0.587f * g + 0.114f * b
        return if (luminance > 0.62f) 0xFF111111 else WHITE
    }
}
