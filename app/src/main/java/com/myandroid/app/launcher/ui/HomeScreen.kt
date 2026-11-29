package com.myandroid.app.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Schatten, damit weißer Text auf jedem Hintergrundbild lesbar bleibt. */
private val textShadow = Shadow(color = Color.Black.copy(alpha = 0.35f), offset = Offset(0f, 2f), blurRadius = 8f)

/**
 * Der Startbildschirm: Uhr oben, Dock unten.
 * Nach oben wischen = alle Apps. Lange drücken = MyAndroid-Einstellungen.
 */
@Composable
fun HomeScreen(
    dock: List<LauncherApp>,
    iconShape: IconShape,
    onLaunch: (LauncherApp) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenMyAndroid: () -> Unit,
) {
    val swipeThresholdPx = with(LocalDensity.current) { 60.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onVerticalDrag = { _, dragAmount -> total += dragAmount },
                    onDragEnd = { if (total < -swipeThresholdPx) onOpenDrawer() },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { onOpenMyAndroid() })
            }
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Clock(modifier = Modifier.padding(start = 28.dp, top = 48.dp))

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Alle Apps",
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onOpenDrawer)
                    .padding(8.dp),
            )
            if (dock.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    dock.forEach { app ->
                        AppIcon(
                            app = app,
                            size = 56.dp,
                            shape = iconShape,
                            modifier = Modifier
                                .clip(iconShape.toShape())
                                .clickable { onLaunch(app) },
                        )
                    }
                }
            }
        }
    }
}

/** Große Uhr mit Datum. Aktualisiert sich genau zum Minutenwechsel. */
@Composable
private fun Clock(modifier: Modifier = Modifier) {
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            val millisToNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
            delay(millisToNextMinute)
        }
    }
    val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
    val dateFormat = DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.getDefault())

    Column(modifier = modifier) {
        Text(
            text = now.format(timeFormat),
            style = MaterialTheme.typography.displayLarge.merge(TextStyle(shadow = textShadow)),
            color = Color.White,
        )
        Text(
            text = now.format(dateFormat),
            style = MaterialTheme.typography.titleMedium.merge(TextStyle(shadow = textShadow)),
            color = Color.White.copy(alpha = 0.9f),
        )
    }
}
