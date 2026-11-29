package com.myandroid.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import com.myandroid.app.engine.theme.BuiltInThemes
import com.myandroid.app.engine.theme.ThemeEngine
import com.myandroid.app.engine.theme.ThemeSpec

/** Das gerade aktive Theme – überall in der App abrufbar. */
val LocalThemeSpec = staticCompositionLocalOf { BuiltInThemes.wallpaper }

/** Ob gerade der dunkle Modus aktiv ist. */
val LocalDarkTheme = staticCompositionLocalOf { false }

/**
 * Legt das aktive Theme über alles, was darin gezeichnet wird.
 */
@Composable
fun MyAndroidTheme(
    spec: ThemeSpec,
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = ThemeEngine.colorScheme(spec, darkTheme, context)
    val shapes = remember(spec) { ThemeEngine.shapes(spec) }
    val typography = remember(spec) { ThemeEngine.typography(spec) }

    CompositionLocalProvider(
        LocalThemeSpec provides spec,
        LocalDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = shapes,
            typography = typography,
            content = content,
        )
    }
}

/**
 * Hintergrund eines ganzen Bildschirms: Farbverlauf, wenn das Theme einen hat,
 * sonst die normale Hintergrundfarbe.
 */
@Composable
fun Modifier.themedBackground(): Modifier {
    val spec = LocalThemeSpec.current
    val palette = if (LocalDarkTheme.current) spec.dark else spec.light
    val gradient = palette.backgroundGradient
    return if (!spec.useWallpaperColors && gradient != null && gradient.size >= 2) {
        background(Brush.linearGradient(gradient.map { Color(it) }))
    } else {
        background(MaterialTheme.colorScheme.background)
    }
}

/**
 * Eine Flächenfarbe, die IMMER voll deckend ist – auch bei Themes mit
 * durchsichtigen Karten (z. B. Glas). Für Menüs, Dialoge und Ordner.
 */
@Composable
fun opaqueSurfaceColor(): Color =
    MaterialTheme.colorScheme.surfaceContainerHigh
        .compositeOver(MaterialTheme.colorScheme.background.copy(alpha = 1f))
