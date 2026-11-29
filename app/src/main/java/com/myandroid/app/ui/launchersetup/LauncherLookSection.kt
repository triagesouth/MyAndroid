package com.myandroid.app.ui.launchersetup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.settings.HomeStyle
import com.myandroid.app.data.settings.IconStyle
import com.myandroid.app.ui.animations.ChoiceRow
import com.myandroid.app.ui.components.SettingsCard

/** Einstellungen für das Aussehen des Launchers: Aufbau, Symbol-Stil, Größe, Namen. */
@Composable
fun LauncherLookSection(
    settings: AppSettings,
    onHomeStyle: (HomeStyle) -> Unit,
    onIconStyle: (IconStyle) -> Unit,
    onIconSize: (Int) -> Unit,
    onShowLabels: (Boolean) -> Unit,
) {
    SettingsCard {
        ChoiceRow(
            title = stringResource(R.string.look_home_style),
            description = stringResource(R.string.look_home_style_desc),
            options = listOf(
                HomeStyle.CLASSIC to stringResource(R.string.home_style_classic),
                HomeStyle.IOS to stringResource(R.string.home_style_ios),
            ),
            selected = settings.homeStyle,
            onSelect = onHomeStyle,
        )
        ChoiceRow(
            title = stringResource(R.string.look_icon_style),
            description = stringResource(R.string.look_icon_style_desc),
            options = listOf(
                IconStyle.ORIGINAL to stringResource(R.string.icon_style_original),
                IconStyle.TINTED to stringResource(R.string.icon_style_tinted),
                IconStyle.MONO to stringResource(R.string.icon_style_mono),
            ),
            selected = settings.iconStyle,
            onSelect = onIconStyle,
        )

        // Größe: Slider zeigt die Änderung sofort, gespeichert wird beim Loslassen.
        var size by remember(settings.iconSizeDp) { mutableFloatStateOf(settings.iconSizeDp.toFloat()) }
        Column(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${stringResource(R.string.look_icon_size)}: ${size.toInt()} dp", style = MaterialTheme.typography.titleMedium)
                // kleine Vorschau der Größe
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .size((size * 0.45f).dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(30)),
                )
            }
            Slider(
                value = size,
                onValueChange = { size = it },
                onValueChangeFinished = { onIconSize(size.toInt()) },
                valueRange = 44f..72f,
                steps = 13,
            )
        }

        ListItem(
            headlineContent = { Text(stringResource(R.string.look_show_labels)) },
            trailingContent = { Switch(checked = settings.showLabels, onCheckedChange = onShowLabels) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
