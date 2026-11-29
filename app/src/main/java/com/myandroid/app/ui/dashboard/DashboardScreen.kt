package com.myandroid.app.ui.dashboard

import androidx.annotation.StringRes
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.ui.theme.themedBackground

/** Ein Baustein (Modul) von MyAndroid, wie er auf der Startseite erscheint. */
private data class ModuleEntry(
    val title: String,
    val description: String,
    val icon: ImageVector,
    /** null = schon benutzbar, sonst die Phase, in der es kommt. */
    val comingInPhase: Int?,
)

/** Bausteine, die noch kommen (Name, Beschreibung, Symbol, Phase). */
private data class ComingModule(@param:StringRes val title: Int, @param:StringRes val description: Int, val icon: ImageVector, val phase: Int)

private val comingModules = listOf(
    ComingModule(R.string.module_animations, R.string.module_animations_desc, Icons.Rounded.PlayArrow, 5),
    ComingModule(R.string.module_widgets, R.string.module_widgets_desc, Icons.Rounded.DateRange, 6),
    ComingModule(R.string.module_control_center, R.string.module_control_center_desc, Icons.AutoMirrored.Rounded.List, 6),
)

/** Die Startseite von MyAndroid. */
@Composable
fun DashboardScreen(
    activeThemeName: String,
    onOpenThemes: () -> Unit,
    onOpenLauncher: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .themedBackground()
            // Platz für Uhrzeit/Akku oben und die Navigationsleiste unten lassen.
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(start = 4.dp, bottom = 20.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.dashboard_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            ModuleCard(
                entry = ModuleEntry(
                    stringResource(R.string.module_themes),
                    stringResource(R.string.module_themes_active, activeThemeName),
                    Icons.Rounded.Star,
                    null,
                ),
                onClick = onOpenThemes,
                highlighted = true,
            )
        }

        item {
            ModuleCard(
                entry = ModuleEntry(
                    stringResource(R.string.module_launcher),
                    stringResource(R.string.module_launcher_desc),
                    Icons.Rounded.Home,
                    null,
                ),
                onClick = onOpenLauncher,
            )
        }

        item {
            ModuleCard(
                entry = ModuleEntry(
                    stringResource(R.string.module_settings),
                    stringResource(R.string.module_settings_desc),
                    Icons.Rounded.Settings,
                    null,
                ),
                onClick = onOpenSettings,
            )
        }

        item { SectionLabel(stringResource(R.string.section_coming_soon)) }

        items(comingModules) { module ->
            ModuleCard(
                entry = ModuleEntry(
                    stringResource(module.title),
                    stringResource(module.description),
                    module.icon,
                    module.phase,
                ),
                onClick = null,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun ModuleCard(
    entry: ModuleEntry,
    onClick: (() -> Unit)?,
    highlighted: Boolean = false,
) {
    val colors = if (highlighted) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    }
    val content: @Composable () -> Unit = {
        ModuleCardContent(entry = entry, highlighted = highlighted, clickable = onClick != null)
    }
    val modifier = Modifier
        .fillMaxWidth()
        .alpha(if (entry.comingInPhase == null) 1f else 0.6f)
    val shape = MaterialTheme.shapes.large

    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = shape, colors = colors) { content() }
    } else {
        Card(modifier = modifier, shape = shape, colors = colors) { content() }
    }
}

@Composable
private fun ModuleCardContent(entry: ModuleEntry, highlighted: Boolean, clickable: Boolean) {
    val accent = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    val onAccent = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary

    Row(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(entry.icon, contentDescription = null, tint = onAccent)
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = entry.description,
                style = MaterialTheme.typography.bodyMedium,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Spacer(Modifier.width(12.dp))
        if (clickable) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        } else if (entry.comingInPhase != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = stringResource(R.string.phase_badge, entry.comingInPhase),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}
