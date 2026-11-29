package com.myandroid.app.launcher.ui

import android.app.SearchManager
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp

/**
 * Die Liste aller Apps (mit eigenen Ordnern) und Suche.
 * App gedrückt halten = Menü. Gedrückt halten und ziehen = auf eine andere App → neuer Ordner,
 * auf einen Ordner → hinein. Die App-Liste bleibt dabei offen.
 * Schließen: Zurück-Geste, Home-Taste oder oben am Griff nach unten ziehen.
 *
 * @param entries Apps und Ordner, alphabetisch sortiert (null = wird noch geladen)
 * @param allApps alle Apps einzeln – für die Suche (findet auch Apps in Ordnern)
 */
@Composable
fun AppDrawer(
    entries: List<HomeEntry>?,
    allApps: List<LauncherApp>,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
    onDrop: (DropResult) -> Unit,
    onClose: () -> Unit,
    /** Oft benutzte Apps – erscheinen oben als "Vorschläge". */
    suggestions: List<LauncherApp> = emptyList(),
    /** Am Griff ziehen: die Liste folgt dem Finger nach unten. */
    onHandleDrag: (Float) -> Unit = {},
    onHandleRelease: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val shown: List<HomeEntry> = remember(entries, allApps, query) {
        if (query.isBlank()) {
            entries.orEmpty()
        } else {
            allApps.filter { it.label.contains(query.trim(), ignoreCase = true) }.map { HomeEntry.App(it) }
        }
    }
    BackHandler(onBack = onClose)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Griff zum Runterziehen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount -> onHandleDrag(dragAmount) },
                        onDragEnd = { onHandleRelease() },
                        onDragCancel = { onHandleRelease() },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(width = 40.dp, height = 4.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), CircleShape),
            )
        }

        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text(stringResource(R.string.search_apps)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = {
                (shown.firstOrNull() as? HomeEntry.App)?.let { actions.launch(it.app, null) }
            }),
        )

        if (entries == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Vorschläge: die Apps, die du am häufigsten öffnest (nur ohne Suche).
                if (query.isBlank() && suggestions.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(R.string.drawer_suggestions),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                        )
                    }
                    items(suggestions, key = { "suggestion_" + it.key }) { app ->
                        val bounds = rememberBounds()
                        GridTile(
                            label = app.label,
                            onWallpaper = false,
                            onClick = { actions.launch(app, bounds.bounds) },
                            onLongClick = null,
                            bounds = bounds,
                        ) {
                            AppIcon(app = app, size = LocalIconSize.current, shape = iconShape)
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                // Nichts gefunden? Dann im Web suchen.
                if (query.isNotBlank() && shown.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FilledTonalButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_WEB_SEARCH)
                                            .putExtra(SearchManager.QUERY, query.trim())
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                            Text(
                                stringResource(R.string.drawer_web_search, query.trim()),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }

                items(
                    shown,
                    key = { entry ->
                        when (entry) {
                            is HomeEntry.App -> entry.app.key
                            is HomeEntry.Folder -> entry.id
                        }
                    },
                ) { entry ->
                    when (entry) {
                        is HomeEntry.App -> DrawerAppTile(entry.app, iconShape, actions, drag, onDrop)
                        is HomeEntry.Folder -> DrawerFolderTile(entry, iconShape, actions, drag)
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerAppTile(
    app: LauncherApp,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
    onDrop: (DropResult) -> Unit,
) {
    val targetId = DropTargets.app(DragSource.DRAWER, app.key)
    val scale = hoverScale(drag, targetId, allowReorder = false)
    val isBeingDragged = drag.app?.key == app.key && drag.source == DragSource.DRAWER
    val longPressGuard = rememberLongPressGuard()
    val bounds = rememberBounds()

    AppWithMenu(
        actions = listOf(
            AppMenuAction(stringResource(R.string.menu_add_home)) { actions.addToHome(app) },
            AppMenuAction(stringResource(R.string.menu_move_to_folder)) { actions.chooseFolder(app, FolderScope.DRAWER) },
            AppMenuAction(stringResource(R.string.menu_add_dock)) { actions.addToDock(app) },
        ) + commonAppMenu(app, actions),
    ) { menu ->
        GridTile(
            label = app.label,
            onWallpaper = false,
            // Nach langem Drücken öffnet Loslassen die App nicht – nur ein kurzer Tipp.
            onClick = { if (!longPressGuard.consume()) actions.launch(app, bounds.bounds) },
            bounds = bounds,
            onLongClick = null, // übernimmt draggableApp: gedrückt halten = Menü, ziehen = Ordner
            modifier = Modifier
                .dropTarget(targetId, drag)
                .draggableApp(
                    app = app,
                    source = DragSource.DRAWER,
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
private fun DrawerFolderTile(
    folder: HomeEntry.Folder,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
) {
    val targetId = DropTargets.folder(DragSource.DRAWER, folder.id)
    val scale = hoverScale(drag, targetId, allowReorder = false)

    AppWithMenu(
        actions = listOf(
            AppMenuAction(stringResource(R.string.menu_rename_folder)) { actions.renameFolder(folder) },
            AppMenuAction(stringResource(R.string.menu_dissolve_folder)) { actions.dissolveFolder(folder) },
        ),
    ) { menu ->
        GridTile(
            label = folder.name,
            onWallpaper = false,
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
                background = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }
    }
}
