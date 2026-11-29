package com.myandroid.app.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.myandroid.app.MainActivity
import com.myandroid.app.MyAndroidApplication
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.settings.ThemeMode
import com.myandroid.app.engine.theme.BuiltInThemes
import com.myandroid.app.launcher.ui.AppDrawer
import com.myandroid.app.launcher.ui.HomeScreen
import com.myandroid.app.ui.theme.MyAndroidTheme

/**
 * Unser Startbildschirm. Android zeigt ihn, wenn du die Home-Taste drückst –
 * aber nur, wenn du MyAndroid als Startbildschirm ausgewählt hast.
 */
class LauncherActivity : ComponentActivity() {

    /** Ist die App-Liste gerade offen? */
    private var drawerOpen by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as MyAndroidApplication

        setContent {
            val settings: AppSettings? by app.settingsRepository.settings.collectAsState(initial = null)
            val current = settings ?: return@setContent
            val data by app.appRepository.data.collectAsState()

            val darkTheme = when (current.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val spec = BuiltInThemes.byId(current.activeThemeId)

            // Auf dem Hintergrundbild: helle Symbole. In der hellen App-Liste: dunkle Symbole.
            val lightBars = drawerOpen && !darkTheme
            DisposableEffect(lightBars) {
                val style = if (lightBars) {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            MyAndroidTheme(spec = spec, darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize()) {
                    HomeScreen(
                        dock = data?.dock.orEmpty(),
                        iconShape = spec.iconShape,
                        onLaunch = { app.appRepository.launch(it) },
                        onOpenDrawer = { drawerOpen = true },
                        onOpenMyAndroid = { openMyAndroid() },
                    )
                    AnimatedVisibility(
                        visible = drawerOpen,
                        enter = slideInVertically { it / 8 } + fadeIn(),
                        exit = slideOutVertically { it / 8 } + fadeOut(),
                    ) {
                        AppDrawer(
                            apps = data?.apps,
                            iconShape = spec.iconShape,
                            onLaunch = {
                                app.appRepository.launch(it)
                                drawerOpen = false
                            },
                            onAppInfo = { app.appRepository.openAppInfo(it) },
                            onClose = { drawerOpen = false },
                        )
                    }
                }
            }
        }
    }

    /** Home-Taste gedrückt, während wir schon sichtbar sind: App-Liste schließen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        drawerOpen = false
    }

    private fun openMyAndroid() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
