package com.myandroid.app.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import com.myandroid.app.R
import com.myandroid.app.launcher.LauncherApp

/** Wo ein Ordner liegt: auf dem Startbildschirm oder in der App-Liste. */
enum class FolderScope { HOME, DRAWER }

/** Was angezeigt wird: eine App oder ein Ordner mit Apps. */
sealed interface HomeEntry {
    /** Name zum alphabetischen Sortieren (App-Liste). */
    val sortName: String

    data class App(val app: LauncherApp) : HomeEntry {
        override val sortName: String get() = app.label
    }

    data class Folder(
        val id: String,
        val name: String,
        val apps: List<LauncherApp>,
        val scope: FolderScope,
    ) : HomeEntry {
        override val sortName: String get() = name
    }
}

/**
 * Alles, was man im Launcher tun kann – an einem Ort gesammelt,
 * damit die Bildschirme nur EINEN Parameter dafür brauchen.
 */
class LauncherActions(
    /** Öffnet eine App. [bounds] = wo ihr Symbol ist (für die Öffnen-Animation), falls bekannt. */
    val launch: (LauncherApp, bounds: Rect?) -> Unit,
    val openDrawer: () -> Unit,
    val openMyAndroid: () -> Unit,
    val addToHome: (LauncherApp) -> Unit,
    val removeFromHome: (LauncherApp) -> Unit,
    val addToDock: (LauncherApp) -> Unit,
    val removeFromDock: (LauncherApp) -> Unit,
    /** Zeigt die Ordner-Auswahl (Startbildschirm- oder App-Listen-Ordner) für diese App. */
    val chooseFolder: (LauncherApp, FolderScope) -> Unit,
    val openFolder: (HomeEntry.Folder) -> Unit,
    val renameFolder: (HomeEntry.Folder) -> Unit,
    val dissolveFolder: (HomeEntry.Folder) -> Unit,
    val removeFromFolder: (LauncherApp, HomeEntry.Folder) -> Unit,
    val appSettings: (LauncherApp) -> Unit,
    val uninstall: (LauncherApp) -> Unit,
    /** Name und Symbol der App ändern. */
    val editApp: (LauncherApp) -> Unit,
    /** App ausblenden (wieder einblenden: MyAndroid → Launcher). */
    val hideApp: (LauncherApp) -> Unit = {},
    /** In den privaten Ordner verschieben. */
    val makePrivate: (LauncherApp) -> Unit = {},
)

/** Feste ID des privaten Ordners (nicht umbenennen). */
const val PRIVATE_FOLDER_ID = "__private__"

/** Die Menüpunkte, die es für jede App gibt: Einstellungen und (wenn möglich) Deinstallieren. */
@Composable
fun commonAppMenu(app: LauncherApp, actions: LauncherActions): List<AppMenuAction> = buildList {
    add(AppMenuAction(stringResource(R.string.menu_edit_app)) { actions.editApp(app) })
    add(AppMenuAction(stringResource(R.string.menu_hide_app)) { actions.hideApp(app) })
    add(AppMenuAction(stringResource(R.string.menu_make_private)) { actions.makePrivate(app) })
    add(AppMenuAction(stringResource(R.string.menu_app_settings)) { actions.appSettings(app) })
    if (!app.isSystemApp) {
        add(AppMenuAction(stringResource(R.string.menu_uninstall)) { actions.uninstall(app) })
    }
}
