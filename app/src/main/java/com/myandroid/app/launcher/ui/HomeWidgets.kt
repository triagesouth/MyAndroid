package com.myandroid.app.launcher.ui

import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.widgets.CalendarEvent
import com.myandroid.app.data.widgets.CalendarSource
import com.myandroid.app.data.widgets.DeviceInfoSource
import com.myandroid.app.data.widgets.Place
import com.myandroid.app.data.widgets.WeatherResult
import com.myandroid.app.data.widgets.WeatherSource
import com.myandroid.app.launcher.controlcenter.SystemControls
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Kleine Widgets unter der Uhr – je zwei nebeneinander:
 * Wetter, Termin, Akku, Wecker, Musik, Speicher, Weltuhr.
 */
@Composable
fun HomeWidgets(settings: AppSettings, modifier: Modifier = Modifier) {
    val widgets = buildList<@Composable (Modifier) -> Unit> {
        if (settings.weatherWidget) add { WeatherWidget(Place.decode(settings.weatherPlace), it) }
        if (settings.calendarWidget) add { CalendarWidget(it) }
        if (settings.batteryWidget) add { BatteryWidget(it) }
        if (settings.alarmWidget) add { AlarmWidget(it) }
        if (settings.musicWidget) add { MusicWidget(it) }
        if (settings.storageWidget) add { StorageWidget(it) }
        if (settings.worldClockWidget) add { WorldClockWidget(settings.worldClockZone, it) }
    }
    if (widgets.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        widgets.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { widget -> widget(Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ---------- Die einzelnen Widgets ----------

@Composable
private fun WeatherWidget(fixedPlace: Place?, modifier: Modifier) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val result by produceState<WeatherResult?>(null, fixedPlace, refresh) {
        while (true) {
            val r = WeatherSource.current(context, fixedPlace)
            value = r
            // Geklappt: in 30 Min. wieder. Fehlgeschlagen: schon nach 1 Min. neu versuchen.
            delay(if (r is WeatherResult.Ok) 30 * 60 * 1000L else 60 * 1000L)
        }
    }
    val (icon, title, subtitle) = when (val r = result) {
        null -> Triple(Icons.Rounded.Cloud, "–", stringResource(R.string.widget_loading))
        is WeatherResult.Ok -> Triple(
            weatherIcon(r.weather.code),
            "${r.weather.temperatureC.roundToInt()}°",
            listOfNotNull(stringResource(weatherText(r.weather.code)), r.weather.place?.substringBefore(',')).joinToString(" · "),
        )
        WeatherResult.NoPermission -> Triple(Icons.Rounded.LocationOff, "–", stringResource(R.string.weather_no_permission))
        WeatherResult.NoLocation -> Triple(Icons.Rounded.LocationOff, "–", stringResource(R.string.weather_no_location))
        WeatherResult.NetworkError -> Triple(Icons.Rounded.CloudOff, "–", stringResource(R.string.weather_offline))
    }
    WidgetCard(icon, title, subtitle, modifier) {
        // Antippen = sofort neu laden
        WeatherSource.invalidate()
        refresh++
    }
}

@Composable
private fun CalendarWidget(modifier: Modifier) {
    val context = LocalContext.current
    val event by produceState<CalendarEvent?>(null) {
        while (true) {
            value = CalendarSource.nextEvent(context)
            delay(5 * 60 * 1000L)
        }
    }
    WidgetCard(
        icon = Icons.Rounded.Event,
        title = event?.title?.ifBlank { null }
            ?: stringResource(if (CalendarSource.hasPermission(context)) R.string.widget_no_events else R.string.widget_calendar_no_permission),
        subtitle = event?.let { eventTime(it) } ?: stringResource(R.string.widget_next_days),
        modifier = modifier,
    ) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

@Composable
private fun BatteryWidget(modifier: Modifier) {
    val context = LocalContext.current
    val state by produceState(DeviceInfoSource.batteryPercent(context) to DeviceInfoSource.isCharging(context)) {
        while (true) {
            value = DeviceInfoSource.batteryPercent(context) to DeviceInfoSource.isCharging(context)
            delay(60 * 1000L)
        }
    }
    WidgetCard(
        icon = if (state.second) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
        title = "${state.first} %",
        subtitle = stringResource(if (state.second) R.string.widget_charging else R.string.widget_battery),
        modifier = modifier,
        onClick = null,
    )
}

@Composable
private fun AlarmWidget(modifier: Modifier) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val next by produceState(DeviceInfoSource.nextAlarmMillis(context)) {
        while (true) {
            value = DeviceInfoSource.nextAlarmMillis(context)
            delay(60 * 1000L)
        }
    }
    val time = next?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) }
    WidgetCard(
        icon = Icons.Rounded.Alarm,
        title = time?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: stringResource(R.string.widget_no_alarm),
        subtitle = time?.format(DateTimeFormatter.ofPattern("EEE d. MMM", locale)) ?: stringResource(R.string.widget_alarm),
        modifier = modifier,
    ) {
        runCatching { context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

@Composable
private fun MusicWidget(modifier: Modifier) {
    val context = LocalContext.current
    val controls = remember { SystemControls(context) }
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Color.Black.copy(alpha = 0.22f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White)
        Spacer(Modifier.weight(1f))
        Icon(
            Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.cc_play_pause),
            tint = Color.White,
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable { controls.playPause() }
                .padding(8.dp)
                .size(26.dp),
        )
        Icon(
            Icons.Rounded.SkipNext,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable { controls.next() }
                .padding(8.dp)
                .size(26.dp),
        )
    }
}

@Composable
private fun StorageWidget(modifier: Modifier) {
    val (free, total) = remember { DeviceInfoSource.storageGb() }
    WidgetCard(
        icon = Icons.Rounded.SdStorage,
        title = String.format(Locale.getDefault(), "%.0f GB", free),
        subtitle = stringResource(R.string.widget_storage_free, String.format(Locale.getDefault(), "%.0f", total)),
        modifier = modifier,
        onClick = null,
    )
}

@Composable
private fun WorldClockWidget(zone: String, modifier: Modifier) {
    val now = rememberClockNow() // aktualisiert sich jede Minute
    val zoneId = runCatching { ZoneId.of(zone) }.getOrDefault(ZoneId.of("UTC"))
    val there = LocalDateTime.now(zoneId)
    WidgetCard(
        icon = Icons.Rounded.Public,
        title = there.format(DateTimeFormatter.ofPattern("HH:mm")),
        subtitle = zone.substringAfterLast('/').replace('_', ' ') + if (now.dayOfYear != there.dayOfYear) " ±1" else "",
        modifier = modifier,
        onClick = null,
    )
}

// ---------- Bausteine ----------

@Composable
private fun eventTime(event: CalendarEvent): String {
    val locale = LocalConfiguration.current.locales[0]
    val time = Instant.ofEpochMilli(event.beginMillis).atZone(ZoneId.systemDefault())
    val day = when (time.toLocalDate()) {
        LocalDate.now() -> stringResource(R.string.widget_today)
        LocalDate.now().plusDays(1) -> stringResource(R.string.widget_tomorrow)
        else -> time.format(DateTimeFormatter.ofPattern("EEE d.", locale))
    }
    return if (event.allDay) day else "$day, ${time.format(DateTimeFormatter.ofPattern("HH:mm"))}"
}

/** Glas-artige Karte, lesbar auf jedem Hintergrundbild. */
@Composable
private fun WidgetCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Color.Black.copy(alpha = 0.22f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.merge(TextStyle(shadow = wallpaperTextShadow)),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Wettercodes von Open-Meteo → Symbol. */
private fun weatherIcon(code: Int): ImageVector = when (code) {
    0 -> Icons.Rounded.WbSunny
    1, 2, 3 -> Icons.Rounded.Cloud
    45, 48 -> Icons.Rounded.Dehaze
    in 51..67, in 80..82 -> Icons.Rounded.Umbrella
    in 71..77, 85, 86 -> Icons.Rounded.AcUnit
    in 95..99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.Cloud
}

/** Wettercodes von Open-Meteo → Text. */
@StringRes
private fun weatherText(code: Int): Int = when (code) {
    0 -> R.string.weather_clear
    1, 2 -> R.string.weather_partly_cloudy
    3 -> R.string.weather_cloudy
    45, 48 -> R.string.weather_fog
    in 51..57 -> R.string.weather_drizzle
    in 61..67, in 80..82 -> R.string.weather_rain
    in 71..77, 85, 86 -> R.string.weather_snow
    in 95..99 -> R.string.weather_thunder
    else -> R.string.weather_cloudy
}
