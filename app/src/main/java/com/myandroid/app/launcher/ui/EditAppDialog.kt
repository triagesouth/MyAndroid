package com.myandroid.app.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.launcher.AppCustomization
import com.myandroid.app.launcher.AppRepository
import com.myandroid.app.launcher.LauncherApp
import com.myandroid.app.ui.theme.opaqueSurfaceColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * App bearbeiten: eigenen Namen und eigenes Symbol (aus einem Symbolpaket) wählen.
 * "Zurücksetzen" stellt Name und Symbol wieder auf das Original.
 */
@Composable
fun EditAppDialog(
    app: LauncherApp,
    current: AppCustomization?,
    repository: AppRepository,
    activeIconPack: String?,
    onSave: (AppCustomization) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(current?.label ?: app.label) }
    var icon by rememberSaveable { mutableStateOf(current?.icon) }
    var picking by remember { mutableStateOf(false) }
    val previewPx = with(LocalDensity.current) { 64.dp.roundToPx() }
    val preview by produceState<ImageBitmap?>(app.icon, icon) {
        value = icon?.let { ref ->
            withContext(Dispatchers.Default) {
                repository.renderPackIcon(ref.substringBefore('|'), ref.substringAfter('|'), previewPx)
            }
        } ?: app.icon
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = opaqueSurfaceColor(),
        title = { Text(stringResource(R.string.edit_app_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    preview?.let { Image(it, contentDescription = null, modifier = Modifier.size(56.dp)) }
                    FilledTonalButton(onClick = { picking = true }, modifier = Modifier.padding(start = 16.dp)) {
                        Text(stringResource(R.string.edit_app_icon))
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.edit_app_name)) },
                    singleLine = true,
                )
                TextButton(onClick = {
                    onSave(AppCustomization())
                }) { Text(stringResource(R.string.edit_app_reset)) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(AppCustomization(label = name.trim().ifEmpty { null }, icon = icon))
            }) { Text(stringResource(R.string.editor_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )

    if (picking) {
        IconPickerDialog(
            repository = repository,
            preferredPack = activeIconPack,
            onPick = { ref ->
                icon = ref
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

/** Alle Symbole aus einem installierten Symbolpaket zur Auswahl (mit Suche). */
@Composable
private fun IconPickerDialog(
    repository: AppRepository,
    preferredPack: String?,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val packs = remember { repository.iconPacks.installedPacks() }
    var pack by remember { mutableStateOf(packs.firstOrNull { it.packageName == preferredPack } ?: packs.firstOrNull()) }
    var query by remember { mutableStateOf("") }
    val names by produceState<List<String>?>(null, pack) {
        value = pack?.let { p -> withContext(Dispatchers.Default) { repository.iconPacks.load(p.packageName)?.drawableNames } }
    }
    val sizePx = with(LocalDensity.current) { 48.dp.roundToPx() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = opaqueSurfaceColor(),
        title = { Text(stringResource(R.string.edit_app_icon)) },
        text = {
            if (packs.isEmpty()) {
                Text(stringResource(R.string.icon_pack_none_installed))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Paket wählen
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        packs.forEach { p ->
                            val selected = p == pack
                            Text(
                                p.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .clickable { pack = p }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(R.string.search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val all = names
                    if (all == null) {
                        Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        val filtered = remember(all, query) {
                            if (query.isBlank()) all else all.filter { it.contains(query.trim().replace(' ', '_'), ignoreCase = true) }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(60.dp),
                            modifier = Modifier.height(360.dp),
                        ) {
                            items(filtered, key = { it }) { name ->
                                val bitmap by produceState<ImageBitmap?>(null, pack, name) {
                                    value = withContext(Dispatchers.Default) {
                                        pack?.let { repository.renderPackIcon(it.packageName, name, sizePx) }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(48.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { pack?.let { onPick("${it.packageName}|$name") } },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    bitmap?.let { Image(it, contentDescription = name, modifier = Modifier.size(48.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
