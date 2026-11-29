package com.myandroid.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.myandroid.app.MyAndroidApplication
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.themes.resolveTheme
import com.myandroid.app.engine.theme.ThemeFactory
import com.myandroid.app.engine.theme.ThemeSpec
import com.myandroid.app.launcher.AppProfile
import com.myandroid.app.launcher.categorize
import com.myandroid.app.ui.animations.AnimationsScreen
import com.myandroid.app.ui.dashboard.DashboardScreen
import com.myandroid.app.ui.launchersetup.LauncherSetupScreen
import com.myandroid.app.ui.presets.OrganizeMode
import com.myandroid.app.ui.presets.PresetsScreen
import com.myandroid.app.ui.settings.SettingsScreen
import com.myandroid.app.ui.theme.themedTween
import com.myandroid.app.ui.themes.ThemeEditorScreen
import com.myandroid.app.ui.themes.ThemesScreen
import com.myandroid.app.ui.themes.themeName
import com.myandroid.app.ui.widgets.ControlCenterInfoScreen
import com.myandroid.app.ui.widgets.WidgetsScreen
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Die Namen aller Bildschirme der App. */
object Routes {
    const val DASHBOARD = "dashboard"
    const val THEMES = "themes"
    const val THEME_EDIT = "theme_edit/{id}?copy={copy}"
    const val LAUNCHER = "launcher"
    const val ANIMATIONS = "animations"
    const val WIDGETS = "widgets"
    const val CONTROL_CENTER = "control_center"
    const val SETTINGS = "settings"
    const val PRESETS = "presets"

    fun themeEdit(id: String, asCopy: Boolean) = "theme_edit/$id?copy=$asCopy"
}

/**
 * Der "Wegweiser" der App: welcher Bildschirm gerade zu sehen ist
 * und wie man von einem zum anderen kommt (mit sanftem Übergang).
 */
