package com.myandroid.app.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp

/** Merkt sich, wo ein Symbol auf dem Bildschirm ist – die App "wächst" beim Öffnen von dort heraus. */
class BoundsHolder {
    var bounds: Rect? = null
}

@Composable
fun rememberBounds(): BoundsHolder = remember { BoundsHolder() }

fun Modifier.trackBounds(holder: BoundsHolder): Modifier =
    onGloballyPositioned { holder.bounds = it.boundsInWindow() }

/** Schatten, damit weißer Text auf jedem Hintergrundbild lesbar bleibt. */
val wallpaperTextShadow = Shadow(color = Color.Black.copy(alpha = 0.35f), offset = Offset(0f, 2f), blurRadius = 8f)

/**
 * Ein Platz im App-Raster: Symbol + Name darunter.
 * [onWallpaper] = true → weißer Text mit Schatten (für den Startbildschirm).
 * [onLongClick] = null → langes Drücken wird woanders behandelt (z. B. beim Ziehen).
 */
@Composable
fun GridTile(
    label: String,
    onWallpaper: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    bounds: BoundsHolder? = null,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(if (bounds != null) Modifier.trackBounds(bounds) else Modifier) { icon() }
        // Auf dem Startbildschirm kann man die Namen ausblenden (Einstellung "Namen anzeigen").
        if (onWallpaper && !LocalShowLabels.current) return@Column
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = if (onWallpaper) {
                MaterialTheme.typography.labelMedium.merge(TextStyle(shadow = wallpaperTextShadow))
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = if (onWallpaper) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Ordner-Symbol: bis zu 4 Mini-Symbole der Apps darin. */
@Composable
fun FolderIcon(apps: List<LauncherApp>, iconShape: IconShape, size: Dp, background: Color) {
    val padding = size * 0.14f
    val gap = 3.dp
    val mini = (size - padding * 2 - gap) / 2
    Box(
        modifier = Modifier
            .size(size)
            .clip(iconShape.toShape())
            .background(background)
            .padding(padding),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            apps.take(4).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { app -> AppIcon(app = app, size = mini, shape = iconShape) }
                }
            }
        }
    }
}

/**
 * Eine Zeile in der Listen-Ansicht der App-Liste: Symbol links, Name daneben.
 * [onLongClick] = null → langes Drücken wird woanders behandelt (z. B. beim Ziehen).
 */
@Composable
fun RowTile(
    label: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    bounds: BoundsHolder? = null,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(if (bounds != null) Modifier.trackBounds(bounds) else Modifier) { icon() }
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
