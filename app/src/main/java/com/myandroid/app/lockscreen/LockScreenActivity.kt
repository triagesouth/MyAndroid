package com.myandroid.app.lockscreen

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myandroid.app.MyAndroidApplication
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.settings.ClockAlign
import com.myandroid.app.data.settings.ClockDate
import com.myandroid.app.data.themes.resolveTheme
import com.myandroid.app.launcher.controlcenter.SystemControls
import com.myandroid.app.launcher.notifications.NotificationHub
import com.myandroid.app.launcher.ui.ConfigurableClock
import com.myandroid.app.launcher.ui.WallpaperGallery
import com.myandroid.app.ui.components.springClick
import com.myandroid.app.ui.theme.MyAndroidTheme
import kotlinx.coroutines.launch

/**
 * Der MyAndroid-Sperrbildschirm: große Uhr, Mitteilungen, Taschenlampe & Kamera.
 * - Nach oben wischen → Samsungs echte Sperre (Fingerabdruck/PIN) übernimmt
 * - Gedrückt halten → Hintergrund-Galerie (zwischen Hintergründen wischen)
 */
class LockScreenActivity : ComponentActivity() {

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Mit Fingerabdruck/PIN entsperrt → unser Bildschirm verschwindet.
            // Ohne Samsung-Sperre kommt das sofort beim Einschalten – dann bleiben wir, bis du hochwischst.
            if (intent.action == Intent.ACTION_USER_PRESENT &&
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
            it.hide(WindowInsets.Type.navigationBars())
        }
        registerReceiver(unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT), RECEIVER_NOT_EXPORTED)

        val app = application as MyAndroidApplication
        val controls = SystemControls(this)

        setContent {
            val settings: AppSettings? by app.settingsRepository.settings.collectAsState(initial = null)
            val customThemes by app.themeRepository.customThemes.collectAsState(initial = emptyList())
            val current = settings ?: return@setContent
            MyAndroidTheme(spec = resolveTheme(current.activeThemeId, customThemes), darkTheme = true) {
                LockScreen(current, controls, onUnlock = ::unlock, onCamera = ::openCamera)
            }
        }
    }

    /** Nach oben gewischt: Samsungs Sperre fragt nach PIN/Fingerabdruck. */
    private fun unlock() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (!keyguard.isKeyguardLocked) {
            finish()
            return
        }
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = finish()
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

@Composable
private fun LockScreen(
    settings: AppSettings,
    controls: SystemControls,
    onUnlock: () -> Unit,
    onCamera: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    var galleryOpen by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    val notifications by NotificationHub.notifications.collectAsState()

    BackHandler { /* Zurück macht auf dem Sperrbildschirm nichts */ }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { galleryOpen = true })
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dy -> scope.launch { dragY.snapTo((dragY.value + dy).coerceAtMost(0f)) } },
                    onDragEnd = {
                        scope.launch {
                            if (dragY.value < -size.height * 0.18f) {
                                onUnlock()
                            }
                            dragY.animateTo(0f, spring(dampingRatio = 0.8f))
                        }
                    },
                )
            },
    ) {
        // Inhalt gleitet beim Hochwischen mit nach oben und wird blasser
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(ComposeInsets.safeDrawing)
                .graphicsLayer {
                    translationY = dragY.value
                    alpha = (1f + dragY.value / (size.height * 0.5f)).coerceIn(0f, 1f)
                }
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            // Große Uhr wie beim iPhone: mittig, Datum oben
            ConfigurableClock(settings.clock.copy(align = ClockAlign.CENTER, date = ClockDate.ABOVE))
            Spacer(Modifier.height(28.dp))

            // Mitteilungen (max. 4)
            notifications.take(4).forEach { item ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.text, color = Color.White.copy(alpha = 0.75f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(Modifier.weight(1f))

            // Unten: Taschenlampe – Hinweis – Kamera
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp, start = 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundGlassButton(Icons.Rounded.FlashlightOn, active = torchOn) {
                    torchOn = !torchOn
                    controls.setTorch(torchOn)
                }
                Spacer(Modifier.weight(1f))
                SwipeHint()
                Spacer(Modifier.weight(1f))
                RoundGlassButton(Icons.Rounded.PhotoCamera, active = false, onClick = onCamera)
            }
        }

        AnimatedVisibility(visible = galleryOpen, enter = fadeIn(tween(200)), exit = fadeOut(tween(180))) {
            WallpaperGallery(onOpenSettings = { galleryOpen = false }, onClose = { galleryOpen = false })
        }
    }
}

/** "Nach oben wischen" mit sanft hüpfendem Pfeil. */
@Composable
private fun SwipeHint() {
    val bounce by rememberInfiniteTransition(label = "hint").animateFloat(
        initialValue = 0f,
        targetValue = -8f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "hintY",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.graphicsLayer { translationY = bounce * density }) {
        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
        Text(stringResource(R.string.lock_swipe_up), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun RoundGlassButton(icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.White.copy(alpha = 0.18f))
            .springClick(0.88f, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (active) Color.Black else Color.White)
    }
}
