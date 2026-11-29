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
import androidx.compose.ui.unit.dp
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
fun LauncherSetupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isHome by remember { mutableStateOf(isDefaultHome(context)) }

    // Nach jedem System-Dialog prüfen wir neu, was jetzt eingestellt ist.
    val systemScreen = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { isHome = isDefaultHome(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Launcher") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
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
                        text = if (isHome) "MyAndroid ist dein Startbildschirm ✓" else "Samsung ist dein Startbildschirm",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = if (isHome) {
                            "Drück die Home-Taste, um ihn zu sehen."
                        } else {
                            "Probier MyAndroid zuerst aus – oder mach es direkt zum Startbildschirm."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            FilledTonalButton(
                onClick = { context.startActivity(Intent(context, LauncherActivity::class.java)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Ausprobieren (ändert nichts)") }

            if (!isHome) {
                Button(
                    onClick = {
                        val roleManager = context.getSystemService(RoleManager::class.java)
                        systemScreen.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Als Startbildschirm verwenden") }
            }

            OutlinedButton(
                onClick = { systemScreen.launch(Intent(Settings.ACTION_HOME_SETTINGS)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (isHome) "Zurück zu Samsung (One UI Home)" else "Startbildschirm in Einstellungen wählen") }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("So funktioniert's", style = MaterialTheme.typography.titleMedium)
                    Text("• Nach oben wischen: alle Apps mit Suche", style = MaterialTheme.typography.bodyMedium)
                    Text("• App lange drücken: App-Info (z. B. deinstallieren)", style = MaterialTheme.typography.bodyMedium)
                    Text("• Startbildschirm lange drücken: MyAndroid öffnen", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "• Samsungs Startbildschirm bleibt immer installiert. Zurück geht's jederzeit über den Knopf oben " +
                            "oder Einstellungen → Apps → Standard-Apps → Startbildschirm.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
