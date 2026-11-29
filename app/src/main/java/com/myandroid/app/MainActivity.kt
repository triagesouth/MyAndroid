package com.myandroid.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.settings.ThemeMode
import com.myandroid.app.data.themes.resolveTheme
import com.myandroid.app.ui.navigation.MyAndroidNavHost
import com.myandroid.app.ui.theme.MyAndroidTheme

/** Die MyAndroid-App (Einstellungen, Themes, …). Der Startbildschirm ist LauncherActivity. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as MyAndroidApplication

        setContent {
            // null = Einstellungen werden gerade noch geladen (dauert nur Millisekunden).
            val settings: AppSettings? by app.settingsRepository.settings.collectAsState(initial = null)
            val customThemes by app.themeRepository.customThemes.collectAsState(initial = emptyList())
            val current = settings ?: return@setContent

            val darkTheme = when (current.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Uhrzeit/Akku-Symbole oben passend hell oder dunkel machen.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                )
                onDispose {}
            }

            MyAndroidTheme(
                spec = resolveTheme(current.activeThemeId, customThemes),
                darkTheme = darkTheme,
                animationScale = current.animationScale,
            ) {
                MyAndroidNavHost(
                    settings = current,
                    customThemes = customThemes,
                    app = app,
                )
            }
        }
    }
}
