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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.ClockConfig
import com.myandroid.app.data.settings.DockStyle
import com.myandroid.app.data.settings.HomeStyle
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp
import com.myandroid.app.ui.theme.LocalAnimationScale
import com.myandroid.app.ui.theme.opaqueSurfaceColor
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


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
    /** Finger zieht die App-Liste hoch (Pixel, negativ = nach oben). */
    onDrawerDrag: (Float) -> Unit,
    /** Finger losgelassen (mit Tempo in Pixel/Sekunde): App-Liste öffnen oder zurückfallen lassen. */
    onDrawerRelease: (velocity: Float) -> Unit,
    homeStyle: HomeStyle,
    dockStyle: DockStyle,
    clock: ClockConfig,
    entranceKey: Int,
    widgets: @Composable () -> Unit,
    /** Doppeltipp auf eine freie Stelle */
    onDoubleTap: () -> Unit = {},
) {
    val swipeThresholdPx = with(LocalDensity.current) { 40.dp.toPx() }
    val entrance = rememberEntranceAnimation(entranceKey)

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Senkrechtes Wischen überall auf dem Startbildschirm (auch über den Apps):
            // nach oben = App-Liste folgt dem Finger, nach unten = Control Center.
            // Ein kurzer Wisch reicht: Entscheidend sind Strecke ODER Schwung (Tempo).
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var total = 0f
                    var mode = 0 // 0 = noch offen, 1 = App-Liste, 2 = Control Center
                    var released = false
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            // Ein App-Symbol (Ziehen) oder das seitliche Blättern hat übernommen.
                            if (change.isConsumed && mode == 0) return@awaitEachGesture
                            tracker.addPosition(change.uptimeMillis, change.position)
                            val dy = change.position.y - change.previousPosition.y
                            total += dy
                            val sideways = abs(change.position.x - down.position.x)
                            if (mode == 0 && abs(total) > viewConfiguration.touchSlop && abs(total) > sideways) {
                                mode = if (total < 0) 1 else 2
                            }
                            if (mode == 1) onDrawerDrag(dy)
                            if (mode != 0) change.consume()
                        }
                        val velocity = tracker.calculateVelocity().y
                        released = true
                        when (mode) {
                            1 -> onDrawerRelease(velocity)
                            2 -> if (total > swipeThresholdPx || velocity > 900f) onOpenControlCenter()
                        }
                    } finally {
                        // Abgebrochen (z. B. vom System): Liste nicht halb offen stehen lassen
                        if (!released && mode == 1) onDrawerRelease(0f)
                    }
                }
            },
    ) {
        // Unterste Ebene: langes Drücken auf freie Flächen öffnet MyAndroid.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = { actions.openMyAndroid() },
                        onDoubleTap = { onDoubleTap() },
                    )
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
                    ConfigurableClock(
                        config = clock,
                        modifier = Modifier
                            .padding(start = 12.dp, end = 12.dp, top = 24.dp)
                            .entranceTop(entrance),
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.entranceTop(entrance)) { widgets() }
                    Spacer(Modifier.height(8.dp))
                    HomePages(
                        entries, iconShape, actions, drag, onDrop,
                        alignBottom = true,
                        modifier = Modifier
                            .weight(1f)
                            .entranceZoom(entrance),
                    )
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.all_apps),
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(onClick = actions.openDrawer)
                            .padding(6.dp),
                    )
                    Box(Modifier.entranceZoom(entrance)) { Dock(dock, iconShape, actions, drag, dockStyle) }
                }

                HomeStyle.IOS -> {
                    // Große Uhr wie auf dem iPhone-Sperrbildschirm (Aussehen einstellbar).
                    Spacer(Modifier.height(12.dp))
                    ConfigurableClock(config = clock, modifier = Modifier.entranceTop(entrance))
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.entranceTop(entrance)) { widgets() }
                    Spacer(Modifier.height(12.dp))
                    HomePages(
                        entries, iconShape, actions, drag, onDrop,
                        alignBottom = false,
                        modifier = Modifier
                            .weight(1f)
                            .entranceZoom(entrance),
                    )
                    if (LocalShowSearchPill.current) {
                        SearchPill(
                            onClick = actions.openDrawer,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .entranceZoom(entrance),
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Box(Modifier.entranceZoom(entrance)) { Dock(dock, iconShape, actions, drag, dockStyle) }
                }
            }
        }
    }
}

/**
 * Deine Apps auf mehreren Seiten – seitlich wischen wie beim iPhone.
 * Wie viele Reihen auf eine Seite passen, wird aus dem freien Platz berechnet.
 */
@Composable
private fun HomePages(
    entries: List<HomeEntry>,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
    onDrop: (DropResult) -> Unit,
    alignBottom: Boolean,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val rowHeight = LocalIconSize.current + (if (LocalShowLabels.current) 38.dp else 20.dp)
        val dotsHeight = 18.dp
        val rows = ((maxHeight - dotsHeight) / rowHeight).toInt().coerceIn(1, 7)
        val pageSize = rows * LocalHomeColumns.current
        val pages = remember(entries, pageSize) { entries.chunked(pageSize).ifEmpty { listOf(emptyList()) } }
        val pagerState = rememberPagerState { pages.size }

        Column(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = if (alignBottom) Alignment.Bottom else Alignment.Top,
            ) { page ->
                HomeGrid(pages.getOrElse(page) { emptyList() }, iconShape, actions, drag, onDrop)
            }
            if (pages.size > 1 && LocalShowPageDots.current) {
                PageDots(
                    count = pages.size,
                    current = pagerState.currentPage,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .height(dotsHeight),
                )
            }
        }
    }
}

/** Kleine Punkte unten: welche Seite gerade zu sehen ist. */
@Composable
private fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            Box(
                Modifier
                    .size(if (i == current) 7.dp else 6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (i == current) 0.95f else 0.4f)),
            )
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
        val columns = LocalHomeColumns.current
        entries.chunked(columns).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { entry ->
                    when (entry) {
                        is HomeEntry.App -> HomeAppTile(entry.app, iconShape, actions, drag, onDrop, Modifier.weight(1f))
                        is HomeEntry.Folder -> HomeFolderTile(entry, iconShape, actions, drag, Modifier.weight(1f))
                    }
                }
                // Leere Plätze auffüllen, damit die letzte Reihe links bündig bleibt.
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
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
private fun Dock(dock: List<LauncherApp>, iconShape: IconShape, actions: LauncherActions, drag: DragState, style: DockStyle) {
    val hovered = drag.hoverTarget == DropTargets.DOCK
    val glass = style == DockStyle.GLASS
    val shape = if (glass) RoundedCornerShape(32.dp) else MaterialTheme.shapes.extraLarge
    val solidColor = opaqueSurfaceColor().copy(alpha = 0.92f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .dropTarget(DropTargets.DOCK, drag)
            .then(
                when (style) {
                    DockStyle.GLASS -> Modifier.glass(shape)
                    DockStyle.SOLID -> Modifier
                        .clip(shape)
                        .background(solidColor)
                    DockStyle.TRANSPARENT -> Modifier
                        .clip(shape)
                        .background(Color.White.copy(alpha = if (hovered) 0.2f else 0f))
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
