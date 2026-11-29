package com.myandroid.app.launcher.ui

import android.graphics.Typeface
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.myandroid.app.R
import com.myandroid.app.data.settings.ClockAlign
import com.myandroid.app.data.settings.ClockColor
import com.myandroid.app.data.settings.ClockConfig
import com.myandroid.app.data.settings.ClockDate
import com.myandroid.app.data.settings.ClockFont
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/** Die aktuelle Uhrzeit – aktualisiert sich genau zum Minutenwechsel. */
@Composable
fun rememberClockNow(): LocalDateTime {
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            val millisToNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
            delay(millisToNextMinute)
        }
    }
    return now
}

/** Schriftart der Uhr → echte Schrift. "Condensed" ist eine schmale Systemschrift. */
fun ClockFont.toFontFamily(): FontFamily = when (this) {
    ClockFont.SYSTEM -> FontFamily.Default
    ClockFont.CONDENSED -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
    ClockFont.SERIF -> FontFamily.Serif
    ClockFont.MONO -> FontFamily.Monospace
}

/**
 * Die Uhr auf dem Startbildschirm – genau so, wie du sie eingestellt hast:
 * links oder mittig, Schrift, Dicke, Größe, Farbe und Datum (oben wie beim iPhone, unten oder aus).
 * Die Uhrzeit folgt der Handy-Einstellung 12/24 Stunden.
 */
@Composable
fun ConfigurableClock(config: ClockConfig, modifier: Modifier = Modifier) {
    val now = rememberClockNow()
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val is24h = DateFormat.is24HourFormat(context)

    val color = when (config.color) {
        ClockColor.WHITE -> Color.White
        // Akzentfarbe, etwas aufgehellt, damit sie auf jedem Hintergrund lesbar bleibt
        ClockColor.ACCENT -> lerp(MaterialTheme.colorScheme.primary, Color.White, 0.2f)
    }
    val centered = config.align == ClockAlign.CENTER
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    val timeStyle = TextStyle(
        fontFamily = config.font.toFontFamily(),
        fontWeight = FontWeight(config.weight),
        fontSize = config.sizeSp.sp,
        lineHeight = (config.sizeSp * 1.05f).sp,
        // Große Ziffern rücken enger zusammen – wirkt hochwertiger (wie beim iPhone).
        letterSpacing = (-config.sizeSp / 40f).sp,
        shadow = wallpaperTextShadow,
    )
    val dateStyle = MaterialTheme.typography.titleMedium.merge(
        TextStyle(fontWeight = FontWeight.SemiBold, shadow = wallpaperTextShadow),
    )
    val dateText = now.format(DateTimeFormatter.ofPattern(stringResource(R.string.clock_date_pattern), locale))
    val timeText = now.format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm"))

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        if (config.date == ClockDate.ABOVE) {
            Text(dateText, style = dateStyle, color = color.copy(alpha = 0.9f), textAlign = textAlign)
        }
        Text(timeText, style = timeStyle, color = color, textAlign = textAlign, maxLines = 1)
        if (config.date == ClockDate.BELOW) {
            Text(dateText, style = dateStyle, color = color.copy(alpha = 0.9f), textAlign = textAlign)
        }
    }
}
