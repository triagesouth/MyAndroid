package com.myandroid.app.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myandroid.app.data.settings.IconStyle
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp

/** Wie Symbole gerade aussehen sollen (Original, getönt, weiß) – gilt im ganzen Launcher. */
val LocalIconStyle = staticCompositionLocalOf { IconStyle.ORIGINAL }

/** Größe der App-Symbole auf dem Startbildschirm und in der App-Liste. */
val LocalIconSize = staticCompositionLocalOf { 54.dp }

/** Namen unter den Symbolen auf dem Startbildschirm anzeigen? */
val LocalShowLabels = staticCompositionLocalOf { true }

/** Übersetzt die Symbol-Form aus dem Theme in eine echte Form. */
fun IconShape.toShape(): Shape = when (this) {
    IconShape.CIRCLE -> CircleShape
    IconShape.SQUIRCLE -> RoundedCornerShape(percent = 34)
    IconShape.ROUNDED -> RoundedCornerShape(percent = 23)
    IconShape.SQUARE -> RoundedCornerShape(percent = 10)
}

/**
 * Ein App-Symbol in der Form des aktiven Themes und im eingestellten Stil:
 * - ORIGINAL: bunt, wie von der App vorgesehen
 * - TINTED: alle Symbole in der Akzentfarbe auf dunklem Grund (wie "getönt" beim iPhone)
 * - MONO: alle Symbole weiß auf mattem Glas
 */
@Composable
fun AppIcon(app: LauncherApp, size: Dp, shape: IconShape, modifier: Modifier = Modifier) {
    val shapeValue = shape.toShape()
    when (LocalIconStyle.current) {
        IconStyle.ORIGINAL -> Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = modifier
                .size(size)
                // Alte Symbole (nicht "adaptiv") haben ihre eigene Form – die lassen wir in Ruhe.
                .then(if (app.adaptiveIcon) Modifier.clip(shapeValue) else Modifier),
        )

        IconStyle.TINTED -> StyledIcon(
            app = app,
            size = size,
            shape = shapeValue,
            background = Color(0xFF1C1C1E).copy(alpha = 0.9f),
            glyphColor = MaterialTheme.colorScheme.primary,
            modifier = modifier,
        )

        IconStyle.MONO -> StyledIcon(
            app = app,
            size = size,
            shape = shapeValue,
            background = Color.White.copy(alpha = 0.22f),
            glyphColor = Color.White,
            modifier = modifier,
        )
    }
}

/**
 * Einfarbiges Symbol. Moderne Apps liefern dafür eine eigene "Monochrom"-Ebene (Android 13+).
 * Hat eine App keine, wird ihr normales Symbol in Graustufen umgefärbt.
 */
@Composable
private fun StyledIcon(
    app: LauncherApp,
    size: Dp,
    shape: Shape,
    background: Color,
    glyphColor: Color,
    modifier: Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        val mono = app.monoIcon
        if (mono != null) {
            Image(
                bitmap = mono,
                contentDescription = app.label,
                colorFilter = ColorFilter.tint(glyphColor),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                colorFilter = ColorFilter.colorMatrix(tintMatrix(glyphColor)),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.12f)
                    .clip(shape),
            )
        }
    }
}

/** Farbmatrix: Bild in Graustufen umwandeln und dann mit [color] einfärben. */
private fun tintMatrix(color: Color): ColorMatrix {
    val boost = 1.25f
    val r = color.red * boost
    val g = color.green * boost
    val b = color.blue * boost
    return ColorMatrix(
        floatArrayOf(
            0.299f * r, 0.587f * r, 0.114f * r, 0f, 0f,
            0.299f * g, 0.587f * g, 0.114f * g, 0f, 0f,
            0.299f * b, 0.587f * b, 0.114f * b, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}
