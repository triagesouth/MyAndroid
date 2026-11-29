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

    val oled = ThemeSpec(
        id = "oled",
        name = "OLED",
        description = "Tiefschwarz – spart Akku auf OLED-Bildschirmen",
        light = neutralLight.copy(accent = 0xFF007AFF, onAccent = 0xFFFFFFFF, accentContainer = 0xFFDCEBFF, onAccentContainer = 0xFF002A5C),
        dark = ColorPalette(
            accent = 0xFF64D2FF, onAccent = 0xFF00202B,
            accentContainer = 0xFF0B2A36, onAccentContainer = 0xFFCFF3FF,
            background = 0xFF000000, surface = 0xFF0A0A0A, surfaceHigh = 0xFF161616,
            text = 0xFFF5F5F5, textSecondary = 0xFF8E8E93, divider = 0xFF1C1C1E,
        ),
        cornerRadiusDp = 20,
        headingWeight = 600,
        iconShape = IconShape.SQUIRCLE,
    )

    val sunset = ThemeSpec(
        id = "sunset",
        name = "Sonnenuntergang",
        description = "Warme Orange- und Pinktöne mit Farbverlauf",
        light = ColorPalette(
            accent = 0xFFE8590C, onAccent = 0xFFFFFFFF,
            accentContainer = 0xFFFFE3D1, onAccentContainer = 0xFF4A1A00,
            background = 0xFFFFF3EA, surface = 0xCCFFFFFF, surfaceHigh = 0xFFFFE6D5,
            text = 0xFF2B1608, textSecondary = 0xFF7A5A48, divider = 0x1A2B1608,
            backgroundGradient = listOf(0xFFFFE0C7, 0xFFFFD1DC, 0xFFF3D6FF),
        ),
        dark = ColorPalette(
            accent = 0xFFFF9F0A, onAccent = 0xFF2A1400,
            accentContainer = 0x40FF9F0A, onAccentContainer = 0xFFFFE3C2,
            background = 0xFF1A0B16, surface = 0x26FFFFFF, surfaceHigh = 0x40FFFFFF,
            text = 0xFFFFF4EC, textSecondary = 0xB3FFE3D3, divider = 0x26FFFFFF,
            backgroundGradient = listOf(0xFF2B0F2E, 0xFF7A2048, 0xFFD9653B),
        ),
        cornerRadiusDp = 24,
        headingWeight = 700,
        iconShape = IconShape.CIRCLE,
    )

    val forest = ThemeSpec(
        id = "forest",
        name = "Wald",
        description = "Ruhige Grüntöne und Serifen-Überschriften",
        light = ColorPalette(
            accent = 0xFF2E7D32, onAccent = 0xFFFFFFFF,
            accentContainer = 0xFFD7EED9, onAccentContainer = 0xFF0B2611,
            background = 0xFFF3F7F1, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE3ECE1,
            text = 0xFF14231A, textSecondary = 0xFF5B6E60, divider = 0xFFD5E0D3,
        ),
        dark = ColorPalette(
            accent = 0xFF7BD389, onAccent = 0xFF0B2611,
            accentContainer = 0xFF1E3A26, onAccentContainer = 0xFFCDEFD4,
            background = 0xFF0E1A12, surface = 0xFF16261B, surfaceHigh = 0xFF203427,
            text = 0xFFE6F2E8, textSecondary = 0xFF9DB5A3, divider = 0xFF2A3F30,
        ),
        cornerRadiusDp = 18,
        headingFont = HeadingFont.SERIF,
        headingWeight = 500,
        iconShape = IconShape.ROUNDED,
    )

    val nord = ThemeSpec(
        id = "nord",
        name = "Nordisch",
        description = "Kühles Blaugrau – klar und entspannt",
        light = ColorPalette(
            accent = 0xFF5E81AC, onAccent = 0xFFFFFFFF,
            accentContainer = 0xFFD8E2EF, onAccentContainer = 0xFF2E3440,
            background = 0xFFECEFF4, surface = 0xFFF5F7FA, surfaceHigh = 0xFFE5E9F0,
            text = 0xFF2E3440, textSecondary = 0xFF4C566A, divider = 0xFFD8DEE9,
        ),
        dark = ColorPalette(
            accent = 0xFF88C0D0, onAccent = 0xFF1B2330,
            accentContainer = 0xFF3B4252, onAccentContainer = 0xFFE5E9F0,
            background = 0xFF2E3440, surface = 0xFF3B4252, surfaceHigh = 0xFF434C5E,
            text = 0xFFECEFF4, textSecondary = 0xFFAEB7C6, divider = 0xFF4C566A,
        ),
        cornerRadiusDp = 14,
        headingWeight = 500,
        iconShape = IconShape.SQUIRCLE,
    )

    val pastel = ThemeSpec(
        id = "pastel",
        name = "Pastell",
        description = "Sanfte Pastellfarben, sehr rund",
        light = ColorPalette(
            accent = 0xFFB388EB, onAccent = 0xFFFFFFFF,
            accentContainer = 0xFFF1E6FF, onAccentContainer = 0xFF3D2266,
            background = 0xFFFFF7FB, surface = 0xFFFFFFFF, surfaceHigh = 0xFFF6EAF6,
            text = 0xFF3A2E3F, textSecondary = 0xFF8A7A90, divider = 0xFFF0DDEA,
            backgroundGradient = listOf(0xFFFFE5EC, 0xFFE8F0FF, 0xFFE6FFF4),
        ),
        dark = ColorPalette(
            accent = 0xFFD0B3FF, onAccent = 0xFF2A1A44,
            accentContainer = 0xFF3A2C4D, onAccentContainer = 0xFFF1E6FF,
            background = 0xFF1E1A24, surface = 0xFF2A2431, surfaceHigh = 0xFF352D3E,
            text = 0xFFF6EEF8, textSecondary = 0xFFB9AABF, divider = 0xFF3D3446,
        ),
        cornerRadiusDp = 30,
        headingWeight = 600,
        iconShape = IconShape.CIRCLE,
    )

    val neon = ThemeSpec(
        id = "neon",
        name = "Neon",
        description = "Cyberpunk: Pink und Türkis auf Schwarz, eckig",
        light = ColorPalette(
            accent = 0xFFD100A8, onAccent = 0xFFFFFFFF,
            accentContainer = 0xFFFFD6F5, onAccentContainer = 0xFF3A002E,
            background = 0xFFF7F0FF, surface = 0xFFFFFFFF, surfaceHigh = 0xFFEDE2FA,
            text = 0xFF12001F, textSecondary = 0xFF5C4A6E, divider = 0xFFE3D4F2,
        ),
        dark = ColorPalette(
            accent = 0xFFFF2BD6, onAccent = 0xFF1A0016,
            accentContainer = 0x40FF2BD6, onAccentContainer = 0xFFFFD1F6,
            background = 0xFF07010F, surface = 0x1A00F0FF, surfaceHigh = 0x3300F0FF,
            text = 0xFFF0FBFF, textSecondary = 0xB300F0FF, divider = 0x4000F0FF,
            backgroundGradient = listOf(0xFF07010F, 0xFF1A0436, 0xFF001A2E),
        ),
        cornerRadiusDp = 4,
        headingFont = HeadingFont.MONOSPACE,
        headingWeight = 700,
        iconShape = IconShape.SQUARE,
    )

    val all: List<ThemeSpec> = listOf(wallpaper, samsungStyle, iosStyle, glass, minimal, oled, sunset, forest, nord, pastel, neon)

    /** Sucht ein Theme. Unbekannte IDs landen sicher beim Standard-Theme. */
    fun byId(id: String): ThemeSpec = all.firstOrNull { it.id == id } ?: wallpaper
}
