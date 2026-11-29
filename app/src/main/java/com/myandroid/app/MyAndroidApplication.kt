package com.myandroid.app

import android.app.Application
import com.myandroid.app.data.settings.SettingsRepository
import com.myandroid.app.launcher.AppRepository
import com.myandroid.app.launcher.LauncherLayoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Startet einmal, wenn die App startet – noch vor dem ersten Bildschirm.
 * Hier liegen die Dinge, die es in der ganzen App nur einmal geben soll.
 */
class MyAndroidApplication : Application() {

    /** Für Hintergrundarbeit, die so lange läuft wie die App. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }

    val appRepository: AppRepository by lazy { AppRepository(this, applicationScope) }

    val launcherLayoutRepository: LauncherLayoutRepository by lazy { LauncherLayoutRepository(this) }
}
