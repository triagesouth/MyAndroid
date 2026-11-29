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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.launcher.ui.rememberClockNow
import com.myandroid.app.ui.theme.opaqueSurfaceColor
import java.time.format.DateTimeFormatter

/** Eine Kachel im Control Center. [active] = null → normaler Knopf, sonst Schalter (an/aus). */
private data class Tile(
    val label: String,
    val icon: ImageVector,
    val active: Boolean?,
    val onClick: () -> Unit,
)

/**
 * Das MyAndroid Control Center: auf dem Startbildschirm nach unten wischen.
 * Oben: Uhrzeit und Akku. Dann Musik, Kacheln und Regler.
 * Schließen: nach oben wischen, daneben tippen, Zurück oder Home.
 */
@Composable
fun ControlCenter(
    controls: SystemControls,
    hiddenTiles: Set<String>,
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
    var autoBrightness by remember { mutableStateOf(controls.isAutoBrightness()) }
    var vibrate by remember { mutableStateOf(controls.isVibrate()) }
    var brightness by remember { mutableFloatStateOf(controls.getBrightness()) }
    var volume by remember { mutableFloatStateOf(controls.getVolume()) }
    var ringVolume by remember { mutableFloatStateOf(controls.getRingVolume()) }
    var torchLevel by remember { mutableFloatStateOf(controls.torchMaxLevel.toFloat()) }
    val canWrite = controls.canWriteSettings

    // Öffnet eine System-Seite und schließt das Control Center dabei.
    fun openAndClose(action: () -> Unit): () -> Unit = {
        action()
        onClose()
    }

    // Braucht "Systemeinstellungen ändern" – sonst einmal um Erlaubnis bitten.
    fun needsWrite(action: () -> Unit): () -> Unit = {
        if (canWrite) action() else openAndClose(controls::requestWriteSettings)()
    }

    val tiles = ccTileCatalog.filter { it.id !in hiddenTiles }.mapNotNull { info ->
        val label = stringResource(info.label)
        when (info.id) {
            "torch" -> if (controls.hasTorch) Tile(label, info.icon, torchOn) { controls.setTorch(!torchOn) } else null
            "rotate" -> Tile(label, info.icon, autoRotate, needsWrite {
                controls.setAutoRotate(!autoRotate)
                autoRotate = !autoRotate
            })
            "vibrate" -> Tile(label, info.icon, vibrate) {
                controls.setVibrate(!vibrate)
                vibrate = controls.isVibrate()
            }
            "auto_brightness" -> Tile(label, info.icon, autoBrightness, needsWrite {
                controls.setAutoBrightness(!autoBrightness)
                autoBrightness = !autoBrightness
            })
            "internet" -> Tile(label, info.icon, null, openAndClose(controls::openInternetPanel))
            "wifi" -> Tile(label, info.icon, null, openAndClose(controls::openWifiPanel))
            "bluetooth" -> Tile(label, info.icon, null, openAndClose(controls::openBluetoothSettings))
            "airplane" -> Tile(label, info.icon, null, openAndClose(controls::openAirplaneSettings))
            "hotspot" -> Tile(label, info.icon, null, openAndClose(controls::openHotspotSettings))
            "nfc" -> Tile(label, info.icon, null, openAndClose(controls::openNfcPanel))
            "location" -> Tile(label, info.icon, null, openAndClose(controls::openLocationSettings))
            "dnd" -> Tile(label, info.icon, null, openAndClose(controls::openDoNotDisturb))
            "battery_saver" -> Tile(label, info.icon, null, openAndClose(controls::openBatterySaver))
            "cast" -> Tile(label, info.icon, null, openAndClose(controls::openCastSettings))
            "camera" -> Tile(label, info.icon, null, openAndClose(controls::openCamera))
            "alarm" -> Tile(label, info.icon, null, openAndClose(controls::openAlarms))
            "timer" -> Tile(label, info.icon, null, openAndClose(controls::openTimers))
            "calculator" -> Tile(label, info.icon, null, openAndClose(controls::openCalculator))
            "settings" -> Tile(label, info.icon, null, openAndClose(controls::openSettings))
            "myandroid" -> Tile(label, info.icon, null, openAndClose(onOpenMyAndroid))
            else -> null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
    ) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(10.dp)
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Header(controls, onEdit = openAndClose(onOpenMyAndroid))

            MediaCard(controls)

            // Kacheln: 4 pro Reihe
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tiles.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { tile -> TileView(tile, Modifier.weight(1f)) }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            // Regler
            if (canWrite) {
                SliderRow(Icons.Rounded.BrightnessMedium, brightness) {
                    brightness = it
                    autoBrightness = false
                    controls.setBrightness(it)
                }
            } else {
                FilledTonalButton(onClick = openAndClose(controls::requestWriteSettings), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cc_allow_settings))
                }
            }
            SliderRow(Icons.Rounded.VolumeUp, volume) {
                volume = it
                controls.setVolume(it)
            }
            SliderRow(Icons.Rounded.NotificationsActive, ringVolume) {
                ringVolume = it
                controls.setRingVolume(it)
            }
            if (torchOn && controls.torchMaxLevel > 1) {
                SliderRow(Icons.Rounded.FlashlightOn, torchLevel / controls.torchMaxLevel) {
                    torchLevel = (it * controls.torchMaxLevel).coerceAtLeast(1f)
                    controls.setTorchStrength(torchLevel.toInt())
                }
            }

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

/** Kopfzeile: Uhrzeit, Datum, Akku und "Anpassen". */
@Composable
private fun Header(controls: SystemControls, onEdit: () -> Unit) {
    val now = rememberClockNow()
    val locale = LocalConfiguration.current.locales[0]
    val battery = remember { controls.batteryPercent() }
    val charging = remember { controls.isCharging() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), style = MaterialTheme.typography.headlineMedium)
            Text(
                now.format(DateTimeFormatter.ofPattern(stringResource(R.string.clock_date_pattern), locale)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            if (charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text("$battery %", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp))
        IconButton(onClick = onEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cc_customize))
        }
    }
}

/** Musik steuern: zurück, Play/Pause, weiter – für die App, die gerade Musik spielt. */
@Composable
private fun MediaCard(controls: SystemControls) {
    var playing by remember { mutableStateOf(controls.isMusicPlaying()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(if (playing) R.string.cc_music_playing else R.string.cc_music),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = { controls.previous() }) { Icon(Icons.Rounded.SkipPrevious, contentDescription = null) }
        IconButton(onClick = {
            controls.playPause()
            playing = !playing
        }) { Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.cc_play_pause)) }
        IconButton(onClick = { controls.next() }) { Icon(Icons.Rounded.SkipNext, contentDescription = null) }
    }
}

@Composable
private fun SliderRow(icon: ImageVector, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Slider(value = value, onValueChange = onChange, modifier = Modifier.weight(1f))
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
            .padding(vertical = 12.dp, horizontal = 4.dp),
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
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
