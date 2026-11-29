package com.myandroid.app.ui.launchersetup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.ClockAlign
import com.myandroid.app.data.settings.ClockColor
import com.myandroid.app.data.settings.ClockConfig
import com.myandroid.app.data.settings.ClockDate
import com.myandroid.app.data.settings.ClockFont
import com.myandroid.app.launcher.ui.ConfigurableClock
import com.myandroid.app.ui.animations.ChoiceRow
import com.myandroid.app.ui.components.SettingsCard

/**
 * Uhr bearbeiten – mit Live-Vorschau auf dunklem "Hintergrundbild".
 * Knöpfe speichern sofort, Schieberegler beim Loslassen.
 */
@Composable
fun ClockSection(clock: ClockConfig, onChange: (ClockConfig) -> Unit) {
    // Lokale Kopie, damit die Vorschau beim Schieben sofort mitläuft.
    var draft by remember(clock) { mutableStateOf(clock) }
    fun set(new: ClockConfig) {
        draft = new
        onChange(new)
    }

    SettingsCard {
        // Vorschau
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .clip(MaterialTheme.shapes.large)
                .background(Brush.linearGradient(listOf(Color(0xFF2B3A67), Color(0xFF0E1525), Color(0xFF5B3A6B))))
                .padding(vertical = 20.dp, horizontal = 12.dp),
        ) {
            ConfigurableClock(config = draft)
        }

        ChoiceRow(
            title = stringResource(R.string.clock_position),
            description = null,
            options = listOf(
                ClockAlign.LEFT to stringResource(R.string.clock_left),
                ClockAlign.CENTER to stringResource(R.string.clock_center),
            ),
            selected = draft.align,
            onSelect = { set(draft.copy(align = it)) },
        )
        ChoiceRow(
            title = stringResource(R.string.clock_font),
            description = null,
            options = listOf(
                ClockFont.SYSTEM to stringResource(R.string.font_system),
                ClockFont.CONDENSED to stringResource(R.string.clock_font_condensed),
                ClockFont.SERIF to stringResource(R.string.font_serif),
                ClockFont.MONO to stringResource(R.string.font_mono),
            ),
            selected = draft.font,
            onSelect = { set(draft.copy(font = it)) },
        )

        Column(Modifier.padding(16.dp)) {
            Text("${stringResource(R.string.clock_weight)}: ${draft.weight}", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = draft.weight.toFloat(),
                onValueChange = { draft = draft.copy(weight = (it / 100).toInt() * 100) },
                onValueChangeFinished = { onChange(draft) },
                valueRange = 100f..900f,
                steps = 7,
            )
            Text("${stringResource(R.string.clock_size)}: ${draft.sizeSp}", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = draft.sizeSp.toFloat(),
                onValueChange = { draft = draft.copy(sizeSp = it.toInt()) },
                onValueChangeFinished = { onChange(draft) },
                valueRange = 40f..140f,
            )
        }

        ChoiceRow(
            title = stringResource(R.string.clock_color),
            description = null,
            options = listOf(
                ClockColor.WHITE to stringResource(R.string.clock_white),
                ClockColor.ACCENT to stringResource(R.string.clock_accent),
            ),
            selected = draft.color,
            onSelect = { set(draft.copy(color = it)) },
        )
        ChoiceRow(
            title = stringResource(R.string.clock_date),
            description = null,
            options = listOf(
                ClockDate.ABOVE to stringResource(R.string.clock_date_above),
                ClockDate.BELOW to stringResource(R.string.clock_date_below),
                ClockDate.OFF to stringResource(R.string.speed_off),
            ),
            selected = draft.date,
            onSelect = { set(draft.copy(date = it)) },
        )

        FilledTonalButton(
            onClick = { set(ClockConfig.IPHONE) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) { Text(stringResource(R.string.clock_iphone_style)) }
    }
}
