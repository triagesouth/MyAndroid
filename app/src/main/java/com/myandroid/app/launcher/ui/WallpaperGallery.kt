package com.myandroid.app.launcher.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.myandroid.app.R
import com.myandroid.app.ui.components.springClick
import java.io.File
import kotlin.math.absoluteValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ein Hintergrund zur Auswahl: eingebauter Farbverlauf oder eigenes Foto. */
private sealed interface WallpaperOption {
    data class Gradient(val colors: IntArray) : WallpaperOption
    data class Photo(val file: File) : WallpaperOption
    data object AddPhoto : WallpaperOption
}

/** Eingebaute Farbverläufe (eigene Farben, keine fremden Bilder). */
internal val gradients = listOf(
    intArrayOf(0xFF1E3C72.toInt(), 0xFF6A3093.toInt(), 0xFFE94057.toInt()),
    intArrayOf(0xFF0F2027.toInt(), 0xFF203A43.toInt(), 0xFF2C5364.toInt()),
    intArrayOf(0xFFFF7E5F.toInt(), 0xFFFEB47B.toInt(), 0xFF6A82FB.toInt()),
    intArrayOf(0xFF00C9FF.toInt(), 0xFF92FE9D.toInt(), 0xFF0B3D2E.toInt()),
    intArrayOf(0xFF000000.toInt(), 0xFF1C1C1E.toInt(), 0xFF3A3A3C.toInt()),
    intArrayOf(0xFFFBD3E9.toInt(), 0xFFBB377D.toInt(), 0xFF2A0845.toInt()),
    intArrayOf(0xFF07010F.toInt(), 0xFF5B0E91.toInt(), 0xFF00F0FF.toInt()),
    intArrayOf(0xFFE0EAFC.toInt(), 0xFFCFDEF3.toInt(), 0xFF8EC5FC.toInt()),
)

internal fun wallpaperDir(context: Context) = File(context.filesDir, "wallpapers").apply { mkdirs() }

/** Farbverlauf als Bild in Bildschirmgröße. */
internal fun gradientBitmap(colors: IntArray, width: Int, height: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val paint = Paint().apply {
        shader = LinearGradient(0f, 0f, width * 0.6f, height.toFloat(), colors, null, Shader.TileMode.CLAMP)
    }
    Canvas(bitmap).drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    return bitmap
}

/** Foto verkleinert laden (für Vorschau oder Hintergrund). */
internal fun loadPhoto(file: File, maxSide: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
}

/**
 * Hintergrund-Galerie wie beim iPhone: Startbildschirm gedrückt halten → zwischen Hintergründen
 * hin und her wischen → für Startbildschirm, Sperrbildschirm oder beide übernehmen.
 * Eigene Fotos kommen über "+" dazu (nur das gewählte Bild wird kopiert).
 */
@Composable
fun WallpaperGallery(onOpenSettings: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photosVersion by remember { mutableIntStateOf(0) }
    val photos = remember(photosVersion) {
        wallpaperDir(context).listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
    }
    val options: List<WallpaperOption> =
        listOf(WallpaperOption.AddPhoto) + photos.map { WallpaperOption.Photo(it) } + gradients.map { WallpaperOption.Gradient(it) }
    val pager = rememberPagerState(initialPage = 1.coerceAtMost(options.lastIndex)) { options.size }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        File(wallpaperDir(context), "photo_${System.currentTimeMillis()}.jpg").outputStream().use { input.copyTo(it) }
                    }
                }
            }
            photosVersion++
            pager.scrollToPage(1)
        }
    }

    fun apply(option: WallpaperOption, flags: Int) {
        if (busy) return
        busy = true
        scope.launch {
            val ok = withContext(Dispatchers.Default) {
                runCatching {
                    val metrics = context.resources.displayMetrics
                    val bitmap = when (option) {
                        is WallpaperOption.Gradient -> gradientBitmap(option.colors, metrics.widthPixels, metrics.heightPixels)
                        is WallpaperOption.Photo -> loadPhoto(option.file, maxOf(metrics.widthPixels, metrics.heightPixels) * 2)
                        WallpaperOption.AddPhoto -> null
                    } ?: return@runCatching false
                    WallpaperManager.getInstance(context).setBitmap(bitmap, null, true, flags)
                    true
                }.getOrDefault(false)
            }
            busy = false
            Toast.makeText(context, if (ok) R.string.wallpaper_applied else R.string.wallpaper_failed, Toast.LENGTH_SHORT).show()
            if (ok) onClose()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.85f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.wallpaper_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f))
                        .springClick(0.9f, onOpenSettings),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Settings, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White) }
            }

            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = 56.dp),
                pageSpacing = 16.dp,
                modifier = Modifier.weight(1f),
            ) { page ->
                val option = options[page]
                // Die Karte in der Mitte ist groß, die daneben etwas kleiner (wie beim iPhone)
                val offset = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp)
                        .graphicsLayer {
                            val scale = lerp(1f, 0.86f, offset)
                            scaleX = scale
                            scaleY = scale
                            alpha = lerp(1f, 0.55f, offset)
                        }
                        .clip(RoundedCornerShape(36.dp))
                        .border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f), RoundedCornerShape(36.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    when (option) {
                        WallpaperOption.AddPhoto -> Box(
                            Modifier
                                .fillMaxSize()
                                .background(androidx.compose.ui.graphics.Color(0xFF1C1C1E))
                                .springClick(0.97f) {
                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(48.dp))
                                Text(stringResource(R.string.wallpaper_add), color = androidx.compose.ui.graphics.Color.White)
                            }
                        }
                        else -> {
                            val preview by produceState<ImageBitmap?>(null, option) {
                                value = withContext(Dispatchers.Default) {
                                    when (option) {
                                        is WallpaperOption.Gradient -> gradientBitmap(option.colors, 360, 780).asImageBitmap()
                                        is WallpaperOption.Photo -> loadPhoto(option.file, 900)?.asImageBitmap()
                                        WallpaperOption.AddPhoto -> null
                                    }
                                }
                            }
                            preview?.let {
                                Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            // Vorschau-Uhr wie auf dem Sperrbildschirm
                            Column(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val now = rememberClockNow()
                                Text(
                                    now.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),
                                    color = androidx.compose.ui.graphics.Color.White,
                                    fontSize = 64.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            // Übernehmen: Startbildschirm / Sperrbildschirm / beide
            val current = options.getOrNull(pager.currentPage)
            if (current != null && current != WallpaperOption.AddPhoto) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ApplyButton(R.string.wallpaper_home) { apply(current, WallpaperManager.FLAG_SYSTEM) }
                    ApplyButton(R.string.wallpaper_lock) { apply(current, WallpaperManager.FLAG_LOCK) }
                    ApplyButton(R.string.wallpaper_both) { apply(current, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK) }
                }
            } else {
                Spacer(Modifier.height(72.dp))
            }
        }
    }
}

@Composable
private fun ApplyButton(label: Int, onClick: () -> Unit) {
    Text(
        stringResource(label),
        color = androidx.compose.ui.graphics.Color.Black,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(CircleShape)
            .background(androidx.compose.ui.graphics.Color.White)
            .springClick(0.92f, onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    )
}
