package com.myandroid.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.settings.SettingsRepository
import com.myandroid.app.ui.dashboard.DashboardScreen
import com.myandroid.app.ui.settings.SettingsScreen
import kotlinx.coroutines.launch

/** Die Namen aller Bildschirme der App. */
object Routes {
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
}

/**
 * Der "Wegweiser" der App: welcher Bildschirm gerade zu sehen ist
 * und wie man von einem zum anderen kommt.
 */
@Composable
fun MyAndroidNavHost(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    NavHost(navController = navController, startDestination = Routes.DASHBOARD) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                onThemeModeChange = { mode -> scope.launch { settingsRepository.setThemeMode(mode) } },
                onDynamicColorChange = { on -> scope.launch { settingsRepository.setDynamicColor(on) } },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
