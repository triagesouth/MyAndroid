package com.myandroid.app.lockscreen

import android.app.AlarmManager
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.provider.MediaStore
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets as ComposeInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import com.myandroid.app.MyAndroidApplication
import com.myandroid.app.R
import com.myandroid.app.data.themes.resolveTheme
import com.myandroid.app.launcher.controlcenter.SystemControls
import com.myandroid.app.launcher.notifications.AppNotification
import com.myandroid.app.launcher.notifications.NotificationHub
import com.myandroid.app.launcher.ui.gradientBitmap
import com.myandroid.app.launcher.ui.gradients
import com.myandroid.app.launcher.ui.loadPhoto
import com.myandroid.app.launcher.ui.rememberClockNow
import com.myandroid.app.launcher.ui.wallpaperDir
import com.myandroid.app.ui.components.springClick
import com.myandroid.app.ui.theme.MyAndroidTheme
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Der MyAndroid-Sperrbildschirm: eigener Hintergrund, große Uhr, Akku, Wecker, Mitteilungen.
 * - Nach oben wischen → öffnen (mit Samsung-PIN fragt Samsung nach Fingerabdruck/PIN)
 * - Gedrückt halten → Hintergrund, Schrift und Farbe wählen (wie beim iPhone)
 */
class LockScreenActivity : ComponentActivity() {

    /** Nach dem Entsperren nicht schließen (z. B. weil gleich die Fotoauswahl kommt). */
    private var stayAfterUnlock = false

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Mit Fingerabdruck/PIN entsperrt → unser Bildschirm verschwindet.
            // Ohne Samsung-Sperre kommt das sofort beim Einschalten – dann bleiben wir, bis du hochwischst.
            if (intent.action == Intent.ACTION_USER_PRESENT && !stayAfterUnlock &&
                getSystemService(KeyguardManager::class.java).isDeviceSecure
            ) {
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        enableEdgeToEdge()
        window.insetsController?.let {
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(WindowInsets.Type.systemBars())
        }
        registerReceiver(unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT), RECEIVER_NOT_EXPORTED)

        val app = application as MyAndroidApplication
        val controls = SystemControls(this)
        val styles = LockStyleRepository(this)

        setContent {
            val settings by app.settingsRepository.settings.collectAsState(initial = null)
            val customThemes by app.themeRepository.customThemes.collectAsState(initial = emptyList())
            val style by styles.style.collectAsState(initial = null)
            val current = settings ?: return@setContent
            val lockStyle = style ?: return@setContent
            MyAndroidTheme(spec = resolveTheme(current.activeThemeId, customThemes), darkTheme = true) {
                LockScreen(
                    style = lockStyle,
                    controls = controls,
                    onSave = { new -> lifecycleScope.launch { styles.update { new } } },
                    onUnlock = { then -> unlock(then) },
                    onCamera = ::openCamera,
                )
            }
        }
    }

    /**
     * Entsperren. Ohne [then] schließt sich der Bildschirm danach.
     * Mit [then] (z. B. Mitteilung öffnen, Foto wählen) passiert das erst danach.
     */
    private fun unlock(then: (() -> Unit)?) {
        stayAfterUnlock = then != null
        val keyguard = getSystemService(KeyguardManager::class.java)
        val done = {
            if (then != null) then() else finish()
        }
        if (!keyguard.isKeyguardLocked) {
            done()
            return
        }
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = done()
                override fun onDismissCancelled() {
                    stayAfterUnlock = false
                }
            },
        )
    }

    private fun openCamera() {
        runCatching {
            startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(unlockReceiver) }
        super.onDestroy()
    }
}

/** Hintergrund laden: Farbverlauf, eigenes Foto oder nichts (dann scheint Samsungs Hintergrund durch). */
@Composable
internal fun rememberLockBackground(background: String, maxSide: Int): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, background, maxSide) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                when {
                    background.startsWith("g:") -> {
                        val colors = gradients.getOrNull(background.removePrefix("g:").toIntOrNull() ?: 0) ?: gradients[0]
                        gradientBitmap(colors, maxSide / 2, maxSide).asImageBitmap()
                    }
                    background.startsWith("p:") ->
                        loadPhoto(File(wallpaperDir(context), background.removePrefix("p:")), maxSide)?.asImageBitmap()
                    else -> null
                }
            }.getOrNull()
        }
    }
    return bitmap
}

@Composable
private fun LockScreen(
    style: LockStyle,
    controls: SystemControls,
    onSave: (LockStyle) -> Unit,
    onUnlock: ((() -> Unit)?) -> Unit,
    onCamera: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    var editing by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    val notifications by NotificationHub.notifications.collectAsState()
    val metrics = LocalContext.current.resources.displayMetrics
    val screenHeight = metrics.heightPixels.toFloat()
    val background = rememberLockBackground(style.background, maxOf(metrics.widthPixels, metrics.heightPixels))
    val progress = (-dragY.value / (screenHeight * 0.25f)).coerceIn(0f, 1f)

    BackHandler { if (editing) editing = false }

    Box(
        Modifier
            .fillMaxSize()
            .background(if (background == null && style.background.isNotEmpty()) Color.Black else Color.Transparent)
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { editing = true })
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dy -> scope.launch { dragY.snapTo((dragY.value + dy).coerceAtMost(0f)) } },
                    onDragEnd = {
                        scope.launch {
                            if (dragY.value < -size.height * 0.18f) onUnlock(null)
                            dragY.animateTo(0f, spring(dampingRatio = 0.8f))
                        }
                    },
                )
            },
    ) {
        // Hintergrund: zoomt beim Hochwischen leicht heran (wie beim iPhone)
        background?.let {
            Image(
                it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = 1f + progress * 0.08f
                        scaleX = s
                        scaleY = s
                    },
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (style.dim + progress * 0.3f).coerceAtMost(1f))),
        )

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(ComposeInsets.safeDrawing)
                .graphicsLayer {
                    translationY = dragY.value
                    alpha = 1f - progress * 0.8f
                }
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopBar(style, unlocking = progress > 0.6f)
            Spacer(Modifier.height(18.dp))
            BigClock(style)
            InfoLine(style)

            Spacer(Modifier.weight(1f))
            if (style.showNotifications) {
                NotificationStack(notifications) { note ->
                    onUnlock { runCatching { note.contentIntent?.send() } }
                }
            }
            BottomRow(
                torchOn = torchOn,
                onTorch = {
                    torchOn = !torchOn
                    controls.setTorch(torchOn)
                },
                onCamera = onCamera,
            )
        }

        AnimatedVisibility(
            visible = editing,
            enter = fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 1.08f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 1.08f),
        ) {
            LockCustomizer(
                initial = style,
                onDone = { new ->
                    onSave(new)
                    editing = false
                },
                onCancel = { editing = false },
                onNeedUnlock = { then -> onUnlock(then) },
            )
        }
    }
}

