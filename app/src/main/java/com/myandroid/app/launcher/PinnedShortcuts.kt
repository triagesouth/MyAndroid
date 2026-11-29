package com.myandroid.app.launcher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.UserManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Context.shortcutStore: DataStore<Preferences> by preferencesDataStore(name = "pinned_shortcuts")

/**
 * Eine Verknüpfung, die eine andere App (z. B. Samsungs Sicherer Ordner für TikTok)
 * auf den Startbildschirm legen wollte.
 * - [shortcutId] gesetzt → moderne Verknüpfung (wird über Android gestartet)
 * - [intentUri] gesetzt → ältere Verknüpfung (wird direkt gestartet)
 */
data class PinnedShortcut(
    val key: String,
    val label: String,
    val packageName: String,
    val shortcutId: String?,
    val userSerial: Long,
    val intentUri: String?,
    val iconFile: String,
)

/** Speichert angenommene Verknüpfungen (mit Symbol als Bild-Datei). */
class PinnedShortcutRepository(private val context: Context) {

    private val store = context.applicationContext.shortcutStore
    private val key = stringPreferencesKey("shortcuts")
    private val iconDir = File(context.filesDir, "shortcut_icons").apply { mkdirs() }

    private fun parse(json: String?): List<PinnedShortcut> = try {
        val array = JSONArray(json ?: "[]")
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            PinnedShortcut(
                key = o.getString("key"),
                label = o.optString("label"),
                packageName = o.optString("pkg"),
                shortcutId = o.optString("id").takeIf { it.isNotBlank() },
                userSerial = o.optLong("user", 0),
                intentUri = o.optString("intent").takeIf { it.isNotBlank() },
                iconFile = o.optString("icon"),
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun serialize(list: List<PinnedShortcut>): String = JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("key", it.key).put("label", it.label).put("pkg", it.packageName)
                    .put("id", it.shortcutId ?: "").put("user", it.userSerial)
                    .put("intent", it.intentUri ?: "").put("icon", it.iconFile),
            )
        }
    }.toString()

    val shortcuts: Flow<List<PinnedShortcut>> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { parse(it[key]) }

    /** Symbol als PNG speichern (später kann man es oft nicht mehr abfragen). */
    fun saveIcon(drawable: Drawable?, bitmap: Bitmap?): String {
        val file = File(iconDir, UUID.randomUUID().toString() + ".png")
        val size = (context.resources.displayMetrics.density * 64).toInt()
        val bmp = bitmap ?: drawable?.let {
            Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { b ->
                it.setBounds(0, 0, size, size)
                it.draw(Canvas(b))
            }
        }
        if (bmp != null) file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file.path
    }

    suspend fun add(shortcut: PinnedShortcut) {
        store.edit { prefs ->
            val list = parse(prefs[key]).filterNot { it.label == shortcut.label && it.packageName == shortcut.packageName }
            prefs[key] = serialize(list + shortcut)
        }
    }

    suspend fun remove(shortcutKey: String) {
        store.edit { prefs -> prefs[key] = serialize(parse(prefs[key]).filterNot { it.key == shortcutKey }) }
    }
}

/**
 * Nimmt "Zum Startbildschirm hinzufügen"-Anfragen anderer Apps an (moderne Variante).
 * Unsichtbar: nimmt an, speichert, schließt sich sofort.
 */
class PinShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val launcherApps = getSystemService(LauncherApps::class.java)
        val request = runCatching { launcherApps.getPinItemRequest(intent) }.getOrNull()
        val info = request?.shortcutInfo
        if (request != null && request.isValid && request.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT && info != null) {
            val repo = PinnedShortcutRepository(this)
            val icon = runCatching { launcherApps.getShortcutIconDrawable(info, resources.displayMetrics.densityDpi) }.getOrNull()
            val serial = getSystemService(UserManager::class.java).getSerialNumberForUser(info.userHandle)
            val shortcut = PinnedShortcut(
                key = "pin:" + UUID.randomUUID(),
                label = (info.shortLabel ?: info.longLabel ?: info.`package`).toString(),
                packageName = info.`package`,
                shortcutId = info.id,
                userSerial = serial,
                intentUri = null,
                iconFile = repo.saveIcon(icon, null),
            )
            if (runCatching { request.accept() }.getOrDefault(false)) {
                CoroutineScope(Dispatchers.IO).launch { repo.add(shortcut) }
            }
        }
        finish()
    }
}

/** Ältere Variante: Apps schicken ein "INSTALL_SHORTCUT" mit Name, Bild und Ziel. */
class LegacyShortcutReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        @Suppress("DEPRECATION")
        val target = intent.getParcelableExtra<Intent>(Intent.EXTRA_SHORTCUT_INTENT) ?: return
        @Suppress("DEPRECATION")
        val name = intent.getStringExtra(Intent.EXTRA_SHORTCUT_NAME) ?: return
        @Suppress("DEPRECATION")
        val bitmap = intent.getParcelableExtra<Bitmap>(Intent.EXTRA_SHORTCUT_ICON)
        val repo = PinnedShortcutRepository(context)
        val shortcut = PinnedShortcut(
            key = "legacy:" + UUID.randomUUID(),
            label = name,
            packageName = target.`package` ?: target.component?.packageName.orEmpty(),
            shortcutId = null,
            userSerial = 0,
            intentUri = target.toUri(Intent.URI_INTENT_SCHEME),
            iconFile = repo.saveIcon(null, bitmap),
        )
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            repo.add(shortcut)
            pending.finish()
        }
    }
}
