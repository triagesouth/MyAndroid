package com.myandroid.app.launcher.ui

import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
import com.myandroid.app.data.widgets.CalendarEvent
import com.myandroid.app.data.widgets.CalendarSource
import com.myandroid.app.data.widgets.Weather
import com.myandroid.app.data.widgets.WeatherSource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Kleine Widgets unter der Uhr: nächster Termin und Wetter.
 * Sie aktualisieren sich selbst (Kalender alle 5 Min., Wetter alle 30 Min.).
 */
@Composable
fun HomeWidgets(showCalendar: Boolean, showWeather: Boolean, modifier: Modifier = Modifier) {
    if (!showCalendar && !showWeather) return
    val context = LocalContext.current

    val event by produceState<CalendarEvent?>(null, showCalendar) {
        while (showCalendar) {
            value = CalendarSource.nextEvent(context)
            delay(5 * 60 * 1000L)
        }
    }
    val weather by produceState<Weather?>(null, showWeather) {
        while (showWeather) {
            value = WeatherSource.current(context)
            delay(30 * 60 * 1000L)
        }
    }

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showWeather) {
            val w = weather
            WidgetCard(
                icon = w?.let { weatherIcon(it.code) } ?: Icons.Rounded.Cloud,
                title = w?.let { "${it.temperatureC.roundToInt()}°" } ?: "–",
                subtitle = w?.let { stringResource(weatherText(it.code)) } ?: stringResource(R.string.widget_loading),
                modifier = Modifier.weight(1f),
                onClick = null,
            )
        }
        if (showCalendar) {
            val e = event
            WidgetCard(
                icon = Icons.Rounded.Event,
                title = e?.title?.ifBlank { null } ?: stringResource(R.string.widget_no_events),
                subtitle = e?.let { eventTime(it) } ?: stringResource(R.string.widget_next_days),
                modifier = Modifier.weight(1f),
                onClick = {
                    // Kalender-App öffnen
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build())
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
            )
        }
    }
}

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
