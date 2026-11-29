package com.myandroid.app.launcher

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.customDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_customizations")

/**
 * Eigener Name und/oder eigenes Symbol für eine App.
 * [icon] = "Symbolpaket|Bildname" (null = normales Symbol).
 */
data class AppCustomization(val label: String? = null, val icon: String? = null)

/** Speichert, welche Apps du umbenannt oder mit einem anderen Symbol versehen hast. */
class AppCustomizationRepository(context: Context) {

    private val dataStore = context.applicationContext.customDataStore
    private val key = stringPreferencesKey("customizations")

    private fun parse(json: String?): Map<String, AppCustomization> = try {
        val obj = JSONObject(json ?: "{}")
        obj.keys().asSequence().associateWith { k ->
            val o = obj.getJSONObject(k)
            AppCustomization(
                label = o.optString("label").takeIf { it.isNotBlank() },
                icon = o.optString("icon").takeIf { it.isNotBlank() },
            )
        }
    } catch (e: Exception) {
        emptyMap()
    }

    private fun serialize(map: Map<String, AppCustomization>): String = JSONObject().apply {
        map.forEach { (k, c) -> put(k, JSONObject().put("label", c.label ?: "").put("icon", c.icon ?: "")) }
    }.toString()

    val customizations: Flow<Map<String, AppCustomization>> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { parse(it[key]) }

    /** Speichert Name/Symbol für eine App. Beides leer → zurück zum Original. */
    suspend fun set(appKey: String, customization: AppCustomization) {
        dataStore.edit { prefs ->
            val map = parse(prefs[key]).toMutableMap()
            if (customization.label == null && customization.icon == null) map.remove(appKey) else map[appKey] = customization
            prefs[key] = serialize(map)
        }
    }

    // ---------- Sicherung ----------

    suspend fun exportJson(): JSONObject = JSONObject(serialize(customizations.first()))

    suspend fun importJson(json: JSONObject) {
        dataStore.edit { it[key] = serialize(parse(json.toString())) }
    }
}
