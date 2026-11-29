package com.myandroid.app.launcher

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.layoutDataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_layout")

/** Ein Platz auf dem Startbildschirm: entweder eine App oder ein Ordner. */
sealed interface HomeItem {
    data class App(val key: String) : HomeItem
    data class Folder(val id: String, val name: String, val apps: List<String>) : HomeItem
}

/**
 * Was auf dem Startbildschirm und im Dock liegt (in dieser Reihenfolge).
 * dock = null heißt: noch nie geändert → automatisch die Standard-Apps.
 */
data class LauncherLayout(
    val home: List<HomeItem>,
    val dock: List<String>?,
    /** Ordner in der App-Liste (getrennt von den Ordnern auf dem Startbildschirm). */
    val drawerFolders: List<HomeItem.Folder> = emptyList(),
    /** Wie oft jede App über MyAndroid geöffnet wurde (für "Vorschläge"). */
    val launchCounts: Map<String, Int> = emptyMap(),
) {
    val folders: List<HomeItem.Folder> get() = home.filterIsInstance<HomeItem.Folder>()
}

/** Speichert die Anordnung des Startbildschirms dauerhaft. */
class LauncherLayoutRepository(context: Context) {

    companion object {
        /** Mehrere Seiten wie beim iPhone. Ein Ordner belegt einen Platz. */
        const val MAX_HOME = 240
        const val MAX_DOCK = 5
    }

    private val dataStore = context.applicationContext.layoutDataStore

    private object Keys {
        /** Alte Version (nur Apps, eine pro Zeile) – wird automatisch übernommen. */
        val HOME_V1 = stringPreferencesKey("home")
        /** Neue Version mit Ordnern, als JSON gespeichert. */
        val HOME = stringPreferencesKey("home_v2")
        val DOCK = stringPreferencesKey("dock")
        /** Ordner in der App-Liste, als JSON gespeichert. */
        val DRAWER_FOLDERS = stringPreferencesKey("drawer_folders")
        /** Alle Apps, die der Launcher schon kennt – so erkennt er neu installierte. */
        val KNOWN_APPS = stringPreferencesKey("known_apps")
        val LAUNCH_COUNTS = stringPreferencesKey("launch_counts")
    }

    private fun String.toKeyList(): List<String> = split('\n').filter { it.isNotBlank() }
    private fun List<String>.toStored(): String = joinToString("\n")

    // ---------- Lesen & Schreiben ----------

