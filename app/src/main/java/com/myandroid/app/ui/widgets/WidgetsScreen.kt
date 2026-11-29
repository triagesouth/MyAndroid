package com.myandroid.app.ui.widgets

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.widgets.Place
import com.myandroid.app.data.widgets.WeatherSource
import com.myandroid.app.launcher.controlcenter.ccTileCatalog
import com.myandroid.app.ui.components.SectionLabel
import com.myandroid.app.ui.components.SettingsCard
import com.myandroid.app.ui.components.SettingsScaffold
import kotlinx.coroutines.launch

/**
 * Widgets für den MyAndroid-Startbildschirm. Beim Einschalten fragt Android
 * einmal nach der nötigen Erlaubnis (Kalender bzw. ungefährer Standort).
 */
@Composable
fun WidgetsScreen(
    settings: AppSettings,
    onWidgetChange: (id: String, enabled: Boolean) -> Unit,
    onWeatherPlace: (String?) -> Unit,
    onWorldZone: (String) -> Unit,
    onBack: () -> Unit,
) {
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onWidgetChange("calendar", granted)
    }
    // Wetter klappt auch ohne Standort-Erlaubnis, wenn ein fester Ort eingestellt ist.
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onWidgetChange("weather", granted || settings.weatherPlace != null)
    }

    @Composable
    fun WidgetSwitch(id: String, checked: Boolean, @StringRes title: Int, @StringRes desc: Int, onOn: (() -> Unit)? = null) {
        ListItem(
            headlineContent = { Text(stringResource(title)) },
            supportingContent = { Text(stringResource(desc)) },
            trailingContent = {
                Switch(
                    checked = checked,
                    onCheckedChange = { on -> if (on && onOn != null) onOn() else onWidgetChange(id, on) },
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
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
                WidgetSwitch("weather", settings.weatherWidget, R.string.widget_weather, R.string.widget_weather_desc) {
                    if (settings.weatherPlace != null) onWidgetChange("weather", true)
                    else locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
                WidgetSwitch("calendar", settings.calendarWidget, R.string.widget_calendar, R.string.widget_calendar_desc) {
                    calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                }
                WidgetSwitch("battery", settings.batteryWidget, R.string.widget_battery, R.string.widget_battery_desc)
                WidgetSwitch("alarm", settings.alarmWidget, R.string.widget_alarm, R.string.widget_alarm_desc)
                WidgetSwitch("music", settings.musicWidget, R.string.widget_music, R.string.widget_music_desc)
                WidgetSwitch("storage", settings.storageWidget, R.string.widget_storage, R.string.widget_storage_desc)
                WidgetSwitch("world_clock", settings.worldClockWidget, R.string.widget_world_clock, R.string.widget_world_clock_desc)
            }

            SectionLabel(stringResource(R.string.weather_place_title))
            SettingsCard { WeatherPlaceSection(settings.weatherPlace, onWeatherPlace) }

            SectionLabel(stringResource(R.string.widget_world_clock))
            SettingsCard {
                Column(Modifier.padding(8.dp)) {
                    worldZones.forEach { zone ->
                        ListItem(
                            headlineContent = { Text(zone.substringAfterLast('/').replace('_', ' ')) },
                            trailingContent = {
                                RadioButton(selected = settings.worldClockZone == zone, onClick = { onWorldZone(zone) })
                            },
                            modifier = Modifier.clickable { onWorldZone(zone) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

/** Zeitzonen zur Auswahl für die Weltuhr. */
private val worldZones = listOf(
    "America/New_York", "America/Los_Angeles", "America/Sao_Paulo", "Europe/London", "Europe/Istanbul",
    "Asia/Dubai", "Asia/Kolkata", "Asia/Tokyo", "Asia/Shanghai", "Australia/Sydney",
)

/** Fester Ort fürs Wetter: Stadt suchen und auswählen – oder Handy-Standort verwenden. */
@Composable
private fun WeatherPlaceSection(current: String?, onWeatherPlace: (String?) -> Unit) {
    val scope = rememberCoroutineScope()
    val language = LocalConfiguration.current.locales[0].language
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            Place.decode(current)?.name ?: stringResource(R.string.weather_place_device),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.weather_place_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.weather_place_search)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                TextButton(
                    enabled = query.isNotBlank() && !searching,
                    onClick = {
                        searching = true
                        scope.launch {
                            results = WeatherSource.searchPlaces(query, language)
                            searching = false
                        }
                    },
                ) { Text(stringResource(R.string.search)) }
            },
        )
        results.forEach { place ->
            Text(
                place.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onWeatherPlace(place.encode())
                        WeatherSource.invalidate()
                        results = emptyList()
                        query = ""
                    }
                    .padding(vertical = 8.dp),
            )
        }
        if (current != null) {
            OutlinedButton(
                onClick = {
                    onWeatherPlace(null)
                    WeatherSource.invalidate()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.weather_place_use_device)) }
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
