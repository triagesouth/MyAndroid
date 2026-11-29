package com.myandroid.app.launcher.ui

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp
import com.myandroid.app.launcher.RecentApp
import com.myandroid.app.launcher.RecentAppsSource
import com.myandroid.app.ui.components.springClick
import kotlin.math.abs

/**
 * Eigene Ansicht "Zuletzt benutzt": große Karten zum Durchwischen.
 * (Samsungs echte Übersicht der offenen Apps kann eine normale App nicht ersetzen –
 * das hier ist der Ersatz im MyAndroid-Launcher.)
 */
@Composable
fun RecentsOverlay(
    apps: List<LauncherApp>,
    iconShape: IconShape,
    onLaunch: (LauncherApp) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val hasAccess = remember { RecentAppsSource.hasAccess(context) }
    val recents by produceState<List<RecentApp>?>(null, apps) {
        value = RecentAppsSource.recent(context, apps)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0D).copy(alpha = 0.9f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(R.string.recents_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                modifier = Modifier.padding(bottom = 24.dp),
            )
            when {
                !hasAccess -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.recents_need_access),
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 40.dp, vertical = 12.dp),
                    )
                    Button(onClick = {
                        RecentAppsSource.requestAccess(context)
                        onClose()
                    }) { Text(stringResource(R.string.recents_allow)) }
                }
                recents?.isEmpty() == true -> Text(stringResource(R.string.recents_empty), color = Color.White.copy(alpha = 0.8f))
                else -> RecentCarousel(recents.orEmpty(), iconShape, onLaunch)
            }
        }
    }
}

/** Waagerechte Karten – die mittlere ist groß, die seitlichen etwas kleiner (wie eine Kartenreihe). */
@Composable
private fun RecentCarousel(recents: List<RecentApp>, iconShape: IconShape, onLaunch: (LauncherApp) -> Unit) {
    val listState = rememberLazyListState()
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 70.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(recents, key = { _, r -> r.app.key }) { index, recent ->
            Column(
                modifier = Modifier
                    .width(220.dp)
                    .height(340.dp)
                    .graphicsLayer {
                        // Je weiter von der Mitte entfernt, desto kleiner und blasser
                        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                        if (info != null) {
                            val center = listState.layoutInfo.viewportEndOffset / 2f
                            val itemCenter = info.offset + info.size / 2f
                            val distance = (abs(center - itemCenter) / center).coerceIn(0f, 1f)
                            val scale = 1f - distance * 0.12f
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - distance * 0.4f
                        }
                    }
                    .clip(RoundedCornerShape(32.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF3A3A3C), Color(0xFF1C1C1E))))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(32.dp))
                    .springClick(0.94f) { onLaunch(recent.app) }
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AppIcon(app = recent.app, size = 96.dp, shape = iconShape)
                Spacer(Modifier.height(20.dp))
                Text(
                    recent.app.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    DateUtils.getRelativeTimeSpanString(recent.lastUsedMillis).toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.6f),
                )
            }
        }
    }
    Spacer(Modifier.size(1.dp))
}
