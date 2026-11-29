package com.myandroid.app.engine.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Übersetzt ein ThemeSpec (reine Daten) in das, was Jetpack Compose zum
 * Zeichnen braucht: Farben, Formen und Schriften.
 */
object ThemeEngine {

    fun colorScheme(spec: ThemeSpec, dark: Boolean, context: Context): ColorScheme {
        if (spec.useWallpaperColors) {
            return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        val p = if (dark) spec.dark else spec.light
        val base = if (dark) darkColorScheme() else lightColorScheme()
        val accent = Color(p.accent)
        val onAccent = Color(p.onAccent)
        val accentContainer = Color(p.accentContainer)
        val onAccentContainer = Color(p.onAccentContainer)
        val background = Color(p.background)
        val surface = Color(p.surface)
        val surfaceHigh = Color(p.surfaceHigh)
        val text = Color(p.text)
        val textSecondary = Color(p.textSecondary)

        return base.copy(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = accentContainer,
            onSecondaryContainer = onAccentContainer,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = accentContainer,
            onTertiaryContainer = onAccentContainer,
            background = background,
            onBackground = text,
            surface = background,
            onSurface = text,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = textSecondary,
            surfaceContainerLowest = surface,
            surfaceContainerLow = surface,
            surfaceContainer = surface,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHigh,
            outline = textSecondary,
            outlineVariant = Color(p.divider),
        )
    }

    fun shapes(spec: ThemeSpec): Shapes {
        val r = spec.cornerRadiusDp
        return Shapes(
            extraSmall = RoundedCornerShape((r / 4).dp),
            small = RoundedCornerShape((r / 2).dp),
            medium = RoundedCornerShape((r * 3 / 4).dp),
            large = RoundedCornerShape(r.dp),
            extraLarge = RoundedCornerShape((r * 4 / 3).dp),
        )
    }

    fun typography(spec: ThemeSpec): Typography {
        val base = Typography()
        val family = when (spec.headingFont) {
            HeadingFont.SYSTEM -> FontFamily.Default
            HeadingFont.SERIF -> FontFamily.Serif
            HeadingFont.MONOSPACE -> FontFamily.Monospace
        }
        val weight = FontWeight(spec.headingWeight.coerceIn(100, 900))
        fun TextStyle.heading() = copy(fontFamily = family, fontWeight = weight)

        return base.copy(
            displayLarge = base.displayLarge.heading(),
            displayMedium = base.displayMedium.heading(),
            displaySmall = base.displaySmall.heading(),
            headlineLarge = base.headlineLarge.heading(),
            headlineMedium = base.headlineMedium.heading(),
            headlineSmall = base.headlineSmall.heading(),
            titleLarge = base.titleLarge.heading(),
        )
    }
}
