package com.myandroid.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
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

/** Tempo der Animationen: 0 = aus, 1 = normal, größer = langsamer. */
val LocalAnimationScale = staticCompositionLocalOf { 1f }

/** Eine Animation mit [baseMillis] Dauer – angepasst an das eingestellte Tempo. */
@Composable
fun <T> themedTween(baseMillis: Int): FiniteAnimationSpec<T> =
    tween(durationMillis = (baseMillis * LocalAnimationScale.current).toInt())

/**
 * Legt das aktive Theme über alles, was darin gezeichnet wird.
 * Beim Wechsel blenden die Farben weich über (wenn Animationen an sind).
 */
@Composable
fun MyAndroidTheme(
    spec: ThemeSpec,
    darkTheme: Boolean,
    animationScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val target = ThemeEngine.colorScheme(spec, darkTheme, context)
    val shapes = remember(spec) { ThemeEngine.shapes(spec) }
    val typography = remember(spec) { ThemeEngine.typography(spec) }

    CompositionLocalProvider(
        LocalThemeSpec provides spec,
        LocalDarkTheme provides darkTheme,
        LocalAnimationScale provides animationScale,
    ) {
        MaterialTheme(
            colorScheme = animatedColorScheme(target),
            shapes = shapes,
            typography = typography,
            content = content,
        )
    }
}

/** Blendet die wichtigsten Farben weich zum neuen Theme über. */
@Composable
private fun animatedColorScheme(target: ColorScheme): ColorScheme {
    @Composable
    fun animate(color: Color): Color {
        val animated by animateColorAsState(color, animationSpec = themedTween(450), label = "theme")
        return animated
    }
    return target.copy(
        primary = animate(target.primary),
        onPrimary = animate(target.onPrimary),
        primaryContainer = animate(target.primaryContainer),
        onPrimaryContainer = animate(target.onPrimaryContainer),
        secondary = animate(target.secondary),
        onSecondary = animate(target.onSecondary),
        background = animate(target.background),
        onBackground = animate(target.onBackground),
        surface = animate(target.surface),
        onSurface = animate(target.onSurface),
        surfaceVariant = animate(target.surfaceVariant),
        onSurfaceVariant = animate(target.onSurfaceVariant),
        surfaceContainer = animate(target.surfaceContainer),
        surfaceContainerHigh = animate(target.surfaceContainerHigh),
        surfaceContainerHighest = animate(target.surfaceContainerHighest),
        outlineVariant = animate(target.outlineVariant),
    )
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