    private fun readHome(prefs: Preferences): List<HomeItem> {
        val json = prefs[Keys.HOME]
        if (json == null) {
            // Noch nichts im neuen Format: alte Liste übernehmen.
            return prefs[Keys.HOME_V1]?.toKeyList().orEmpty().map { HomeItem.App(it) }
        }
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { i ->
                val obj = array.getJSONObject(i)
                when (obj.optString("type")) {
                    "app" -> HomeItem.App(obj.getString("key"))
                    "folder" -> {
                        val apps = obj.getJSONArray("apps")
                        HomeItem.Folder(
                            id = obj.getString("id"),
                            name = obj.optString("name"),
                            apps = (0 until apps.length()).map { apps.getString(it) },
                        )
                    }
                    else -> null
                }
            }
        } catch (e: Exception) {
            emptyList() // kaputte Daten: lieber leer starten als abstürzen
        }
    }

    private fun writeHome(prefs: MutablePreferences, home: List<HomeItem>) {
        // Leere Ordner verschwinden automatisch.
        val cleaned = home.filterNot { it is HomeItem.Folder && it.apps.isEmpty() }
        val array = JSONArray()
        cleaned.forEach { item ->
            val obj = when (item) {
                is HomeItem.App -> JSONObject().put("type", "app").put("key", item.key)
                is HomeItem.Folder -> JSONObject()
                    .put("type", "folder")
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("apps", JSONArray(item.apps))
            }
            array.put(obj)
        }
        prefs[Keys.HOME] = array.toString()
    }

    /** Liest den Startbildschirm, lässt [change] ihn ändern und speichert das Ergebnis. */
    private suspend fun updateHome(change: (List<HomeItem>) -> List<HomeItem>) {
        dataStore.edit { prefs -> writeHome(prefs, change(readHome(prefs))) }
    }

    /** Entfernt eine App von überall auf dem Startbildschirm (auch aus Ordnern). */
    private fun List<HomeItem>.withoutApp(key: String): List<HomeItem> = mapNotNull { item ->
        when (item) {
            is HomeItem.App -> item.takeIf { it.key != key }
            is HomeItem.Folder -> item.copy(apps = item.apps - key)
        }
    }

    private fun List<HomeItem>.containsApp(key: String): Boolean = any { item ->
        when (item) {
            is HomeItem.App -> item.key == key
            is HomeItem.Folder -> key in item.apps
        }
    }

    val layout: Flow<LauncherLayout> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            LauncherLayout(
                home = readHome(prefs),
                dock = prefs[Keys.DOCK]?.toKeyList(),
                drawerFolders = readDrawerFolders(prefs),
                launchCounts = readLaunchCounts(prefs),
            )
        }

    // ---------- Startbildschirm ----------

    /** @return false, wenn der Startbildschirm schon voll ist. */
    suspend fun addToHome(key: String): Boolean {
        var added = true
        updateHome { home ->
            when {
                home.containsApp(key) -> home
                home.size >= MAX_HOME -> { added = false; home }
                else -> home + HomeItem.App(key)
            }
        }
        return added
    }

    /**
     * Sortiert eine App auf dem Startbildschirm um: vor oder hinter ein anderes Element.
     * @param targetRef Schlüssel der Ziel-App oder ID des Ziel-Ordners
     */
    suspend fun moveHomeApp(key: String, targetRef: String, after: Boolean) {
        updateHome { home ->
            val moving = home.firstOrNull { it is HomeItem.App && it.key == key } ?: return@updateHome home
            val rest = home - moving
            val targetIndex = rest.indexOfFirst {
                (it is HomeItem.App && it.key == targetRef) || (it is HomeItem.Folder && it.id == targetRef)
            }
            if (targetIndex < 0) return@updateHome home
            rest.toMutableList().apply { add(if (after) targetIndex + 1 else targetIndex, moving) }
        }
    }

    suspend fun removeFromHome(key: String) {
        updateHome { home -> home.filterNot { it is HomeItem.App && it.key == key } }
    }

    // ---------- Ordner ----------

    /**
     * Legt einen neuen Ordner mit dieser App an. Lag die App schon auf dem
     * Startbildschirm, nimmt der Ordner genau ihren Platz ein.
     * @return false, wenn kein Platz mehr ist.
     */
    suspend fun createFolder(key: String, name: String): Boolean {
        var created = true
        updateHome { home ->
            val folder = HomeItem.Folder(id = UUID.randomUUID().toString(), name = name, apps = listOf(key))
            val index = home.indexOfFirst { it is HomeItem.App && it.key == key }
            when {
                index >= 0 -> home.toMutableList().apply { this[index] = folder }.withoutAppExcept(folder.id, key)
                home.size >= MAX_HOME -> { created = false; home }
                else -> home.withoutApp(key) + folder
            }
        }
        return created
    }

    /**
     * Macht aus zwei Apps einen Ordner: [draggedKey] wurde auf [targetKey] gezogen.
     * Der Ordner nimmt den Platz der Ziel-App ein.
     * @return die ID des neuen Ordners, oder null wenn die Ziel-App nicht (mehr) da ist.
     */
    suspend fun createFolderFromApps(targetKey: String, draggedKey: String, name: String): String? {
        val id = UUID.randomUUID().toString()
        var created = false
        updateHome { home ->
            val index = home.indexOfFirst { it is HomeItem.App && it.key == targetKey }
            if (index < 0 || targetKey == draggedKey) return@updateHome home
            created = true
            val result = home.toMutableList()
            result[index] = HomeItem.Folder(id = id, name = name, apps = listOf(targetKey, draggedKey))
            // Die gezogene App von ihrem alten Platz (oder aus einem anderen Ordner) entfernen.
            result.withoutAppExcept(id, draggedKey).filterNot { it is HomeItem.App && it.key == draggedKey }
        }
        return if (created) id else null
    }

    /** Wie withoutApp, aber lässt die App im angegebenen Ordner. */
    private fun List<HomeItem>.withoutAppExcept(folderId: String, key: String): List<HomeItem> = map { item ->
        if (item is HomeItem.Folder && item.id != folderId) item.copy(apps = item.apps - key) else item
    }

    /** Verschiebt eine App in einen bestehenden Ordner (von überall her). */
    suspend fun moveToFolder(key: String, folderId: String) {
        updateHome { home ->
            home.withoutApp(key).map { item ->
                if (item is HomeItem.Folder && item.id == folderId) item.copy(apps = item.apps + key) else item
            }
        }
    }

    /**
     * Holt eine App aus einem Ordner zurück auf den Startbildschirm (direkt hinter den Ordner).
     * @return false, wenn dafür kein Platz ist.
     */
    suspend fun removeFromFolder(key: String, folderId: String): Boolean {
        var moved = true
        updateHome { home ->
            val index = home.indexOfFirst { it is HomeItem.Folder && it.id == folderId }
            if (index < 0) return@updateHome home
            val folder = home[index] as HomeItem.Folder
            val remaining = folder.apps - key
            val result = home.toMutableList()
            when {
                // Letzte App im Ordner: Ordner wird durch die App ersetzt.
                remaining.isEmpty() -> result[index] = HomeItem.App(key)
                home.size >= MAX_HOME -> moved = false
                else -> {
                    result[index] = folder.copy(apps = remaining)
                    result.add(index + 1, HomeItem.App(key))
                }
            }
            if (moved) result else home
        }
        return moved
    }

    suspend fun renameFolder(folderId: String, name: String) {
        updateHome { home ->
            home.map { if (it is HomeItem.Folder && it.id == folderId) it.copy(name = name) else it }
        }
    }

    /** Löst den Ordner auf: Seine Apps liegen danach einzeln an seiner Stelle. */
    suspend fun dissolveFolder(folderId: String) {
        updateHome { home ->
            home.flatMap { item ->
                if (item is HomeItem.Folder && item.id == folderId) item.apps.map { HomeItem.App(it) } else listOf(item)
            }
        }
    }

    // ---------- Alle Apps automatisch auf den Startbildschirm (wie beim iPhone) ----------

    private fun List<HomeItem>.allKeys(): Set<String> = flatMap { item ->
        when (item) {
            is HomeItem.App -> listOf(item.key)
            is HomeItem.Folder -> item.apps
        }
    }.toSet()

    /**
     * Gleicht den Startbildschirm mit den installierten Apps ab:
     * - beim allerersten Mal: ALLE Apps kommen auf den Startbildschirm (auf mehrere Seiten)
     * - danach: neu installierte Apps werden hinten angehängt (wenn [autoAdd] an ist)
     * Apps im Dock ([exclude]) kommen nicht doppelt dazu.
     */
    suspend fun syncApps(allKeys: List<String>, exclude: Set<String>, autoAdd: Boolean) {
        if (allKeys.isEmpty()) return
        dataStore.edit { prefs ->
            val known = prefs[Keys.KNOWN_APPS]?.toKeyList()?.toSet()
            val home = readHome(prefs)
            val onHome = home.allKeys()
            val toAdd = when {
                known == null -> allKeys.filter { it !in onHome && it !in exclude }
                autoAdd -> allKeys.filter { it !in known && it !in onHome && it !in exclude }
                else -> emptyList()
            }
            if (toAdd.isNotEmpty()) {
                val room = (MAX_HOME - home.size).coerceAtLeast(0)
                writeHome(prefs, home + toAdd.take(room).map { HomeItem.App(it) })
            }
            prefs[Keys.KNOWN_APPS] = allKeys.toStored()
        }
    }

    /** Legt alle Apps, die noch nicht auf dem Startbildschirm sind, hinten dazu. */
    suspend fun fillHomeWithAllApps(allKeys: List<String>, exclude: Set<String>) {
        updateHome { home ->
            val onHome = home.allKeys()
            val room = (MAX_HOME - home.size).coerceAtLeast(0)
            home + allKeys.filter { it !in onHome && it !in exclude }.take(room).map { HomeItem.App(it) }
        }
    }

    // ---------- Automatisch ordnen ----------

    /**
     * Ersetzt den Startbildschirm durch Ordner nach Kategorie (je Gruppe ein Ordner,
     * einzelne Apps bleiben einzeln). Die App-Liste bekommt dieselben Ordner.
     * @param groups (Ordnername, App-Schlüssel) in der gewünschten Reihenfolge
     */
    suspend fun organizeByCategory(groups: List<Pair<String, List<String>>>) {
        val homeItems = groups.flatMap { (name, keys) ->
            if (keys.size >= 2) {
                listOf(HomeItem.Folder(UUID.randomUUID().toString(), name, keys))
            } else {
                keys.map { HomeItem.App(it) }
            }
        }
        updateHome { homeItems }
        updateDrawerFolders {
            groups.filter { it.second.size >= 2 }.map { (name, keys) ->
                HomeItem.Folder(UUID.randomUUID().toString(), name, keys)
            }
        }
    }

    /** Ersetzt den Startbildschirm durch alle Apps einzeln, alphabetisch. Ordner werden aufgelöst. */
    suspend fun organizeAlphabetically(keysInOrder: List<String>) {
        updateHome { keysInOrder.map { HomeItem.App(it) } }
        updateDrawerFolders { emptyList() }
    }

    // ---------- Vorschläge (zuletzt/oft benutzt) ----------

    private fun readLaunchCounts(prefs: Preferences): Map<String, Int> = try {
        val obj = JSONObject(prefs[Keys.LAUNCH_COUNTS] ?: "{}")
        obj.keys().asSequence().associateWith { obj.getInt(it) }
    } catch (e: Exception) {
        emptyMap()
    }

    /** Merkt sich, dass eine App geöffnet wurde (nur lokal auf deinem Handy). */
    suspend fun recordLaunch(key: String) {
        dataStore.edit { prefs ->
            val counts = readLaunchCounts(prefs).toMutableMap()
            counts[key] = (counts[key] ?: 0) + 1
            prefs[Keys.LAUNCH_COUNTS] = JSONObject(counts as Map<*, *>).toString()
        }
    }

    // ---------- Ordner in der App-Liste ----------

    private fun readDrawerFolders(prefs: Preferences): List<HomeItem.Folder> {
        val json = prefs[Keys.DRAWER_FOLDERS] ?: return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                val apps = obj.getJSONArray("apps")
                HomeItem.Folder(
                    id = obj.getString("id"),
                    name = obj.optString("name"),
                    apps = (0 until apps.length()).map { apps.getString(it) },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Liest die App-Listen-Ordner, lässt [change] sie ändern und speichert (leere Ordner fallen weg). */
    private suspend fun updateDrawerFolders(change: (List<HomeItem.Folder>) -> List<HomeItem.Folder>) {
        dataStore.edit { prefs ->
            val array = JSONArray()
            change(readDrawerFolders(prefs)).filter { it.apps.isNotEmpty() }.forEach { folder ->
                array.put(
                    JSONObject()
                        .put("id", folder.id)
                        .put("name", folder.name)
                        .put("apps", JSONArray(folder.apps)),
                )
            }
            prefs[Keys.DRAWER_FOLDERS] = array.toString()
        }
    }

    private fun List<HomeItem.Folder>.withoutApps(keys: List<String>) = map { it.copy(apps = it.apps - keys.toSet()) }

    /** Neuer Ordner in der App-Liste mit diesen Apps. @return die ID des Ordners. */
    suspend fun drawerCreateFolder(keys: List<String>, name: String): String {
        val id = UUID.randomUUID().toString()
        updateDrawerFolders { folders ->
            folders.withoutApps(keys) + HomeItem.Folder(id = id, name = name, apps = keys.distinct())
        }
        return id
    }

    suspend fun drawerMoveToFolder(key: String, folderId: String) {
        updateDrawerFolders { folders ->
            folders.withoutApps(listOf(key)).map { if (it.id == folderId) it.copy(apps = it.apps + key) else it }
        }
    }

    /** Holt eine App aus dem Ordner zurück in die normale App-Liste. */
    suspend fun drawerRemoveFromFolder(key: String, folderId: String) {
        updateDrawerFolders { folders ->
            folders.map { if (it.id == folderId) it.copy(apps = it.apps - key) else it }
        }
    }

    suspend fun drawerRenameFolder(folderId: String, name: String) {
        updateDrawerFolders { folders -> folders.map { if (it.id == folderId) it.copy(name = name) else it } }
    }

    /** Löst den Ordner auf: Seine Apps stehen danach wieder einzeln in der App-Liste. */
    suspend fun drawerDissolveFolder(folderId: String) {
        updateDrawerFolders { folders -> folders.filterNot { it.id == folderId } }
    }

    // ---------- Sicherung ----------

    /** Startbildschirm, Dock und App-Listen-Ordner als JSON (für die Sicherung). */
    suspend fun exportJson(): JSONObject {
        val prefs = dataStore.data.first()
        return JSONObject()
            .put("home", prefs[Keys.HOME] ?: JSONObject.NULL)
            .put("homeV1", prefs[Keys.HOME_V1] ?: JSONObject.NULL)
            .put("dock", prefs[Keys.DOCK] ?: JSONObject.NULL)
            .put("drawerFolders", prefs[Keys.DRAWER_FOLDERS] ?: JSONObject.NULL)
    }

    /** Ersetzt die Anordnung durch die aus einer Sicherung. */
    suspend fun importJson(json: JSONObject) {
        dataStore.edit { prefs ->
            prefs.clear()
            json.optString("home").takeIf { json.has("home") && !json.isNull("home") }?.let { prefs[Keys.HOME] = it }
            json.optString("homeV1").takeIf { json.has("homeV1") && !json.isNull("homeV1") }?.let { prefs[Keys.HOME_V1] = it }
            json.optString("dock").takeIf { json.has("dock") && !json.isNull("dock") }?.let { prefs[Keys.DOCK] = it }
            json.optString("drawerFolders").takeIf { json.has("drawerFolders") && !json.isNull("drawerFolders") }
                ?.let { prefs[Keys.DRAWER_FOLDERS] = it }
        }
    }

    // ---------- Dock ----------

    /**
     * @param currentDock das Dock, wie es gerade angezeigt wird (auch die Standard-Apps).
     * @return false, wenn das Dock schon voll ist.
     */
    suspend fun addToDock(key: String, currentDock: List<String>): Boolean {
        if (key in currentDock) return true
        if (currentDock.size >= MAX_DOCK) return false
        dataStore.edit { it[Keys.DOCK] = (currentDock + key).toStored() }
        return true
    }

    suspend fun removeFromDock(key: String, currentDock: List<String>) {
        dataStore.edit { it[Keys.DOCK] = (currentDock - key).toStored() }
    }
}
