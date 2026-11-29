package com.myandroid.app.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myandroid.app.data.settings.IconAnimation
import com.myandroid.app.data.settings.IconStyle
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp

/** Wie Symbole gerade aussehen sollen (Original, getönt, weiß) – gilt im ganzen Launcher. */
val LocalIconStyle = staticCompositionLocalOf { IconStyle.ORIGINAL }

/** Größe der App-Symbole auf dem Startbildschirm und in der App-Liste. */
val LocalIconSize = staticCompositionLocalOf { 54.dp }

/** Namen unter den Symbolen auf dem Startbildschirm anzeigen? */
val LocalShowLabels = staticCompositionLocalOf { true }

/** Apps (Paketname) mit neuen Mitteilungen → roter Punkt am Symbol. */
val LocalBadges = staticCompositionLocalOf { emptySet<String>() }

/** Spalten auf dem Startbildschirm und in der App-Liste. */
val LocalHomeColumns = staticCompositionLocalOf { 4 }
val LocalDrawerColumns = staticCompositionLocalOf { 4 }

/** Such-Leiste und Seitenpunkte auf dem Startbildschirm zeigen? */
val LocalShowSearchPill = staticCompositionLocalOf { true }
val LocalShowPageDots = staticCompositionLocalOf { true }

/** Schatten unter den Namen auf dem Startbildschirm? */
val LocalLabelShadow = staticCompositionLocalOf { true }

/** Kurz vibrieren beim Gedrückthalten? */
val LocalHaptics = staticCompositionLocalOf { true }

/** Wie Symbole auf Berührung reagieren (Federn, Schimmern). */
val LocalIconAnimation = staticCompositionLocalOf { IconAnimation.BOUNCE }

/**
 * Gemeinsamer Takt für den Lichtschimmer (0..1, läuft ständig). EIN Takt für alle Symbole –
 * gelesen wird er nur beim Zeichnen, damit nichts unnötig neu aufgebaut wird.
 */
val LocalShinePhase = staticCompositionLocalOf<State<Float>?> { null }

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
    // Roter Punkt oben rechts, wenn die App neue Mitteilungen hat (außerhalb der Symbol-Form gezeichnet).
    val modifier = if (app.component.packageName in LocalBadges.current) {
        modifier.drawWithContent {
            drawContent()
            val r = this.size.width * 0.12f
            drawCircle(Color.White, radius = r + 2f, center = Offset(this.size.width - r, r))
            drawCircle(Color(0xFFFF3B30), radius = r, center = Offset(this.size.width - r, r))
        }
    } else {
        modifier
    }
    // Lichtschimmer: läuft schräg über das Symbol – jedes Symbol leicht versetzt.
    val shine = LocalShinePhase.current
    val withShine = if (shine != null && LocalIconAnimation.current == IconAnimation.SHINE) {
        val offset = (app.key.hashCode() and 0x7fffffff) % 40 / 100f
        modifier
            .clip(shapeValue)
            .drawWithContent {
                drawContent()
                val t = ((shine.value + offset) % 1f) / 0.22f
                if (t < 1f) {
                    val w = this.size.width
                    val x = -w + t * w * 3f
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                            start = Offset(x, 0f),
                            end = Offset(x + this.size.width * 0.6f, this.size.height),
                        ),
                    )
                }
            }
    } else {
        modifier
    }
    when (LocalIconStyle.current) {
        IconStyle.GLASS -> GlassIcon(app, size, shapeValue, withShine)
        IconStyle.ORIGINAL -> Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = withShine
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
            modifier = withShine,
        )

        IconStyle.MONO -> StyledIcon(
            app = app,
            size = size,
            shape = shapeValue,
            background = Color.White.copy(alpha = 0.22f),
            glyphColor = Color.White,
            modifier = withShine,
        )
    }
}

/**
 * Gläsernes Symbol: durchscheinendes Glas mit hellem Rand oben links, Glanzfleck
 * und weißem Motiv (oder dem verkleinerten Original-Symbol, wenn die App kein einfarbiges hat).
 */
@Composable
private fun GlassIcon(app: LauncherApp, size: Dp, shape: Shape, modifier: Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.22f)),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.35f)),
                ),
                shape = shape,
            )
            .drawWithContent {
                drawContent()
                // Glanzfleck oben links – wie Licht, das sich im Glas spiegelt
                drawOval(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(this.size.width * 0.32f, this.size.height * 0.12f),
                        radius = this.size.width * 0.5f,
                    ),
                    topLeft = Offset(-this.size.width * 0.1f, -this.size.height * 0.28f),
                    size = Size(this.size.width * 0.95f, this.size.height * 0.62f),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val mono = app.monoIcon
        if (mono != null) {
            Image(
                bitmap = mono,
                contentDescription = app.label,
                colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.95f)),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                colorFilter = ColorFilter.colorMatrix(tintMatrix(Color.White)),
                alpha = 0.95f,
                modifier = Modifier
                    .fillMaxSize(0.7f)
                    .clip(shape),
            )
        }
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
