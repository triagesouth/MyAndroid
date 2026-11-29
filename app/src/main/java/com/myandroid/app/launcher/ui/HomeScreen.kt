package com.myandroid.app.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.HomeStyle
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp
import com.myandroid.app.ui.theme.LocalAnimationScale
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HOME_COLUMNS = 4

/**
 * Der Startbildschirm – in zwei Stilen:
 * - CLASSIC: große Uhr oben, Apps unten über dem Dock
 * - IOS: Widget-Karte oben, App-Raster darunter, Such-Leiste und Glas-Dock unten (wie beim iPhone)
 *
 * Nach oben wischen = alle Apps. Nach unten wischen = Control Center. Freie Fläche lange drücken = MyAndroid.
 * App gedrückt halten und ziehen: auf eine andere App = neuer Ordner, an den Rand = umsortieren.
 *
 * [entranceKey] ändert sich, wenn der Startbildschirm wieder erscheint → kurze "Einflug"-Animation.
 */
@Composable
fun HomeScreen(
    entries: List<HomeEntry>,
    dock: List<LauncherApp>,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
    onDrop: (DropResult) -> Unit,
    onOpenControlCenter: () -> Unit,
    homeStyle: HomeStyle,
    entranceKey: Int,
    widgets: @Composable () -> Unit,
) {
    val swipeThresholdPx = with(LocalDensity.current) { 60.dp.toPx() }
    val entrance = rememberEntranceAnimation(entranceKey)

    Box(modifier = Modifier.fillMaxSize()) {
        // Unterste Ebene: fängt Wischen und langes Drücken auf freien Flächen ab.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onVerticalDrag = { _, dragAmount -> total += dragAmount },
                        onDragEnd = {
                            when {
                                total < -swipeThresholdPx -> actions.openDrawer() // nach oben: alle Apps
                                total > swipeThresholdPx -> onOpenControlCenter() // nach unten: Control Center
                            }
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(onLongPress = { actions.openMyAndroid() })
                },
        )

        // Obere Ebene: der sichtbare Inhalt.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            when (homeStyle) {
                HomeStyle.CLASSIC -> {
                    Clock(modifier = Modifier.padding(start = 12.dp, top = 36.dp).entranceTop(entrance))
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.entranceTop(entrance)) { widgets() }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.entranceZoom(entrance)) { HomeGrid(entries, iconShape, actions, drag, onDrop) }
                    Spacer(Modifier.height(12.dp))
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.all_apps),
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(onClick = actions.openDrawer)
                            .padding(8.dp),
                    )
                    Box(Modifier.entranceZoom(entrance)) { Dock(dock, iconShape, actions, drag, glass = false) }
                }

                HomeStyle.IOS -> {
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.entranceTop(entrance)) { ClockWidget() }
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.entranceTop(entrance)) { widgets() }
                    Spacer(Modifier.height(18.dp))
                    Box(Modifier.entranceZoom(entrance)) { HomeGrid(entries, iconShape, actions, drag, onDrop) }
                    Spacer(Modifier.weight(1f))
                    SearchPill(
                        onClick = actions.openDrawer,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .entranceZoom(entrance),
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.entranceZoom(entrance)) { Dock(dock, iconShape, actions, drag, glass = true) }
                }
            }
        }
    }
}

// ---------- Einflug-Animation ----------

/** Werte der Einflug-Animation: Zoom (1 = normal), Deckkraft, Verschiebung der oberen Teile. */
private class EntranceState(
    val scale: Animatable<Float, AnimationVector1D>,
    val alpha: Animatable<Float, AnimationVector1D>,
    val offsetDp: Animatable<Float, AnimationVector1D>,
)

/**
 * Wie beim iPhone: Kommt man zum Startbildschirm zurück, "fliegen" die Apps leicht
 * vergrößert herein und federn an ihren Platz. Uhr und Widgets gleiten von oben herein.
 */
