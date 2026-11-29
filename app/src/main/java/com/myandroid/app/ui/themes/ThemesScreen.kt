package com.myandroid.app.ui.themes

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.themes.ThemeRepository
import com.myandroid.app.engine.theme.BuiltInThemes
import com.myandroid.app.engine.theme.ThemeEngine
import com.myandroid.app.engine.theme.ThemeFactory
import com.myandroid.app.engine.theme.ThemeJson
import com.myandroid.app.engine.theme.ThemeSpec
import com.myandroid.app.launcher.ui.AppMenuAction
import com.myandroid.app.launcher.ui.AppWithMenu
import com.myandroid.app.ui.components.SettingsScaffold
import com.myandroid.app.ui.theme.LocalDarkTheme
import com.myandroid.app.ui.theme.opaqueSurfaceColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Auswahl der Designs. Tippen = sofort verwenden. Gedrückt halten = Menü
 * (kopieren & bearbeiten, exportieren, löschen). Oben rechts: Theme-Datei importieren.
 *
 * @param onEdit öffnet den Editor: (Theme-ID, true = als neue Kopie)
 */
@Composable
fun ThemesScreen(
    activeThemeId: String,
    customThemes: List<ThemeSpec>,
    themeRepository: ThemeRepository,
    onSelectTheme: (String) -> Unit,
    onEdit: (themeId: String, asCopy: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val dark = LocalDarkTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<ThemeSpec?>(null) }
    var toExport by remember { mutableStateOf<ThemeSpec?>(null) }

    fun toast(text: Int) = Toast.makeText(context, context.getString(text), Toast.LENGTH_SHORT).show()

    // Exportieren: Android fragt, wo die Datei gespeichert werden soll.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val spec = toExport ?: return@rememberLauncherForActivityResult
        toExport = null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(ThemeJson.toJson(spec).toString(2).toByteArray())
                    }
                }.isSuccess
            }
            toast(if (ok) R.string.theme_exported else R.string.backup_write_failed)
        }
    }

    // Importieren: Theme-Datei auswählen, prüfen, mit neuer ID speichern.
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val spec = withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                    val json = JSONObject(text ?: "")
                    require(json.optString("format") == ThemeJson.FORMAT)
                    ThemeFactory.withNewId(ThemeJson.fromJson(json))
                }.getOrNull()
            }
            if (spec != null) {
                themeRepository.save(spec)
                toast(R.string.theme_imported)
            } else {
                toast(R.string.theme_import_failed)
            }
        }
    }

    SettingsScaffold(
        title = stringResource(R.string.themes_title),
        onBack = onBack,
        actions = {
            TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                Text(stringResource(R.string.theme_import))
            }
        },
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.themes_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            if (customThemes.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { GridHeader(stringResource(R.string.themes_section_custom)) }
                items(customThemes, key = { it.id }) { spec ->
                    AppWithMenu(
                        actions = listOf(
                            AppMenuAction(stringResource(R.string.theme_edit)) { onEdit(spec.id, false) },
                            AppMenuAction(stringResource(R.string.theme_duplicate)) { onEdit(spec.id, true) },
                            AppMenuAction(stringResource(R.string.theme_export)) {
                                toExport = spec
                                exportLauncher.launch("${spec.name}.myandroid-theme.json")
                            },
                            AppMenuAction(stringResource(R.string.theme_delete)) { toDelete = spec },
                        ),
                    ) { menu ->
                        ThemeCard(
                            spec = spec,
                            selected = spec.id == activeThemeId,
                            dark = dark,
                            onClick = { onSelectTheme(spec.id) },
                            onLongClick = menu.open,
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) { GridHeader(stringResource(R.string.themes_section_builtin)) }
            items(BuiltInThemes.all, key = { it.id }) { spec ->
                AppWithMenu(
                    actions = listOf(
                        AppMenuAction(stringResource(R.string.theme_copy_edit)) { onEdit(spec.id, true) },
                        AppMenuAction(stringResource(R.string.theme_export)) {
                            toExport = spec
                            exportLauncher.launch("${spec.id}.myandroid-theme.json")
                        },
                    ),
                ) { menu ->
                    ThemeCard(
                        spec = spec,
                        selected = spec.id == activeThemeId,
                        dark = dark,
                        onClick = { onSelectTheme(spec.id) },
                        onLongClick = menu.open,
                    )
                }
            }
        }
    }

    // Löschen nur nach Bestätigung.
    toDelete?.let { spec ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = opaqueSurfaceColor(),
            title = { Text(stringResource(R.string.theme_delete_title)) },
            text = { Text(stringResource(R.string.theme_delete_msg, spec.name)) },
            confirmButton = {
                TextButton(onClick = {
                    toDelete = null
                    scope.launch {
                        if (spec.id == activeThemeId) onSelectTheme(BuiltInThemes.DEFAULT_ID)
                        themeRepository.delete(spec.id)
                    }
                }) { Text(stringResource(R.string.theme_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun GridHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}

@Composable
private fun ThemeCard(
    spec: ThemeSpec,
    selected: Boolean,
    dark: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    // Die Vorschau zeigt das Theme mit SEINEN Farben – nicht mit denen des aktiven Themes.
    val scheme = ThemeEngine.colorScheme(spec, dark, LocalContext.current)
    val palette = if (dark) spec.dark else spec.light
    val gradient = palette.backgroundGradient?.takeIf { !spec.useWallpaperColors && it.size >= 2 }
    val previewBackground = if (gradient != null) {
        Brush.linearGradient(gradient.map { Color(it) })
    } else {
        Brush.linearGradient(listOf(scheme.background, scheme.background))
    }
    val frameShape = RoundedCornerShape(20.dp)
    val miniRadius = (spec.cornerRadiusDp / 2).dp

    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.78f)
                .clip(frameShape)
                .background(previewBackground)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = frameShape,
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .padding(top = 6.dp, bottom = 4.dp)
                        .width(64.dp)
                        .height(9.dp)
                        .background(scheme.onBackground, RoundedCornerShape(4.dp)),
                )
                MiniCard(scheme, miniRadius)
                MiniCard(scheme, miniRadius)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .background(scheme.primary, RoundedCornerShape(miniRadius)),
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.active),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Text(
            text = themeName(spec),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 4.dp, top = 10.dp),
        )
        Text(
            text = themeDescription(spec),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/** Eine kleine Karte in der Vorschau: Punkt in Akzentfarbe + zwei "Textzeilen". */
@Composable
private fun MiniCard(scheme: ColorScheme, radius: Dp) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainer, RoundedCornerShape(radius))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .background(scheme.primary, CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Box(
                Modifier
                    .fillMaxWidth(0.75f)
                    .height(5.dp)
                    .background(scheme.onSurface.copy(alpha = 0.85f), RoundedCornerShape(3.dp)),
            )
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .fillMaxWidth(0.5f)
                    .height(4.dp)
                    .background(scheme.onSurfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
            )
        }
    }
}
