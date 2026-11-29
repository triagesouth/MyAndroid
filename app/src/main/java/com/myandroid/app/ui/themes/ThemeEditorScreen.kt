package com.myandroid.app.ui.themes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.engine.theme.HeadingFont
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.engine.theme.ThemeFactory
import com.myandroid.app.engine.theme.ThemeSpec
import com.myandroid.app.launcher.ui.toShape
import com.myandroid.app.ui.animations.ChoiceRow
import com.myandroid.app.ui.components.SectionLabel
import com.myandroid.app.ui.components.SettingsCard
import com.myandroid.app.ui.components.SettingsScaffold
import com.myandroid.app.ui.theme.LocalAnimationScale
import com.myandroid.app.ui.theme.LocalDarkTheme
import com.myandroid.app.ui.theme.MyAndroidTheme
import com.myandroid.app.ui.theme.themedBackground

/**
 * Editor für ein eigenes Theme. Änderungen sieht man sofort in der Vorschau,
 * gespeichert wird aber erst mit "Speichern" – vorher wird nichts überschrieben.
 */
@Composable
fun ThemeEditorScreen(
    initial: ThemeSpec,
    onSave: (ThemeSpec) -> Unit,
    onBack: () -> Unit,
) {
    var draft by remember(initial.id) { mutableStateOf(initial) }

    SettingsScaffold(
        title = stringResource(R.string.editor_title),
        onBack = onBack,
        actions = {
            TextButton(onClick = { onSave(draft) }, enabled = draft.name.isNotBlank()) {
                Text(stringResource(R.string.editor_save))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel(stringResource(R.string.editor_preview))
            ThemePreview(draft)

            SettingsCard {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it.take(30)) },
                    label = { Text(stringResource(R.string.editor_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                )
            }

            SectionLabel(stringResource(R.string.editor_accent))
            SettingsCard {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val current = ThemeFactory.accentOf(draft)
                    ThemeFactory.accentChoices.forEach { color ->
                        val selected = color == current
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(color))
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape,
                                )
                                .clickable { draft = ThemeFactory.withAccent(draft, color) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                        }
                    }
                }
                ListItem(
                    headlineContent = { Text(stringResource(R.string.editor_gradient)) },
                    trailingContent = {
                        Switch(
                            checked = ThemeFactory.hasGradient(draft),
                            onCheckedChange = { draft = ThemeFactory.withGradient(draft, it) },
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }

            SectionLabel(stringResource(R.string.editor_shapes))
            SettingsCard {
                Column(Modifier.padding(16.dp)) {
                    Text("${stringResource(R.string.editor_corners)}: ${draft.cornerRadiusDp} dp", style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = draft.cornerRadiusDp.toFloat(),
                        onValueChange = { draft = draft.copy(cornerRadiusDp = it.toInt()) },
                        valueRange = 0f..32f,
                        steps = 15,
                    )
                }
                ChoiceRow(
                    title = stringResource(R.string.editor_icon_shape),
                    description = null,
                    options = listOf(
                        IconShape.CIRCLE to stringResource(R.string.shape_circle),
                        IconShape.SQUIRCLE to stringResource(R.string.shape_squircle),
                        IconShape.ROUNDED to stringResource(R.string.shape_rounded),
                        IconShape.SQUARE to stringResource(R.string.shape_square),
                    ),
                    selected = draft.iconShape,
                    onSelect = { draft = draft.copy(iconShape = it) },
                )
            }

            SectionLabel(stringResource(R.string.editor_font))
            SettingsCard {
                ChoiceRow(
                    title = stringResource(R.string.editor_font),
                    description = null,
                    options = listOf(
                        HeadingFont.SYSTEM to stringResource(R.string.font_system),
                        HeadingFont.SERIF to stringResource(R.string.font_serif),
                        HeadingFont.MONOSPACE to stringResource(R.string.font_mono),
                    ),
                    selected = draft.headingFont,
                    onSelect = { draft = draft.copy(headingFont = it) },
                )
                Column(Modifier.padding(16.dp)) {
                    Text("${stringResource(R.string.editor_weight)}: ${draft.headingWeight}", style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = draft.headingWeight.toFloat(),
                        onValueChange = { draft = draft.copy(headingWeight = (it / 100).toInt() * 100) },
                        valueRange = 300f..800f,
                        steps = 4,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Mini-Vorschau, gezeichnet mit dem Theme, das gerade bearbeitet wird. */
@Composable
private fun ThemePreview(spec: ThemeSpec) {
    MyAndroidTheme(spec = spec, darkTheme = LocalDarkTheme.current, animationScale = LocalAnimationScale.current) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .themedBackground()
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(spec.name.ifBlank { "Aa" }, style = MaterialTheme.typography.headlineMedium)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.dashboard_tagline), style = MaterialTheme.typography.titleMedium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(4) { i ->
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(spec.iconShape.toShape())
                                .background(if (i % 2 == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {}) { Text(stringResource(R.string.ok)) }
                }
            }
        }
    }
}
