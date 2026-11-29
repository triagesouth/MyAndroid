package com.myandroid.app.launcher.controlcenter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp
import com.myandroid.app.launcher.notifications.AppNotification
import com.myandroid.app.launcher.ui.rememberClockNow
import com.myandroid.app.ui.components.springClick
import java.time.format.DateTimeFormatter

/** Farben des Control Centers: dunkel und gut lesbar – egal wie hell das Hintergrundbild ist. */
private val ModuleColor = Color(0xFF2C2C2E).copy(alpha = 0.94f)
private val ButtonColor = Color(0xFF48484A)
private val ModuleShape = RoundedCornerShape(28.dp)

/**
 * Das MyAndroid Control Center (auf dem Startbildschirm nach unten wischen).
 * Aufbau wie beim iPhone: Verbindungen, Musik, Schalter, zwei große Regler, darunter weitere Kacheln.
 * Schließen: nach oben wischen, daneben tippen, Zurück oder Home.
 */
@Composable
fun ControlCenter(
    controls: SystemControls,
    hiddenTiles: Set<String>,
    onOpenMyAndroid: () -> Unit,
    onClose: () -> Unit,
    onOpenRecents: () -> Unit = {},
    notifications: List<AppNotification> = emptyList(),
    appFor: (String) -> LauncherApp? = { null },
    iconShape: IconShape = IconShape.CIRCLE,
    /** Ist der private Ordner gerade sichtbar (entsperrt)? */
    privateVisible: Boolean = false,
    /** Antippen: versteckt → entsperren & zeigen, sichtbar → komplett verstecken. */
    onTogglePrivate: () -> Unit = {},
) {
    BackHandler(onBack = onClose)
    val accent = MaterialTheme.colorScheme.primary
    val closeThresholdPx = with(LocalDensity.current) { 40.dp.toPx() }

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
    val canWrite = controls.canWriteSettings

    fun openAndClose(action: () -> Unit): () -> Unit = {
        action()
        onClose()
    }

    fun needsWrite(action: () -> Unit): () -> Unit = {
        if (canWrite) action() else openAndClose(controls::requestWriteSettings)()
    }

    fun tile(id: String) = ccTileCatalog.first { it.id == id }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0D).copy(alpha = 0.86f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            )
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onVerticalDrag = { _, amount -> total += amount },
                    onDragEnd = { if (total < -closeThresholdPx) onClose() },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Header(controls, onEdit = openAndClose(onOpenMyAndroid))

            // Reihe 1: Verbindungen (2×2) + Musik
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Module(Modifier.weight(1f).aspectRatio(1f)) {
                    Column(
                        Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            RoundButton(tile("airplane").icon, Color(0xFFFF9F0A), false, openAndClose(controls::openAirplaneSettings))
                            RoundButton(tile("internet").icon, Color(0xFF30D158), false, openAndClose(controls::openInternetPanel))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            RoundButton(tile("wifi").icon, Color(0xFF0A84FF), false, openAndClose(controls::openWifiPanel))
                            RoundButton(tile("bluetooth").icon, Color(0xFF0A84FF), false, openAndClose(controls::openBluetoothSettings))
                        }
                    }
                }
                Module(Modifier.weight(1f).aspectRatio(1f)) { MediaModule(controls) }
            }

            // Reihe 2: vier Schalter + zwei große Regler
            Row(Modifier.height(170.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        SquareToggle(tile("torch").icon, torchOn && controls.hasTorch, accent, Modifier.weight(1f)) {
                            if (controls.hasTorch) controls.setTorch(!torchOn)
                        }
                        SquareToggle(tile("rotate").icon, autoRotate, accent, Modifier.weight(1f), needsWrite {
                            controls.setAutoRotate(!autoRotate)
                            autoRotate = !autoRotate
                        })
                    }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        SquareToggle(tile("vibrate").icon, vibrate, accent, Modifier.weight(1f)) {
                            controls.setVibrate(!vibrate)
                            vibrate = controls.isVibrate()
                        }
                        SquareToggle(tile("auto_brightness").icon, autoBrightness, accent, Modifier.weight(1f), needsWrite {
                            controls.setAutoBrightness(!autoBrightness)
                            autoBrightness = !autoBrightness
                        })
                    }
                }
                VerticalSlider(
                    value = brightness,
                    icon = Icons.Rounded.BrightnessHigh,
                    width = 74.dp,
                    onChange = { value ->
                        if (canWrite) {
                            brightness = value
                            autoBrightness = false
                            controls.setBrightness(value)
                        }
                    },
                    onLockedTap = if (canWrite) null else openAndClose(controls::requestWriteSettings),
                )
                VerticalSlider(
                    value = volume,
                    icon = Icons.Rounded.VolumeUp,
                    width = 74.dp,
                    onChange = { value ->
                        volume = value
                        controls.setVolume(value)
                    },
                    onLockedTap = null,
                )
            }

            // Weitere Kacheln (in MyAndroid → Control Center auswählbar)
            val fixed = setOf("airplane", "internet", "wifi", "bluetooth", "torch", "rotate", "vibrate", "auto_brightness")
            val extra = ccTileCatalog.filter { it.id !in fixed && it.id !in hiddenTiles }
            // Erste Kachel: Sicherer Ordner (aktiv = auf dem Startbildschirm sichtbar)
            val tiles: List<CcTileInfo?> = listOf(null) + extra
            tiles.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEach { info ->
                        if (info == null) {
                            SquareToggle(
                                if (privateVisible) Icons.Rounded.FolderOpen else Icons.Rounded.FolderSpecial,
                                privateVisible,
                                accent,
                                Modifier.weight(1f).aspectRatio(1f),
                                onTogglePrivate,
                            )
                            return@forEach
                        }
                        val action: () -> Unit = when (info.id) {
                            "hotspot" -> openAndClose(controls::openHotspotSettings)
                            "nfc" -> openAndClose(controls::openNfcPanel)
                            "location" -> openAndClose(controls::openLocationSettings)
                            "dnd" -> openAndClose(controls::openDoNotDisturb)
                            "battery_saver" -> openAndClose(controls::openBatterySaver)
                            "cast" -> openAndClose(controls::openCastSettings)
                            "camera" -> openAndClose(controls::openCamera)
                            "alarm" -> openAndClose(controls::openAlarms)
                            "timer" -> openAndClose(controls::openTimers)
                            "calculator" -> openAndClose(controls::openCalculator)
                            "settings" -> openAndClose(controls::openSettings)
                            "recents" -> {
                                {
                                    onClose()
                                    onOpenRecents()
                                }
                            }
                            else -> openAndClose(onOpenMyAndroid)
                        }
                        SquareToggle(info.icon, false, accent, Modifier.weight(1f).aspectRatio(1f), action)
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            // Mitteilungen
            NotificationList(notifications, appFor, iconShape, onOpened = onClose)

            // Griff: nach oben wischen zum Schließen
            Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(width = 44.dp, height = 5.dp)
                        .background(Color.White.copy(alpha = 0.5f), CircleShape),
                )
            }
        }
    }
}