/** Oben: Schloss (öffnet sich beim Hochwischen) und Akku. */
@Composable
private fun TopBar(style: LockStyle, unlocking: Boolean) {
    val battery = rememberBattery()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
    ) {
        Icon(
            if (unlocking) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.Center)
                .size(22.dp),
        )
        if (style.showBattery && battery != null) {
            Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (battery.second) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                    contentDescription = null,
                    tint = if (battery.second) Color(0xFF7CFC9A) else Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Text("${battery.first} %", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Datum oben, darunter die große Uhr – in deiner Schrift und Farbe. */
@Composable
internal fun BigClock(style: LockStyle, scale: Float = 1f) {
    val now = rememberClockNow()
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val is24h = android.text.format.DateFormat.is24HourFormat(context)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            now.format(DateTimeFormatter.ofPattern(stringResource(R.string.clock_date_pattern), locale)),
            color = style.color.copy(alpha = 0.9f),
            fontSize = (18 * scale).sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            now.format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm")),
            color = style.color,
            fontSize = (92 * scale).sp,
            lineHeight = (100 * scale).sp,
            fontFamily = style.font.family,
            fontWeight = style.weight,
        )
    }
}

/** Nächster Wecker (falls gestellt). */
@Composable
private fun InfoLine(style: LockStyle) {
    if (!style.showAlarm) return
    val context = LocalContext.current
    val next = remember {
        context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime
    } ?: return
    val time = Instant.ofEpochMilli(next).atZone(ZoneId.systemDefault())
    val pattern = if (android.text.format.DateFormat.is24HourFormat(context)) "EE HH:mm" else "EE h:mm a"
    Row(
        Modifier
            .padding(top = 4.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.25f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = style.color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(time.format(DateTimeFormatter.ofPattern(pattern)), color = style.color, style = MaterialTheme.typography.labelLarge)
    }
}

/** Mitteilungen wie beim iPhone: unten gestapelt, mit App-Symbol. Antippen → entsperren und öffnen. */
@Composable
private fun NotificationStack(notifications: List<AppNotification>, onOpen: (AppNotification) -> Unit) {
    if (notifications.isEmpty()) return
    val shown = notifications.sortedByDescending { it.postTime }.take(3)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        shown.forEach { note -> NotificationCard(note) { onOpen(note) } }
        val more = notifications.size - shown.size
        if (more > 0) {
            Text(
                pluralStringResource(R.plurals.lock_more_notifications, more, more),
                color = Color.White.copy(alpha = 0.75f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun NotificationCard(note: AppNotification, onClick: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val icon = remember(note.packageName) {
        runCatching {
            val px = with(density) { 36.dp.roundToPx() }
            context.packageManager.getApplicationIcon(note.packageName).toBitmap(px, px).asImageBitmap()
        }.getOrNull()
    }
    val time = remember(note.postTime) {
        Instant.ofEpochMilli(note.postTime).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .springClick(0.97f, onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(
                icon,
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp)),
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    note.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(time, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
            }
            Text(note.text, color = Color.White.copy(alpha = 0.8f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Unten: Taschenlampe – Wisch-Balken – Kamera. */
@Composable
private fun BottomRow(torchOn: Boolean, onTorch: () -> Unit, onCamera: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp, start = 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundGlassButton(Icons.Rounded.FlashlightOn, active = torchOn, onClick = onTorch)
        Spacer(Modifier.weight(1f))
        SwipeHint()
        Spacer(Modifier.weight(1f))
        RoundGlassButton(Icons.Rounded.PhotoCamera, active = false, onClick = onCamera)
    }
}

/** "Nach oben wischen" mit sanft hüpfendem Balken. */
@Composable
private fun SwipeHint() {
    val bounce by rememberInfiniteTransition(label = "hint").animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "hintY",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.graphicsLayer { translationY = bounce * density }) {
        Text(stringResource(R.string.lock_swipe_up), color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .width(120.dp)
                .height(5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.85f)),
        )
    }
}

@Composable
private fun RoundGlassButton(icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.Black.copy(alpha = 0.35f))
            .springClick(0.85f, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (active) Color.Black else Color.White)
    }
}

/** Akkustand in Prozent und ob geladen wird. */
@Composable
private fun rememberBattery(): Pair<Int, Boolean>? {
    val context = LocalContext.current
    var state by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                if (level >= 0) {
                    state = (level * 100 / scale.coerceAtLeast(1)) to
                        (status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)
                }
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), Context.RECEIVER_NOT_EXPORTED)?.let { receiver.onReceive(context, it) }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return state
}
