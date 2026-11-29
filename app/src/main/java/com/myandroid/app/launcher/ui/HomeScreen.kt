package com.myandroid.app.launcher.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

private const val HOME_COLUMNS = 4

/**
 * Der Startbildschirm: Uhr oben, deine Apps und Ordner in der Mitte, Dock unten.
 * Nach oben wischen = alle Apps. Nach unten wischen = Control Center. Freie Fläche lange drücken = MyAndroid.
 * App gedrückt halten und ziehen: auf eine andere App = neuer Ordner, auf einen Ordner = hinein.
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
    widgets: @Composable () -> Unit,
) {
    val swipeThresholdPx = with(LocalDensity.current) { 60.dp.toPx() }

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
            Clock(modifier = Modifier.padding(start = 12.dp, top = 36.dp))

            Spacer(Modifier.height(16.dp))
            widgets()

            Spacer(Modifier.weight(1f))

            HomeGrid(entries, iconShape, actions, drag, onDrop)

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

            Dock(dock, iconShape, actions, drag)
        }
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
            AppIcon(app = app, size = 54.dp, shape = iconShape)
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
                size = 54.dp,
                background = Color.White.copy(alpha = 0.3f),
            )
        }
    }
}

@Composable
private fun Dock(dock: List<LauncherApp>, iconShape: IconShape, actions: LauncherActions, drag: DragState) {
    val hovered = drag.hoverTarget == DropTargets.DOCK
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .dropTarget(DropTargets.DOCK, drag)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Color.White.copy(alpha = if (hovered) 0.32f else 0.16f))
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .height(56.dp),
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
                    size = 56.dp,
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

/** Große Uhr mit Datum (in der gewählten Sprache). Aktualisiert sich genau zum Minutenwechsel. */
@Composable
private fun Clock(modifier: Modifier = Modifier) {
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            val millisToNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
            delay(millisToNextMinute)
        }
    }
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
