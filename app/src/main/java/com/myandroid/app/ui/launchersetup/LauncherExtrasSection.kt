package com.myandroid.app.ui.launchersetup

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.DoubleTapAction
import com.myandroid.app.data.settings.IconAnimation
import com.myandroid.app.data.settings.LauncherExtras
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.ShadeGuard
import com.myandroid.app.launcher.notifications.IslandOverlay
import com.myandroid.app.launcher.notifications.NotificationHub
import com.myandroid.app.ui.animations.ChoiceRow
import com.myandroid.app.ui.components.SettingsCard

/**
 * Feinschliff für den Launcher: Symbol-Form & -Animation, Spalten, Doppeltipp,
 * Hintergrund abdunkeln, kleine Schalter und ausgeblendete Apps.
 */
@Composable
fun LauncherExtrasSection(
    extras: LauncherExtras,
    hiddenApps: List<Pair<String, String>>,
    onChange: ((LauncherExtras) -> LauncherExtras) -> Unit,
) {
    SettingsCard {
        ChoiceRow(
            title = stringResource(R.string.extras_icon_shape),
            description = null,
            options = listOf(
                null to stringResource(R.string.extras_shape_theme),
                IconShape.CIRCLE to "○",
                IconShape.SQUIRCLE to "◍",
                IconShape.ROUNDED to "▢",
                IconShape.SQUARE to "□",
            ),
            selected = extras.iconShapeOverride,
            onSelect = { shape -> onChange { it.copy(iconShapeOverride = shape) } },
        )
        ChoiceRow(
            title = stringResource(R.string.extras_icon_anim),
            description = null,
            options = listOf(
                IconAnimation.NONE to stringResource(R.string.speed_off),
                IconAnimation.BOUNCE to stringResource(R.string.extras_anim_bounce),
                IconAnimation.SHINE to stringResource(R.string.extras_anim_shine),
            ),
            selected = extras.iconAnimation,
            onSelect = { anim -> onChange { it.copy(iconAnimation = anim) } },
        )
    }

    SettingsCard {
        ChoiceRow(
            title = stringResource(R.string.extras_home_columns),
            description = null,
            options = (3..6).map { it to it.toString() },
            selected = extras.homeColumns,
            onSelect = { n -> onChange { it.copy(homeColumns = n) } },
        )
        ChoiceRow(
            title = stringResource(R.string.extras_drawer_columns),
            description = null,
            options = (3..6).map { it to it.toString() },
            selected = extras.drawerColumns,
            onSelect = { n -> onChange { it.copy(drawerColumns = n) } },
        )
        ChoiceRow(
            title = stringResource(R.string.extras_double_tap),
            description = null,
            options = listOf(
                DoubleTapAction.NONE to stringResource(R.string.speed_off),
                DoubleTapAction.CONTROL_CENTER to stringResource(R.string.extras_dt_cc),
                DoubleTapAction.APP_LIST to stringResource(R.string.extras_dt_apps),
                DoubleTapAction.RECENTS to stringResource(R.string.extras_dt_recents),
                DoubleTapAction.MY_ANDROID to stringResource(R.string.app_name),
            ),
            selected = extras.doubleTap,
            onSelect = { action -> onChange { it.copy(doubleTap = action) } },
        )

        // Abdunkeln: Vorschau beim Schieben, speichern beim Loslassen
        var dim by remember(extras.wallpaperDim) { mutableFloatStateOf(extras.wallpaperDim) }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("${stringResource(R.string.extras_dim)}: ${(dim * 100).toInt()} %", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = dim,
                onValueChange = { dim = it },
                onValueChangeFinished = { onChange { it.copy(wallpaperDim = dim) } },
                valueRange = 0f..0.7f,
            )
        }
    }

    SettingsCard {
        SwitchRow(R.string.extras_replace_shade, extras.replaceShade) { v -> onChange { it.copy(replaceShade = v) } }
        if (extras.replaceShade) ShadeHelperButton()
        SwitchRow(R.string.extras_search_pill, extras.showSearchPill) { v -> onChange { it.copy(showSearchPill = v) } }
        SwitchRow(R.string.extras_page_dots, extras.showPageDots) { v -> onChange { it.copy(showPageDots = v) } }
        SwitchRow(R.string.extras_label_shadow, extras.labelShadow) { v -> onChange { it.copy(labelShadow = v) } }
        SwitchRow(R.string.extras_haptics, extras.haptics) { v -> onChange { it.copy(haptics = v) } }
    }

    // Eigener Sperrbildschirm
    SettingsCard {
        val lockContext = LocalContext.current
        SwitchRow(R.string.lock_custom, extras.customLockScreen) { v ->
            onChange { it.copy(customLockScreen = v) }
            // Ohne "Über anderen Apps anzeigen" kann Android ihn nicht zeigen → direkt hinführen
            if (v && !IslandOverlay.canShow(lockContext)) {
                lockContext.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${lockContext.packageName}")),
                )
            }
        }
        if (extras.customLockScreen) {
            FilledTonalButton(
                onClick = {
                    lockContext.startActivity(
                        Intent(lockContext, com.myandroid.app.lockscreen.LockScreenActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) { Text(stringResource(R.string.lock_preview)) }
            FilledTonalButton(
                onClick = { lockContext.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) { Text(stringResource(R.string.lock_samsung_settings)) }
        }
        if (extras.customLockScreen && !IslandOverlay.canShow(LocalContext.current)) {
            val context = LocalContext.current
            FilledTonalButton(
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) { Text(stringResource(R.string.notifications_allow_overlay)) }
        }
        Text(
            stringResource(R.string.lock_custom_info),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }

    // Mitteilungen
    NotificationSettings(extras, onChange)

    // Ausgeblendete Apps wieder einblenden
    if (hiddenApps.isNotEmpty()) {
        SettingsCard {
            Text(
                stringResource(R.string.extras_hidden_apps),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp),
            )
            hiddenApps.forEach { (key, label) ->
                ListItem(
                    headlineContent = { Text(label) },
                    trailingContent = {
                        TextButton(onClick = { onChange { it.copy(hiddenApps = it.hiddenApps - key) } }) {
                            Text(stringResource(R.string.extras_unhide))
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(title: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

/** Mitteilungen: Zugriff erlauben, rote Punkte, animierte Insel. */
@Composable
private fun NotificationSettings(extras: LauncherExtras, onChange: ((LauncherExtras) -> LauncherExtras) -> Unit) {
    val context = LocalContext.current
    val hasAccess = NotificationHub.hasAccess(context)
    val canOverlay = IslandOverlay.canShow(context)
    SettingsCard {
        Text(
            stringResource(R.string.notifications_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp),
        )
        if (!hasAccess) {
            FilledTonalButton(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) { Text(stringResource(R.string.notifications_allow)) }
        }
        SwitchRow(R.string.notifications_badges, extras.showBadges) { v -> onChange { it.copy(showBadges = v) } }
        SwitchRow(R.string.notifications_island, extras.notificationIsland) { v -> onChange { it.copy(notificationIsland = v) } }
        if (extras.notificationIsland && !canOverlay) {
            FilledTonalButton(
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) { Text(stringResource(R.string.notifications_allow_overlay)) }
        }
        Text(
            stringResource(R.string.notifications_tip),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

/** Knopf "Hilfsdienst einschalten" – nur sichtbar, solange er aus ist. */
@Composable
private fun ShadeHelperButton() {
    val context = LocalContext.current
    if (ShadeGuard.isServiceEnabled(context)) return
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text(
            stringResource(R.string.shade_helper_info),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilledTonalButton(
            onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) { Text(stringResource(R.string.shade_helper_enable)) }
    }
}
