package com.myandroid.app.engine.theme

/**
 * Die Designs, die fest in der App eingebaut sind.
 * Sie sind von bekannten Systemen INSPIRIERT, benutzen aber keine fremden
 * Dateien, Schriften oder Symbole – nur eigene Farbwerte.
 * Eingebaute Themes werden nie verändert (später: "Kopie bearbeiten").
 */
object BuiltInThemes {

    const val DEFAULT_ID = "wallpaper"

    private val neutralLight = ColorPalette(
        accent = 0xFF111111, onAccent = 0xFFFFFFFF,
        accentContainer = 0xFFEDEDED, onAccentContainer = 0xFF111111,
        background = 0xFFFFFFFF, surface = 0xFFF5F5F5, surfaceHigh = 0xFFEAEAEA,
        text = 0xFF111111, textSecondary = 0xFF6B6B6B, divider = 0xFFE0E0E0,
    )

    private val neutralDark = ColorPalette(
        accent = 0xFFFFFFFF, onAccent = 0xFF111111,
        accentContainer = 0xFF262626, onAccentContainer = 0xFFFFFFFF,
        background = 0xFF0B0B0B, surface = 0xFF161616, surfaceHigh = 0xFF232323,
        text = 0xFFF2F2F2, textSecondary = 0xFF8A8A8A, divider = 0xFF262626,
    )

    val wallpaper = ThemeSpec(
        id = "wallpaper",
        name = "Wallpaper",
        description = "Farben aus deinem Hintergrundbild",
        light = neutralLight,
        dark = neutralDark,
        useWallpaperColors = true,
        cornerRadiusDp = 24,
        headingWeight = 600,
        iconShape = IconShape.CIRCLE,
    )

    val samsungStyle = ThemeSpec(
        id = "samsung_style",
        name = "Samsung-Stil",
        description = "Klar, rund und kräftig – inspiriert von One UI",
        light = ColorPalette(
            accent = 0xFF0381FE, onAccent = 0xFFFFFFFF,
            accentContainer = 0xFFD6E8FF, onAccentContainer = 0xFF00285A,
            background = 0xFFF4F4F4, surface = 0xFFFFFFFF, surfaceHigh = 0xFFEBEBEB,
            text = 0xFF0A0A0A, textSecondary = 0xFF737373, divider = 0xFFE3E3E3,
        ),
        dark = ColorPalette(
            accent = 0xFF3E91FF, onAccent = 0xFFFFFFFF,
            accentContainer = 0xFF13335C, onAccentContainer = 0xFFD6E8FF,
            background = 0xFF000000, surface = 0xFF171717, surfaceHigh = 0xFF262626,
            text = 0xFFFAFAFA, textSecondary = 0xFF9E9E9E, divider = 0xFF2A2A2A,
        ),
        cornerRadiusDp = 26,
        headingWeight = 700,
        iconShape = IconShape.SQUIRCLE,
    )

    val iosStyle = ThemeSpec(
        id = "ios_style",
        name = "iOS-Stil",
        description = "Ruhig und präzise – inspiriert von iOS",
        light = ColorPalette(
            accent = 0xFF007AFF, onAccent = 0xFFFFFFFF,
            accentContainer = 0xFFDCEBFF, onAccentContainer = 0xFF002A5C,
            background = 0xFFF2F2F7, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE5E5EA,
            text = 0xFF000000, textSecondary = 0xFF8E8E93, divider = 0xFFC6C6C8,
        ),
        dark = ColorPalette(
            accent = 0xFF0A84FF, onAccent = 0xFFFFFFFF,
            accentContainer = 0xFF0F2E57, onAccentContainer = 0xFFDCEBFF,
            background = 0xFF000000, surface = 0xFF1C1C1E, surfaceHigh = 0xFF2C2C2E,
            text = 0xFFFFFFFF, textSecondary = 0xFF8E8E93, divider = 0xFF38383A,
        ),
        cornerRadiusDp = 12,
        headingWeight = 700,
        iconShape = IconShape.ROUNDED,
    )

    val glass = ThemeSpec(
        id = "glass",
        name = "Glas",
        description = "Futuristisch, mit Farbverlauf und durchscheinenden Karten",
        light = ColorPalette(
            accent = 0xFF5B4BFF, onAccent = 0xFFFFFFFF,
            accentContainer = 0x405B4BFF, onAccentContainer = 0xFF1E1366,
            background = 0xFFEFF1FF, surface = 0x99FFFFFF, surfaceHigh = 0xCCFFFFFF,
            text = 0xFF14152B, textSecondary = 0xFF5A5C7A, divider = 0x2614152B,
            backgroundGradient = listOf(0xFFE3E8FF, 0xFFF4E6FF, 0xFFDDF4FF),
        ),
        dark = ColorPalette(
            accent = 0xFF7DF9FF, onAccent = 0xFF00262B,
            accentContainer = 0x407DF9FF, onAccentContainer = 0xFFCFFCFF,
            background = 0xFF0A0E27, surface = 0x1FFFFFFF, surfaceHigh = 0x33FFFFFF,
            text = 0xFFF5F7FF, textSecondary = 0xB3E6EAFF, divider = 0x26FFFFFF,
            backgroundGradient = listOf(0xFF0A0E27, 0xFF2A1458, 0xFF0B3B5C),
        ),
        cornerRadiusDp = 28,
        headingWeight = 600,
        iconShape = IconShape.CIRCLE,
    )

    val minimal = ThemeSpec(
        id = "minimal",
        name = "Minimal",
        description = "Schwarz, Weiß und elegante Serifen",
        light = neutralLight,
        dark = neutralDark,
        cornerRadiusDp = 6,
        headingFont = HeadingFont.SERIF,
        headingWeight = 400,
        iconShape = IconShape.SQUARE,
    )

    val all: List<ThemeSpec> = listOf(wallpaper, samsungStyle, iosStyle, glass, minimal)

    /** Sucht ein Theme. Unbekannte IDs landen sicher beim Standard-Theme. */
    fun byId(id: String): ThemeSpec = all.firstOrNull { it.id == id } ?: wallpaper
}
