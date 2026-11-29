package com.myandroid.app.launcher.ui

import android.app.SearchManager
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp
import com.myandroid.app.launcher.PrivateSpace

/** Die Tabs oben in der App-Liste. */
private enum class DrawerTab { ALL, WORK, PRIVATE }

/**
 * Die Liste aller Apps – mit Tabs (Alle / Arbeit / Privat), Suche, Vorschlägen,
 * eigenen Ordnern und wahlweise als Raster oder Liste A–Z.
 * App gedrückt halten = Menü. Gedrückt halten und ziehen = auf eine andere App → neuer Ordner.
 * Schließen: Zurück-Geste, Home-Taste oder oben am Griff nach unten ziehen.
 *
 * @param entries Apps und Ordner, alphabetisch sortiert (null = wird noch geladen)
 * @param allApps alle Apps einzeln (ohne Privat) – für die Suche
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
    onHandleRelease: (velocity: Float) -> Unit = {},
    workApps: List<LauncherApp> = emptyList(),
    privateApps: List<LauncherApp> = emptyList(),
    privateSpace: PrivateSpace? = null,
    /** Privaten Bereich sperren (true) oder entsperren (false). */
    onPrivateLocked: (Boolean) -> Unit = {},
    asList: Boolean = false,
    /** Der private Ordner – für das Suchwort "privat", auch wenn er versteckt ist. */
    privateFolder: HomeEntry.Folder? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(DrawerTab.ALL.ordinal) }
    val currentTab = DrawerTab.entries[tab]

    // Welche Apps im aktuellen Tab gezeigt werden
    val shown: List<HomeEntry> = remember(entries, allApps, workApps, privateApps, query, currentTab) {
        val source: List<LauncherApp>? = when (currentTab) {
            DrawerTab.ALL -> null
            DrawerTab.WORK -> workApps
            DrawerTab.PRIVATE -> privateApps
        }
        when {
            source != null -> source
                .filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
                .map { HomeEntry.App(it) }
            query.isBlank() -> entries.orEmpty()
            else -> allApps.filter { it.label.contains(query.trim(), ignoreCase = true) }.map { HomeEntry.App(it) }
        }
    }

    BackHandler(onBack = onClose)

    // Ist die Liste ganz oben und man zieht weiter nach unten, folgt die ganze App-Liste dem Finger.
    val currentDrag by rememberUpdatedState(onHandleDrag)
    val currentRelease by rememberUpdatedState(onHandleRelease)
    val pullToClose = remember {
        object : NestedScrollConnection {
            var pulling = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Schon am Ziehen und wieder nach oben: erst die Liste zurückholen
                if (pulling && available.y < 0f) {
                    currentDrag(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    pulling = true
                    currentDrag(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!pulling) return Velocity.Zero
                pulling = false
                currentRelease(available.y)
                return available
            }
        }
    }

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
                        onDragEnd = { onHandleRelease(0f) },
                        onDragCancel = { onHandleRelease(0f) },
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

        // Tabs – nur wenn es Arbeits- oder Privat-Apps gibt
        val tabs = buildList {
            add(DrawerTab.ALL to R.string.drawer_tab_all)
            if (workApps.isNotEmpty()) add(DrawerTab.WORK to R.string.drawer_tab_work)
            if (privateSpace != null) add(DrawerTab.PRIVATE to R.string.drawer_tab_private)
        }
        if (tabs.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tabs.forEach { (t, label) ->
                    val selected = t == currentTab
                    Text(
                        stringResource(label),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { tab = t.ordinal }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }

        when {
            entries == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            // Privater Bereich gesperrt: nur Schloss + Entsperren
            currentTab == DrawerTab.PRIVATE && privateSpace?.locked != false -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.private_locked),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                )
                Button(onClick = { onPrivateLocked(false) }) { Text(stringResource(R.string.private_unlock)) }
            }

            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(if (asList) 1 else LocalDrawerColumns.current),
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(pullToClose),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (asList) 2.dp else 8.dp),
            ) {
                if (currentTab == DrawerTab.PRIVATE) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        OutlinedButton(
                            onClick = { onPrivateLocked(true) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null)
                            Text(stringResource(R.string.private_lock), modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }

                // Vorschläge: die Apps, die du am häufigsten öffnest (nur ohne Suche, im Tab "Alle").
                if (currentTab == DrawerTab.ALL && query.isBlank() && suggestions.isNotEmpty() && !asList) {
                    suggestionItems(suggestions, iconShape, actions)
                }

                // Geheimes Suchwort: öffnet den (versteckten) privaten Ordner
                if (privateFolder != null && query.trim().lowercase() in setOf("privat", "private", "geheim", "secret")) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FilledTonalButton(
                            onClick = { actions.openFolder(privateFolder) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null)
                            Text(stringResource(R.string.private_folder_open), modifier = Modifier.padding(start = 8.dp))
                        }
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

                // Listen-Ansicht: Buchstaben-Überschriften (A, B, C …)
                var lastLetter: Char? = null
                shown.forEach { entry ->
                    if (asList && query.isBlank()) {
                        val letter = entry.sortName.firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() } ?: '#'
                        if (letter != lastLetter) {
                            lastLetter = letter
                            item(key = "letter_${currentTab}_$letter", span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    letter.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 2.dp),
                                )
                            }
                        }
                    }
                    val key = when (entry) {
                        is HomeEntry.App -> "${currentTab}_" + entry.app.key
                        is HomeEntry.Folder -> entry.id
                    }
                    item(key = key) {
                        when (entry) {
                            is HomeEntry.App -> DrawerAppTile(entry.app, iconShape, actions, drag, onDrop, asList)
                            is HomeEntry.Folder -> DrawerFolderTile(entry, iconShape, actions, drag, asList)
                        }
                    }
                }
            }
        }
    }
}

