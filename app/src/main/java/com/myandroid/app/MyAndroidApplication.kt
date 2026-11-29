package com.myandroid.app

import android.app.Application
import com.myandroid.app.data.settings.SettingsRepository

/**
 * Startet einmal, wenn die App startet – noch vor dem ersten Bildschirm.
 * Hier liegen die Dinge, die es in der ganzen App nur einmal geben soll.
 */
class MyAndroidApplication : Application() {
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
}