@Composable
fun MyAndroidNavHost(
    settings: AppSettings,
    customThemes: List<ThemeSpec>,
    app: MyAndroidApplication,
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val settingsRepo = app.settingsRepository
    val back: () -> Unit = { navController.popBackStack() }

    // Übergänge: neue Seite gleitet von rechts herein (Tempo aus den Animations-Einstellungen).
    val enterSpec = themedTween<IntOffset>(320)
    val exitSpec = themedTween<IntOffset>(260)
    val fadeSpec = themedTween<Float>(260)

    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
        enterTransition = { slideInHorizontally(enterSpec) { it / 4 } + fadeIn(fadeSpec) },
        exitTransition = { fadeOut(fadeSpec) },
        popEnterTransition = { fadeIn(fadeSpec) },
        popExitTransition = { slideOutHorizontally(exitSpec) { it / 4 } + fadeOut(fadeSpec) },
    ) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                activeThemeName = themeName(resolveTheme(settings.activeThemeId, customThemes)),
                onOpen = { route -> navController.navigate(route) },
            )
        }
        composable(Routes.THEMES) {
            ThemesScreen(
                activeThemeId = settings.activeThemeId,
                customThemes = customThemes,
                themeRepository = app.themeRepository,
                onSelectTheme = { id -> scope.launch { settingsRepo.setActiveTheme(id) } },
                onEdit = { id, asCopy -> navController.navigate(Routes.themeEdit(id, asCopy)) },
                onBack = back,
            )
        }
        composable(
            Routes.THEME_EDIT,
            arguments = listOf(
                navArgument("id") { type = NavType.StringType },
                navArgument("copy") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            val asCopy = entry.arguments?.getBoolean("copy") ?: false
            val base = resolveTheme(id, customThemes)
            val copyName = context.getString(R.string.theme_copy_suffix, themeName(base))
            // Eingebaute Themes werden NIE verändert: man bearbeitet immer eine Kopie mit neuer ID.
            val initial = remember(id, asCopy) {
                if (asCopy || customThemes.none { it.id == id }) ThemeFactory.copyOf(base, copyName, context) else base
            }
            ThemeEditorScreen(
                initial = initial,
                onSave = { spec ->
                    scope.launch {
                        app.themeRepository.save(spec)
                        settingsRepo.setActiveTheme(spec.id)
                    }
                    back()
                },
                onBack = back,
            )
        }
        composable(Routes.PRESETS) {
            PresetsScreen(
                settings = settings,
                onOrganize = { mode ->
                    scope.launch {
                        val data = app.appRepository.data.filterNotNull().first()
                        val layoutNow = app.launcherLayoutRepository.layout.first()
                        val dockKeys = (layoutNow.dock ?: data.dock.map { it.key }).toSet()
                        val apps = data.apps
                            .filter { it.profile != AppProfile.PRIVATE && it.key !in dockKeys }
                            .sortedBy { it.label.lowercase() }
                        when (mode) {
                            OrganizeMode.CATEGORIES -> app.launcherLayoutRepository.organizeByCategory(
                                apps.groupBy { categorize(it) }
                                    .toSortedMap(compareBy { it.ordinal })
                                    .map { (category, list) -> context.getString(category.label) to list.map { it.key } },
                            )
                            OrganizeMode.ALPHABETICAL -> app.launcherLayoutRepository.organizeAlphabetically(apps.map { it.key })
                        }
                        android.widget.Toast.makeText(context, context.getString(R.string.organize_done), android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                onApply = { preset ->
                    scope.launch {
                        settingsRepo.applyLook(
                            themeId = preset.themeId,
                            iconStyle = preset.iconStyle,
                            iconSizeDp = preset.iconSizeDp,
                            showLabels = preset.showLabels,
                            homeStyle = preset.homeStyle,
                            animationScale = preset.animationScale,
                            appOpenAnimation = preset.appOpenAnimation,
                            clock = preset.clock,
                        )
                    }
                },
                onBack = back,
            )
        }
        composable(Routes.LAUNCHER) {
            LauncherSetupScreen(
                settings = settings,
                onHomeStyle = { scope.launch { settingsRepo.setHomeStyle(it) } },
                onIconStyle = { scope.launch { settingsRepo.setIconStyle(it) } },
                onIconSize = { scope.launch { settingsRepo.setIconSize(it) } },
                onShowLabels = { scope.launch { settingsRepo.setShowLabels(it) } },
                onClockChange = { scope.launch { settingsRepo.setClock(it) } },
                onAutoAddChange = { scope.launch { settingsRepo.setAutoAddNewApps(it) } },
                onDockStyle = { scope.launch { settingsRepo.setDockStyle(it) } },
                onDrawerAsList = { scope.launch { settingsRepo.setDrawerAsList(it) } },
                iconPacks = remember { app.appRepository.iconPacks.installedPacks() },
                onIconPack = { scope.launch { settingsRepo.setIconPack(it) } },
                onExtras = { change -> scope.launch { settingsRepo.updateExtras(change) } },
                hiddenApps = run {
                    val data by app.appRepository.data.collectAsState()
                    data?.apps.orEmpty()
                        .filter { it.key in settings.extras.hiddenApps }
                        .map { it.key to it.label }
                },
                onFillHome = {
                    scope.launch {
                        // Alle installierten Apps (außer denen im Dock) auf den Startbildschirm legen.
                        val data = app.appRepository.data.filterNotNull().first()
                        val layout = app.launcherLayoutRepository.layout.first()
                        val dockKeys = layout.dock ?: data.dock.map { it.key }
                        app.launcherLayoutRepository.fillHomeWithAllApps(data.apps.map { it.key }, dockKeys.toSet())
                        android.widget.Toast.makeText(context, context.getString(R.string.fill_home_done), android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                onBack = back,
            )
        }
        composable(Routes.ANIMATIONS) {
            AnimationsScreen(
                settings = settings,
                onScaleChange = { scope.launch { settingsRepo.setAnimationScale(it) } },
                onOpenAnimationChange = { scope.launch { settingsRepo.setAppOpenAnimation(it) } },
                onBack = back,
            )
        }
        composable(Routes.WIDGETS) {
            WidgetsScreen(
                settings = settings,
                onWidgetChange = { id, on -> scope.launch { settingsRepo.setWidget(id, on) } },
                onWeatherPlace = { scope.launch { settingsRepo.setWeatherPlace(it) } },
                onWorldZone = { scope.launch { settingsRepo.setWorldClockZone(it) } },
                onBack = back,
            )
        }
        composable(Routes.CONTROL_CENTER) {
            ControlCenterInfoScreen(
                hiddenTiles = settings.ccHiddenTiles,
                onTileVisible = { id, visible -> scope.launch { settingsRepo.setCcTileVisible(id, visible) } },
                onBack = back,
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                onThemeModeChange = { mode -> scope.launch { settingsRepo.setThemeMode(mode) } },
                backupManager = app.backupManager,
                onBack = back,
            )
        }
    }
}