/** Die Reihe "Vorschläge" ganz oben. */
private fun LazyGridScope.suggestionItems(suggestions: List<LauncherApp>, iconShape: IconShape, actions: LauncherActions) {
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

@Composable
private fun DrawerAppTile(
    app: LauncherApp,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
    onDrop: (DropResult) -> Unit,
    asList: Boolean,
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
        val gestures = Modifier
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
            }
        // Nach langem Drücken öffnet Loslassen die App nicht – nur ein kurzer Tipp.
        val onClick = { if (!longPressGuard.consume()) actions.launch(app, bounds.bounds) }
        if (asList) {
            RowTile(app.label, onClick, onLongClick = null, modifier = gestures, bounds = bounds) {
                AppIcon(app = app, size = 44.dp, shape = iconShape)
            }
        } else {
            GridTile(app.label, onWallpaper = false, onClick = onClick, onLongClick = null, modifier = gestures, bounds = bounds) {
                AppIcon(app = app, size = LocalIconSize.current, shape = iconShape)
            }
        }
    }
}

@Composable
private fun DrawerFolderTile(
    folder: HomeEntry.Folder,
    iconShape: IconShape,
    actions: LauncherActions,
    drag: DragState,
    asList: Boolean,
) {
    val targetId = DropTargets.folder(DragSource.DRAWER, folder.id)
    val scale = hoverScale(drag, targetId, allowReorder = false)

    AppWithMenu(
        actions = listOf(
            AppMenuAction(stringResource(R.string.menu_rename_folder)) { actions.renameFolder(folder) },
            AppMenuAction(stringResource(R.string.menu_dissolve_folder)) { actions.dissolveFolder(folder) },
        ),
    ) { menu ->
        val mod = Modifier
            .dropTarget(targetId, drag)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        val background = MaterialTheme.colorScheme.surfaceContainerHighest
        // Privater Ordner: Schloss statt Vorschau – man soll nicht sehen, was drin ist.
        if (folder.id == PRIVATE_FOLDER_ID) {
            val lock: @Composable () -> Unit = {
                Box(
                    Modifier
                        .size(if (asList) 44.dp else LocalIconSize.current)
                        .clip(iconShape.toShape())
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary) }
            }
            if (asList) {
                RowTile(folder.name, onClick = { actions.openFolder(folder) }, onLongClick = null, modifier = mod) { lock() }
            } else {
                GridTile(folder.name, onWallpaper = false, onClick = { actions.openFolder(folder) }, onLongClick = null, modifier = mod) { lock() }
            }
            return@AppWithMenu
        }
        if (asList) {
            RowTile(folder.name, onClick = { actions.openFolder(folder) }, onLongClick = menu.open, modifier = mod) {
                FolderIcon(folder.apps, iconShape, 44.dp, background)
            }
        } else {
            GridTile(folder.name, onWallpaper = false, onClick = { actions.openFolder(folder) }, onLongClick = menu.open, modifier = mod) {
                FolderIcon(folder.apps, iconShape, LocalIconSize.current, background)
            }
        }
    }
}
