package com.myandroid.app.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.ui.theme.opaqueSurfaceColor

private const val FOLDER_COLUMNS = 4

/**
 * Ein geöffneter Ordner: Karte in der Mitte, Hintergrund abgedunkelt.
 * Tippen neben die Karte oder Zurück-Geste schließt ihn.
 */
@Composable
fun FolderOverlay(
    folder: HomeEntry.Folder,
    iconShape: IconShape,
    actions: LauncherActions,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(opaqueSurfaceColor())
                // Tippen auf die Karte selbst soll den Ordner NICHT schließen.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable { actions.renameFolder(folder) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.menu_rename_folder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            folder.apps.chunked(FOLDER_COLUMNS).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    row.forEach { app ->
                        val bounds = rememberBounds()
                        AppWithMenu(
                            actions = listOf(
                                AppMenuAction(stringResource(R.string.menu_remove_from_folder)) {
                                    actions.removeFromFolder(app, folder)
                                },
                            ) + (
                                // Ordner in der App-Liste: App kann auch auf den Startbildschirm.
                                if (folder.scope == FolderScope.DRAWER) {
                                    listOf(AppMenuAction(stringResource(R.string.menu_add_home)) { actions.addToHome(app) })
                                } else {
                                    emptyList()
                                }
                            ) + listOf(
                                AppMenuAction(stringResource(R.string.menu_add_dock)) { actions.addToDock(app) },
                            ) + commonAppMenu(app, actions),
                            modifier = Modifier.weight(1f),
                        ) { menu ->
                            GridTile(
                                label = app.label,
                                onWallpaper = false,
                                onClick = { actions.launch(app, bounds.bounds) },
                                bounds = bounds,
                                onLongClick = menu.open,
                            ) {
                                AppIcon(app = app, size = LocalIconSize.current, shape = iconShape)
                            }
                        }
                    }
                    repeat(FOLDER_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
