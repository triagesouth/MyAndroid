package com.myandroid.app.lockscreen

import android.app.WallpaperManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.myandroid.app.R
import com.myandroid.app.launcher.ui.gradientBitmap
import com.myandroid.app.launcher.ui.gradients
import com.myandroid.app.launcher.ui.loadPhoto
import com.myandroid.app.launcher.ui.wallpaperDir
import com.myandroid.app.ui.components.springClick
import java.io.File
import kotlin.math.absoluteValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ADD_PHOTO = "+"

/**
 * Sperrbildschirm anpassen wie beim iPhone:
 * oben zwischen Hintergründen wischen, unten Schrift, Farbe und Anzeigen wählen.
 */
@Composable
internal fun LockCustomizer(
    initial: LockStyle,
    onDone: (LockStyle) -> Unit,
    onCancel: () -> Unit,
    onNeedUnlock: (then: () -> Unit) -> Unit,
) {
    BackHandler(onBack = onCancel)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(initial) }
    var photosVersion by remember { mutableIntStateOf(0) }

    // Auswahl: + Foto, eigene Fotos, Farbverläufe, Samsungs Hintergrund
    val options = remember(photosVersion) {
        val photos = wallpaperDir(context).listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
        listOf(ADD_PHOTO) + photos.map { "p:" + it.name } + gradients.indices.map { "g:$it" } + listOf("")
    }
    val startPage = options.indexOf(initial.background).takeIf { it >= 0 } ?: 1
    val pager = rememberPagerState(initialPage = startPage) { options.size }

    // Gewischt → Hintergrund übernehmen
    LaunchedEffect(options) {
        snapshotFlow { pager.currentPage }.collect { page ->
            val option = options.getOrNull(page)
            if (option != null && option != ADD_PHOTO) draft = draft.copy(background = option)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(wallpaperDir(context), "photo_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
                    file.name
                }.getOrNull()
            }
            photosVersion++
            if (name != null) {
                draft = draft.copy(background = "p:$name")
                pager.scrollToPage(1)
            }
        }
    }

    fun alsoForHome() {
        scope.launch {
            val ok = withContext(Dispatchers.Default) {
                runCatching {
                    val m = context.resources.displayMetrics
                    val bg = draft.background
                    val bitmap = when {
                        bg.startsWith("g:") -> gradientBitmap(gradients[bg.removePrefix("g:").toInt()], m.widthPixels, m.heightPixels)
                        bg.startsWith("p:") -> loadPhoto(File(wallpaperDir(context), bg.removePrefix("p:")), maxOf(m.widthPixels, m.heightPixels) * 2)
                        else -> null
                    } ?: return@runCatching false
                    WallpaperManager.getInstance(context).setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                    true
                }.getOrDefault(false)
            }
            Toast.makeText(context, if (ok) R.string.wallpaper_applied else R.string.wallpaper_failed, Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Oben: Abbrechen – Fertig
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PillButton(stringResource(R.string.cancel), filled = false, onClick = onCancel)
                Spacer(Modifier.weight(1f))
                PillButton(stringResource(R.string.lock_done), filled = true) { onDone(draft) }
            }

            // Hintergründe zum Durchwischen, jeweils mit Vorschau deiner Uhr
            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = 70.dp),
                pageSpacing = 14.dp,
                modifier = Modifier.weight(1f),
            ) { page ->
                val option = options[page]
                val offset = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(vertical = 6.dp)
                        .graphicsLayer {
                            val s = lerp(1f, 0.86f, offset)
                            scaleX = s
                            scaleY = s
                            alpha = lerp(1f, 0.5f, offset)
                        }
                        .clip(RoundedCornerShape(32.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(32.dp))
                        .background(Color(0xFF1C1C1E)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (option == ADD_PHOTO) {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .springClick(0.97f) {
                                    onNeedUnlock {
                                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                            Text(stringResource(R.string.wallpaper_add), color = Color.White)
                        }
                    } else {
                        val preview = rememberLockBackground(option, 900)
                        if (preview != null) {
                            Image(preview, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else if (option.isEmpty()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = Color.White.copy(alpha = 0.7f))
                                Text(
                                    stringResource(R.string.lock_system_wallpaper),
                                    color = Color.White.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = draft.dim)),
                        )
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 36.dp),
                        ) { BigClock(draft, scale = 0.6f) }
                    }
                }
            }

            // Unten: Schrift, Farbe, Dicke, Abdunkeln, Anzeigen
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF1C1C1E))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LockFont.entries.forEach { font ->
                        val selected = draft.font == font
                        Box(
                            Modifier
                                .size(width = 64.dp, height = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) Color.White else Color.White.copy(alpha = 0.1f))
                                .springClick(0.9f) { draft = draft.copy(font = font) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "12",
                                fontFamily = font.family,
                                fontWeight = draft.weight,
                                fontSize = 24.sp,
                                color = if (selected) Color.Black else Color.White,
                            )
                        }
                    }
                    Box(
                        Modifier
                            .size(width = 64.dp, height = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .springClick(0.9f) { draft = draft.copy(bold = !draft.bold) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (draft.bold) stringResource(R.string.lock_thin) else stringResource(R.string.lock_bold),
                            color = Color.White,
                            fontWeight = if (draft.bold) FontWeight.Light else FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    lockColors.forEachIndexed { index, color ->
                        val selected = draft.colorIndex == index
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(if (selected) 3.dp else 0.dp, Color(0xFF0A84FF), CircleShape)
                                .springClick(0.85f) { draft = draft.copy(colorIndex = index) },
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.lock_dim), color = Color.White, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(12.dp))
                    Slider(
                        value = draft.dim,
                        onValueChange = { draft = draft.copy(dim = it) },
                        valueRange = 0f..0.7f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ToggleChip(stringResource(R.string.lock_show_battery), draft.showBattery) { draft = draft.copy(showBattery = it) }
                    ToggleChip(stringResource(R.string.lock_show_alarm), draft.showAlarm) { draft = draft.copy(showAlarm = it) }
                    ToggleChip(stringResource(R.string.lock_show_notifications), draft.showNotifications) {
                        draft = draft.copy(showNotifications = it)
                    }
                    if (draft.background.isNotEmpty()) {
                        PillButton(stringResource(R.string.lock_also_home), filled = false) { onNeedUnlock { alsoForHome() } }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun PillButton(label: String, filled: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (filled) Color.Black else Color.White,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (filled) Color.White else Color.White.copy(alpha = 0.15f))
            .springClick(0.92f, onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    )
}

@Composable
private fun ToggleChip(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Text(
        label,
        color = if (on) Color.Black else Color.White,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (on) Color.White else Color.White.copy(alpha = 0.12f))
            .springClick(0.92f) { onChange(!on) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}
