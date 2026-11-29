package com.myandroid.app.ui.launchersetup

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.settings.ClockConfig
import com.myandroid.app.data.settings.DockStyle
import com.myandroid.app.data.settings.HomeStyle
import com.myandroid.app.data.settings.IconStyle
import com.myandroid.app.launcher.IconPackInfo
import com.myandroid.app.launcher.LauncherActivity
import com.myandroid.app.ui.theme.themedBackground

/** Ist MyAndroid gerade der Startbildschirm? */
private fun isDefaultHome(context: Context): Boolean {
    val roleManager = context.getSystemService(RoleManager::class.java)
    return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
}

/**
 * Hier schaltest du den MyAndroid-Startbildschirm ein – und jederzeit
 * zurück zu Samsungs Startbildschirm.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherSetupScreen(
    settings: AppSettings,
    onHomeStyle: (HomeStyle) -> Unit,
    onIconStyle: (IconStyle) -> Unit,
    onIconSize: (Int) -> Unit,
    onShowLabels: (Boolean) -> Unit,
    onClockChange: (ClockConfig) -> Unit,
    onAutoAddChange: (Boolean) -> Unit,
    onFillHome: () -> Unit,
    onDockStyle: (DockStyle) -> Unit,
    onDrawerAsList: (Boolean) -> Unit,
    iconPacks: List<IconPackInfo>,
    onIconPack: (String?) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var isHome by remember { mutableStateOf(isDefaultHome(context)) }

    // Nach jedem System-Dialog prüfen wir neu, was jetzt eingestellt ist.
    val systemScreen = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { isHome = isDefaultHome(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.launcher_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
        containerColor = Color.Transparent,
        modifier = Modifier.themedBackground(),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (isHome) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                ),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(if (isHome) R.string.launcher_status_active else R.string.launcher_status_inactive),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(
                            if (isHome) R.string.launcher_status_active_desc else R.string.launcher_status_inactive_desc,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            Text(
                stringResource(R.string.look_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp),
            )
            LauncherLookSection(
                settings, onHomeStyle, onIconStyle, onIconSize, onShowLabels,
                onDockStyle, onDrawerAsList, iconPacks, onIconPack,
            )

            // Apps automatisch auf den Startbildschirm (wie beim iPhone)
            Text(
                stringResource(R.string.apps_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp),
            )
            com.myandroid.app.ui.components.SettingsCard {
                androidx.compose.material3.ListItem(
                    headlineContent = { Text(stringResource(R.string.auto_add_apps)) },
                    supportingContent = { Text(stringResource(R.string.auto_add_apps_desc)) },
                    trailingContent = {
                        androidx.compose.material3.Switch(checked = settings.autoAddNewApps, onCheckedChange = onAutoAddChange)
                    },
                    colors = androidx.compose.material3.ListItemDefaults.colors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    ),
                )
                FilledTonalButton(
                    onClick = onFillHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) { Text(stringResource(R.string.fill_home)) }
            }

            Text(
                stringResource(R.string.clock_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp),
            )
            ClockSection(settings.clock, onClockChange)

            FilledTonalButton(
                onClick = { context.startActivity(Intent(context, LauncherActivity::class.java)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.launcher_try)) }

            if (!isHome) {
                Button(
                    onClick = {
                        val roleManager = context.getSystemService(RoleManager::class.java)
                        systemScreen.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.launcher_set_default)) }
            }

            OutlinedButton(
                onClick = { systemScreen.launch(Intent(Settings.ACTION_HOME_SETTINGS)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (isHome) R.string.launcher_back_to_samsung else R.string.launcher_choose_in_settings))
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.launcher_howto_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.launcher_howto_swipe), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.launcher_howto_swipe_down), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.launcher_howto_drag), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.launcher_howto_longpress_app), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.launcher_howto_longpress_home), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.launcher_howto_back),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
