package com.myandroid.app.launcher.controlcenter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.ui.theme.opaqueSurfaceColor

/** Eine Kachel im Control Center. [active] = null → normaler Knopf, sonst Schalter (an/aus). */
private data class Tile(
    val label: String,
    val icon: ImageVector,
    val active: Boolean?,
    val onClick: () -> Unit,
)

/**
 * Das MyAndroid Control Center: von oben auf dem Startbildschirm herunterziehen.
 * Schließen: nach oben wischen, daneben tippen, Zurück oder Home.
 */
@Composable
fun ControlCenter(
    controls: SystemControls,
    onOpenMyAndroid: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val closeThresholdPx = with(LocalDensity.current) { 50.dp.toPx() }

    var torchOn by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val stop = controls.observeTorch { torchOn = it }
        onDispose { stop() }
    }
    var autoRotate by remember { mutableStateOf(controls.isAutoRotate()) }
    var brightness by remember { mutableFloatStateOf(controls.getBrightness()) }
    var volume by remember { mutableFloatStateOf(controls.getVolume()) }
    val canWrite = controls.canWriteSettings

    // Öffnet eine System-Seite und schließt das Control Center dabei.
    fun openAndClose(action: () -> Unit): () -> Unit = {
        action()
        onClose()
    }

    val tiles = buildList {
        if (controls.hasTorch) {
            add(Tile(stringResource(R.string.cc_torch), Icons.Rounded.FlashlightOn, torchOn) { controls.setTorch(!torchOn) })
        }
        add(
            Tile(stringResource(R.string.cc_rotate), Icons.Rounded.ScreenRotation, autoRotate) {
                if (canWrite) {
                    controls.setAutoRotate(!autoRotate)
                    autoRotate = !autoRotate
                } else {
                    controls.requestWriteSettings()
                    onClose()
                }
            },
        )
        add(Tile(stringResource(R.string.cc_internet), Icons.Rounded.Language, null, openAndClose(controls::openInternetPanel)))
        add(Tile(stringResource(R.string.cc_wifi), Icons.Rounded.Wifi, null, openAndClose(controls::openWifiPanel)))
        add(Tile(stringResource(R.string.cc_bluetooth), Icons.Rounded.Bluetooth, null, openAndClose(controls::openBluetoothSettings)))
        add(Tile(stringResource(R.string.cc_dnd), Icons.Rounded.DoNotDisturbOn, null, openAndClose(controls::openDoNotDisturb)))
        add(Tile(stringResource(R.string.cc_camera), Icons.Rounded.PhotoCamera, null, openAndClose(controls::openCamera)))
        add(Tile(stringResource(R.string.cc_settings), Icons.Rounded.Settings, null, openAndClose(controls::openSettings)))
        add(Tile(stringResource(R.string.app_name), Icons.Rounded.Palette, null, openAndClose(onOpenMyAndroid)))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
    ) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .background(opaqueSurfaceColor())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .pointerInput(Unit) {
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onVerticalDrag = { _, amount -> total += amount },
                        onDragEnd = { if (total < -closeThresholdPx) onClose() },
                    )
                }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.cc_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            tiles.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { tile -> TileView(tile, Modifier.weight(1f)) }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            // Helligkeit
            Text(stringResource(R.string.cc_brightness), style = MaterialTheme.typography.labelLarge)
            if (canWrite) {
                Slider(value = brightness, onValueChange = {
                    brightness = it
                    controls.setBrightness(it)
                })
            } else {
                FilledTonalButton(onClick = openAndClose(controls::requestWriteSettings), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cc_allow_settings))
                }
            }

            // Lautstärke (Medien)
            Text(stringResource(R.string.cc_volume), style = MaterialTheme.typography.labelLarge)
            Slider(value = volume, onValueChange = {
                volume = it
                controls.setVolume(it)
            })

            // Griff: nach oben wischen zum Schließen
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), CircleShape),
                )
            }
        }
    }
}

@Composable
private fun TileView(tile: Tile, modifier: Modifier) {
    val active = tile.active == true
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = tile.onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            tile.icon,
            contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            tile.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