/** Breites Modul mit Ordner-Bild: zeigt, ob der private Ordner sichtbar oder versteckt ist. */
@Composable
private fun PrivateFolderModule(visible: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ModuleShape)
            .background(if (visible) Color.White else ModuleColor)
            .springClick(0.96f, onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (visible) accent else ButtonColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (visible) Icons.Rounded.FolderOpen else Icons.Rounded.FolderSpecial,
                contentDescription = null,
                tint = Color.White,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.private_folder_title),
                style = MaterialTheme.typography.titleMedium,
                color = if (visible) Color(0xFF1C1C1E) else Color.White,
            )
            Text(
                stringResource(if (visible) R.string.private_state_visible else R.string.private_state_hidden),
                style = MaterialTheme.typography.bodySmall,
                color = if (visible) Color(0xFF3A3A3C) else Color.White.copy(alpha = 0.6f),
            )
        }
        Icon(
            if (visible) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
            contentDescription = null,
            tint = if (visible) accent else Color.White.copy(alpha = 0.7f),
        )
    }
}

/** Oben: Datum, Akku, Bearbeiten – kurz und klein. */
@Composable
private fun Header(controls: SystemControls, onEdit: () -> Unit) {
    val now = rememberClockNow()
    val locale = LocalConfiguration.current.locales[0]
    val battery = remember { controls.batteryPercent() }
    val charging = remember { controls.isCharging() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            now.format(DateTimeFormatter.ofPattern(stringResource(R.string.clock_date_pattern), locale)),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
        Text("$battery %", style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.padding(start = 4.dp, end = 12.dp))
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(ButtonColor)
                .springClick(0.9f, onEdit),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cc_customize), tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

/** Abgerundete Glas-Fläche für ein Modul. */
@Composable
private fun Module(modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clip(ModuleShape)
            .background(ModuleColor),
    ) { content() }
}

/** Runder Knopf im Verbindungs-Modul. */
@Composable
private fun RoundButton(icon: ImageVector, color: Color, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (active) color else ButtonColor)
            .springClick(0.9f, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
    }
}

/** Quadratischer Schalter: aktiv = weiß mit farbigem Symbol (wie iOS). */
@Composable
private fun SquareToggle(icon: ImageVector, active: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(22.dp))
            .background(if (active) Color.White else ModuleColor)
            .springClick(0.9f, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (active) accent else Color.White, modifier = Modifier.size(26.dp))
    }
}

/** Musik: Titel-Symbol oben, darunter zurück / Play-Pause / weiter. */
@Composable
private fun MediaModule(controls: SystemControls) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ButtonColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            MediaButton(Icons.Rounded.SkipPrevious, 26.dp) { controls.previous() }
            MediaButton(Icons.Rounded.PlayArrow, 38.dp) { controls.playPause() }
            MediaButton(Icons.Rounded.SkipNext, 26.dp) { controls.next() }
        }
    }
}

@Composable
private fun MediaButton(icon: ImageVector, size: Dp, onClick: () -> Unit) {
    Icon(
        icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier
            .clip(CircleShape)
            .springClick(0.9f, onClick)
            .padding(6.dp)
            .size(size),
    )
}

/**
 * Großer senkrechter Regler wie beim iPhone: von unten gefüllt, mit dem Finger hoch/runter ziehen.
 * [onLockedTap] != null → Regler ist gesperrt (Erlaubnis fehlt), Tippen fragt danach.
 */
@Composable
private fun VerticalSlider(
    value: Float,
    icon: ImageVector,
    width: Dp,
    onChange: (Float) -> Unit,
    onLockedTap: (() -> Unit)?,
) {
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    BoxWithConstraints(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .clip(ModuleShape)
            .background(ModuleColor)
            .pointerInput(onLockedTap) {
                if (onLockedTap != null) {
                    detectTapGestures { onLockedTap() }
                } else {
                    detectVerticalDragGestures { _, dy ->
                        change((current - dy / size.height).coerceIn(0f, 1f))
                    }
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(maxHeight * value.coerceIn(0f, 1f))
                .background(Color.White),
        )
        Icon(
            icon,
            contentDescription = null,
            tint = if (value > 0.15f) Color(0xFF3A3A3C) else Color.White,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}
