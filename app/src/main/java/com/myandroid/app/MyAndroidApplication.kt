package com.myandroid.app

import android.app.Application
import com.myandroid.app.data.backup.BackupManager
import com.myandroid.app.data.settings.SettingsRepository
import com.myandroid.app.data.themes.ThemeRepository
import com.myandroid.app.launcher.AppCustomizationRepository
import com.myandroid.app.launcher.AppRepository
import com.myandroid.app.launcher.IconConfig
import com.myandroid.app.launcher.LauncherLayoutRepository
import com.myandroid.app.launcher.PinnedShortcutRepository
import com.myandroid.app.launcher.ShadeGuard
import com.myandroid.app.launcher.notifications.NotificationHub
import com.myandroid.app.lockscreen.LockScreenService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Startet einmal, wenn die App startet – noch vor dem ersten Bildschirm.
 * Hier liegen die Dinge, die es in der ganzen App nur einmal geben soll.
 * ("by lazy" = wird erst erstellt, wenn es zum ersten Mal gebraucht wird.)
 */
class MyAndroidApplication : Application() {

    /** Für Hintergrundarbeit, die so lange läuft wie die App. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }

    val themeRepository: ThemeRepository by lazy { ThemeRepository(this) }

    val appRepository: AppRepository by lazy { AppRepository(this, applicationScope) }

    val launcherLayoutRepository: LauncherLayoutRepository by lazy { LauncherLayoutRepository(this) }

    val customizationRepository: AppCustomizationRepository by lazy { AppCustomizationRepository(this) }

    val pinnedShortcutRepository: PinnedShortcutRepository by lazy { PinnedShortcutRepository(this) }

    val backupManager: BackupManager by lazy {
        BackupManager(settingsRepository, themeRepository, launcherLayoutRepository, customizationRepository)
    }

    override fun onCreate() {
        super.onCreate()
        // Symbolpaket und eigene Namen/Symbole an die App-Liste weitergeben – bei jeder Änderung.
        applicationScope.launch {
            combine(
                settingsRepository.settings.map { it.iconPack }.distinctUntilChanged(),
                customizationRepository.customizations,
            ) { pack, custom -> IconConfig(pack, custom) }
                .collect { appRepository.setIconConfig(it) }
        }
        applicationScope.launch {
            settingsRepository.settings.map { it.extras.notificationIsland }.distinctUntilChanged()
                .collect { NotificationHub.islandEnabled = it }
        }
        applicationScope.launch {
            settingsRepository.settings.map { it.extras.replaceShade }.distinctUntilChanged()
                .collect { ShadeGuard.enabled = it }
        }
        // Eigener Sperrbildschirm an/aus
        applicationScope.launch {
            settingsRepository.settings.map { it.extras.customLockScreen }.distinctUntilChanged()
                .collect { on -> if (on) LockScreenService.start(this@MyAndroidApplication) else LockScreenService.stop(this@MyAndroidApplication) }
        }
    }
}