@Composable
private fun rememberEntranceAnimation(key: Int): EntranceState {
    val speed = LocalAnimationScale.current
    val state = remember {
        EntranceState(Animatable(1f), Animatable(1f), Animatable(0f))
    }
    LaunchedEffect(key) {
        if (key == 0 || speed == 0f) return@LaunchedEffect
        state.scale.snapTo(1.14f)
        state.alpha.snapTo(0f)
        state.offsetDp.snapTo(-28f)
        // Federn statt starrer Zeit – wirkt natürlicher. Langsameres Tempo = weichere Feder.
        val stiffness = Spring.StiffnessLow / speed.coerceAtLeast(0.3f)
        launch { state.scale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = stiffness)) }
        launch { state.alpha.animateTo(1f, tween((320 * speed).toInt())) }
        launch { state.offsetDp.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = stiffness)) }
    }
    return state
}

private fun Modifier.entranceZoom(state: EntranceState): Modifier = graphicsLayer {
    scaleX = state.scale.value
    scaleY = state.scale.value
    alpha = state.alpha.value
}

private fun Modifier.entranceTop(state: EntranceState): Modifier = graphicsLayer {
    translationY = state.offsetDp.value * density
    alpha = state.alpha.value
}

// ---------- iPhone-Stil: Bausteine ----------

/** Mattes "Glas" wie beim iPhone: halb durchsichtiges Weiß mit feinem hellem Rand. */
private fun Modifier.glass(shape: Shape): Modifier = this
    .clip(shape)
    .background(Color.White.copy(alpha = 0.18f))
    .border(1.dp, Color.White.copy(alpha = 0.22f), shape)

/** Große Uhr-Karte oben (iPhone-Widget-Stil): Wochentag, Uhrzeit, Datum. */
@Composable
private fun ClockWidget() {
    val now = rememberNow()
    val locale = LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            text = now.format(DateTimeFormatter.ofPattern("EEEE", locale)).uppercase(locale),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 1f).let { accent ->
                // Akzentfarbe, aber immer gut lesbar auf Glas
                lerp(accent, Color.White, 0.25f)
            },
        )
        Text(
            text = now.format(DateTimeFormatter.ofPattern("HH:mm")),
            style = MaterialTheme.typography.displayLarge.merge(TextStyle(shadow = wallpaperTextShadow)),
            color = Color.White,
        )
        Text(
            text = now.format(DateTimeFormatter.ofPattern(stringResource(R.string.clock_date_pattern), locale)),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}

/** Such-Leiste über dem Dock (öffnet die App-Liste). */
@Composable
private fun SearchPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .glass(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.search), style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

