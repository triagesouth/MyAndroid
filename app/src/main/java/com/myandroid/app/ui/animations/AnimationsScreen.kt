package com.myandroid.app.ui.animations

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppOpenAnimation
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.ui.components.SectionLabel
import com.myandroid.app.ui.components.SettingsCard
import com.myandroid.app.ui.components.SettingsScaffold

/** Die Tempo-Stufen für MyAndroid-Animationen (0 = aus). */
private val speedOptions = listOf(
    0f to R.string.speed_off,
    0.6f to R.string.speed_fast,
    1f to R.string.speed_normal,
    1.5f to R.string.speed_slow,
)

private val openOptions = listOf(
    AppOpenAnimation.SCALE to R.string.open_scale,
    AppOpenAnimation.REVEAL to R.string.open_reveal,
    AppOpenAnimation.SYSTEM to R.string.open_system,
)

/** System-weite Animationsstufen (Android-Entwickleroption "Animationsmaßstab"). */
private val systemScales = listOf(0f, 0.5f, 1f, 1.5f)

/** Der adb-Befehl, der die Freigabe für System-Animationen erteilt. */
const val GRANT_SYSTEM_ANIMATIONS_COMMAND =
    "adb shell pm grant com.myandroid.app android.permission.WRITE_SECURE_SETTINGS"

private fun canWriteSystemAnimations(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

/** Liest den aktuellen System-Animationsmaßstab (Standard 1). */
private fun readSystemScale(context: Context): Float =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)

/** Setzt alle drei System-Animationsmaßstäbe (wie in den Entwickleroptionen). */
private fun writeSystemScale(context: Context, scale: Float) {
    val resolver = context.contentResolver
    Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
    Settings.Global.putFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, scale)
    Settings.Global.putFloat(resolver, Settings.Global.WINDOW_ANIMATION_SCALE, scale)
}

/** Einstellungen für Animationen: MyAndroid selbst, Apps öffnen und (mit Freigabe) das ganze Handy. */
@Composable
fun AnimationsScreen(
    settings: AppSettings,
    onScaleChange: (Float) -> Unit,
    onOpenAnimationChange: (AppOpenAnimation) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    SettingsScaffold(title = stringResource(R.string.anim_title), onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel(stringResource(R.string.anim_section_app))
            SettingsCard {
                ChoiceRow(
                    title = stringResource(R.string.anim_speed),
                    description = stringResource(R.string.anim_speed_desc),
                    options = speedOptions.map { (value, label) -> value to stringResource(label) },
                    selected = speedOptions.minBy { kotlin.math.abs(it.first - settings.animationScale) }.first,
                    onSelect = onScaleChange,
                )
                ChoiceRow(
                    title = stringResource(R.string.anim_open),
                    description = stringResource(R.string.anim_open_desc),
                    options = openOptions.map { (value, label) -> value to stringResource(label) },
                    selected = settings.appOpenAnimation,
                    onSelect = onOpenAnimationChange,
                )
            }

            SectionLabel(stringResource(R.string.anim_section_system))
            SettingsCard {
                if (canWriteSystemAnimations(context)) {
                    var systemScale by remember { mutableFloatStateOf(readSystemScale(context)) }
                    ChoiceRow(
                        title = stringResource(R.string.anim_speed),
                        description = stringResource(R.string.anim_system_desc),
                        options = systemScales.map { it to if (it == 0f) stringResource(R.string.speed_off) else "${it}×" },
                        selected = systemScales.minBy { kotlin.math.abs(it - systemScale) },
                        onSelect = { scale ->
                            writeSystemScale(context, scale)
                            systemScale = scale
                        },
                    )
                } else {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.anim_system_desc), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(R.string.anim_system_locked),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            GRANT_SYSTEM_ANIMATIONS_COMMAND,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }
}

/** Überschrift + Beschreibung + Auswahlknöpfe nebeneinander. */
@Composable
fun <T> ChoiceRow(
    title: String,
    description: String?,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (!description.isNullOrBlank()) {
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, (value, label) ->
                SegmentedButton(
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }
    }
}
