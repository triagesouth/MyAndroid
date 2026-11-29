package com.myandroid.app.ui.widgets

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.launcher.controlcenter.ccTileCatalog
import com.myandroid.app.ui.components.SectionLabel
import com.myandroid.app.ui.components.SettingsCard
import com.myandroid.app.ui.components.SettingsScaffold

/**
 * Widgets für den MyAndroid-Startbildschirm. Beim Einschalten fragt Android
 * einmal nach der nötigen Erlaubnis (Kalender bzw. ungefährer Standort).
 */
@Composable
fun WidgetsScreen(
    settings: AppSettings,
    onCalendarChange: (Boolean) -> Unit,
    onWeatherChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onCalendarChange(granted)
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onWeatherChange(granted)
    }

    SettingsScaffold(title = stringResource(R.string.widgets_title), onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.widgets_desc),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SectionLabel(stringResource(R.string.widgets_section_home))
            SettingsCard {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.widget_calendar)) },
                    supportingContent = { Text(stringResource(R.string.widget_calendar_desc)) },
                    trailingContent = {
                        Switch(
                            checked = settings.calendarWidget,
                            onCheckedChange = { on ->
                                if (on) calendarPermission.launch(Manifest.permission.READ_CALENDAR) else onCalendarChange(false)
                            },
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.widget_weather)) },
                    supportingContent = { Text(stringResource(R.string.widget_weather_desc)) },
                    trailingContent = {
                        Switch(
                            checked = settings.weatherWidget,
                            onCheckedChange = { on ->
                                if (on) locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) else onWeatherChange(false)
                            },
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

/**
 * Infos zum Control Center und die einmalige Erlaubnis für Helligkeit/Drehen.
 */
@Composable
fun ControlCenterInfoScreen(
    hiddenTiles: Set<String>,
    onTileVisible: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    SettingsScaffold(title = stringResource(R.string.module_control_center), onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.cc_info_how), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.cc_info_limits),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            SettingsCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val allowed = Settings.System.canWrite(context)
                    Text(
                        stringResource(if (allowed) R.string.cc_info_allowed else R.string.cc_info_not_allowed),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (!allowed) {
                        FilledTonalButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.cc_allow_settings)) }
                    }
                }
            }

            // Welche Kacheln im Control Center erscheinen
            SectionLabel(stringResource(R.string.cc_tiles))
            SettingsCard {
                ccTileCatalog.forEach { tile ->
                    ListItem(
                        leadingContent = { Icon(tile.icon, contentDescription = null) },
                        headlineContent = { Text(stringResource(tile.label)) },
                        trailingContent = {
                            Switch(
                                checked = tile.id !in hiddenTiles,
                                onCheckedChange = { onTileVisible(tile.id, it) },
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
    }
}