/** Deine Apps und Ordner auf dem Startbildschirm, 4 pro Reihe. */
@Composable
private fun HomeGrid(
    entries: List<HomeEntry>,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
    onDrop: (DropResult) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        entries.chunked(HOME_COLUMNS).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { entry ->
                    when (entry) {
                        is HomeEntry.App -> HomeAppTile(entry.app, iconShape, actions, drag, onDrop, Modifier.weight(1f))
                        is HomeEntry.Folder -> HomeFolderTile(entry, iconShape, actions, drag, Modifier.weight(1f))
                    }
                }
                // Leere Plätze auffüllen, damit die letzte Reihe links bündig bleibt.
                repeat(HOME_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun HomeAppTile(
    app: LauncherApp,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
    onDrop: (DropResult) -> Unit,
    modifier: Modifier,
) {
    val targetId = DropTargets.app(DragSource.HOME, app.key)
    val scale = hoverScale(drag, targetId)
    val isBeingDragged = drag.app?.key == app.key
    val longPressGuard = rememberLongPressGuard()
    val bounds = rememberBounds()

    AppWithMenu(
        actions = listOf(
            AppMenuAction(stringResource(R.string.menu_remove_home)) { actions.removeFromHome(app) },
            AppMenuAction(stringResource(R.string.menu_move_to_folder)) { actions.chooseFolder(app, FolderScope.HOME) },
            AppMenuAction(stringResource(R.string.menu_add_dock)) { actions.addToDock(app) },
        ) + commonAppMenu(app, actions),
        modifier = modifier,
    ) { menu ->
        GridTile(
            label = app.label,
            onWallpaper = true,
            // Nach langem Drücken öffnet Loslassen die App nicht – nur ein kurzer Tipp.
            onClick = { if (!longPressGuard.consume()) actions.launch(app, bounds.bounds) },
            bounds = bounds,
            onLongClick = null, // übernimmt draggableApp: gedrückt halten = Menü, ziehen = verschieben
            modifier = Modifier
                .dropTarget(targetId, drag)
                .draggableApp(
                    app = app,
                    source = DragSource.HOME,
                    drag = drag,
                    guard = longPressGuard,
                    onLongPress = menu.open,
                    onDragStarted = menu.close,
                    onDrop = onDrop,
                )
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (isBeingDragged) 0.3f else 1f
                },
        ) {
            AppIcon(app = app, size = LocalIconSize.current, shape = iconShape)
        }
    }
}

@Composable
private fun HomeFolderTile(
    folder: HomeEntry.Folder,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
    modifier: Modifier,
) {
    val targetId = DropTargets.folder(DragSource.HOME, folder.id)
    val scale = hoverScale(drag, targetId)

    AppWithMenu(
        actions = listOf(
            AppMenuAction(stringResource(R.string.menu_rename_folder)) { actions.renameFolder(folder) },
            AppMenuAction(stringResource(R.string.menu_dissolve_folder)) { actions.dissolveFolder(folder) },
        ),
        modifier = modifier,
    ) { menu ->
        GridTile(
            label = folder.name,
            onWallpaper = true,
            onClick = { actions.openFolder(folder) },
            onLongClick = menu.open,
            modifier = Modifier
                .dropTarget(targetId, drag)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            FolderIcon(
                apps = folder.apps,
                iconShape = iconShape,
                size = LocalIconSize.current,
                background = Color.White.copy(alpha = 0.3f),
            )
        }
    }
}

@Composable
private fun Dock(dock: List<LauncherApp>, iconShape: IconShape, actions: LauncherActions, drag: DragState, glass: Boolean) {
    val hovered = drag.hoverTarget == DropTargets.DOCK
    val shape = if (glass) RoundedCornerShape(32.dp) else MaterialTheme.shapes.extraLarge
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .dropTarget(DropTargets.DOCK, drag)
            .then(
                if (glass) {
                    Modifier.glass(shape)
                } else {
                    Modifier
                        .clip(shape)
                        .background(Color.White.copy(alpha = if (hovered) 0.32f else 0.16f))
                },
            )
            .then(if (glass && hovered) Modifier.background(Color.White.copy(alpha = 0.14f)) else Modifier)
            .padding(horizontal = 12.dp, vertical = if (glass) 14.dp else 12.dp)
            .height(LocalIconSize.current + 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dock.forEach { app ->
            val bounds = rememberBounds()
            AppWithMenu(
                actions = listOf(
                    AppMenuAction(stringResource(R.string.menu_remove_dock)) { actions.removeFromDock(app) },
                ) + commonAppMenu(app, actions),
            ) { menu ->
                AppIcon(
                    app = app,
                    size = LocalIconSize.current + 2.dp,
                    shape = iconShape,
                    modifier = Modifier
                        .trackBounds(bounds)
                        .clip(iconShape.toShape())
                        .combinedClickable(onClick = { actions.launch(app, bounds.bounds) }, onLongClick = menu.open),
                )
            }
        }
    }
}

/** Die aktuelle Uhrzeit – aktualisiert sich genau zum Minutenwechsel. */
@Composable
private fun rememberNow(): LocalDateTime {
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            val millisToNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
            delay(millisToNextMinute)
        }
    }
    return now
}

/** Große Uhr mit Datum (in der gewählten Sprache) – für den klassischen Stil. */
@Composable
private fun Clock(modifier: Modifier = Modifier) {
    val now = rememberNow()
    val locale = LocalConfiguration.current.locales[0]
    val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
    val dateFormat = DateTimeFormatter.ofPattern(stringResource(R.string.clock_date_pattern), locale)

    Column(modifier = modifier) {
        Text(
            text = now.format(timeFormat),
            style = MaterialTheme.typography.displayLarge.merge(TextStyle(shadow = wallpaperTextShadow)),
            color = Color.White,
        )
        Text(
            text = now.format(dateFormat),
            style = MaterialTheme.typography.titleMedium.merge(TextStyle(shadow = wallpaperTextShadow)),
            color = Color.White.copy(alpha = 0.9f),
        )
    }
}
