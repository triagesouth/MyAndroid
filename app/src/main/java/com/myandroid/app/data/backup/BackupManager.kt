package com.myandroid.app.data.backup

import com.myandroid.app.data.settings.SettingsRepository
import com.myandroid.app.data.themes.ThemeRepository
import com.myandroid.app.launcher.AppCustomizationRepository
import com.myandroid.app.launcher.LauncherLayoutRepository
import org.json.JSONObject

/**
 * Sicherung und Wiederherstellung von ALLEM in einer Datei:
 * Einstellungen, eigene Themes, Startbildschirm, Dock und Ordner.
 */
class BackupManager(
    private val settings: SettingsRepository,
    private val themes: ThemeRepository,
    private val layout: LauncherLayoutRepository,
    private val customizations: AppCustomizationRepository,
) {
    companion object {
        const val FORMAT = "myandroid-backup"
    }

    suspend fun createBackup(): String = JSONObject()
        .put("format", FORMAT)
        .put("version", 1)
        .put("createdAt", System.currentTimeMillis())
        .put("settings", settings.exportJson())
        .put("themes", themes.exportJson())
        .put("layout", layout.exportJson())
        .put("appCustomizations", customizations.exportJson())
        .toString(2)

    /**
     * Stellt eine Sicherung wieder her.
     * @return false, wenn der Text keine MyAndroid-Sicherung ist (dann wird nichts verändert).
     */
    suspend fun restoreBackup(text: String): Boolean {
        val json = runCatching { JSONObject(text) }.getOrNull() ?: return false
        if (json.optString("format") != FORMAT) return false
        json.optJSONArray("themes")?.let { themes.importJson(it) }
        json.optJSONObject("layout")?.let { layout.importJson(it) }
        json.optJSONObject("appCustomizations")?.let { customizations.importJson(it) }
        json.optJSONObject("settings")?.let { settings.importJson(it) }
        return true
    }
}
