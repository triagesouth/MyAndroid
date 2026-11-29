package com.myandroid.app.data.themes

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myandroid.app.engine.theme.BuiltInThemes
import com.myandroid.app.engine.theme.ThemeJson
import com.myandroid.app.engine.theme.ThemeSpec
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.themesDataStore: DataStore<Preferences> by preferencesDataStore(name = "themes")

/** Speichert deine eigenen Themes dauerhaft (die eingebauten ändern sich nie). */
class ThemeRepository(context: Context) {

    private val dataStore = context.applicationContext.themesDataStore
    private val key = stringPreferencesKey("custom_themes")

    private fun parse(json: String?): List<ThemeSpec> {
        if (json == null) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { i ->
                try { ThemeJson.fromJson(array.getJSONObject(i)) } catch (e: Exception) { null }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun serialize(themes: List<ThemeSpec>): String =
        JSONArray().apply { themes.forEach { put(ThemeJson.toJson(it)) } }.toString()

    val customThemes: Flow<List<ThemeSpec>> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { parse(it[key]) }

    /** Speichert ein eigenes Theme (neu oder geändert). */
    suspend fun save(spec: ThemeSpec) {
        dataStore.edit { prefs ->
            val current = parse(prefs[key])
            val updated = if (current.any { it.id == spec.id }) {
                current.map { if (it.id == spec.id) spec else it }
            } else {
                current + spec
            }
            prefs[key] = serialize(updated)
        }
    }

    suspend fun delete(id: String) {
        dataStore.edit { prefs -> prefs[key] = serialize(parse(prefs[key]).filterNot { it.id == id }) }
    }

    // ---------- Sicherung ----------

    suspend fun exportJson(): JSONArray = JSONArray(serialize(customThemes.first()))

    suspend fun importJson(array: JSONArray) {
        dataStore.edit { it[key] = serialize(parse(array.toString())) }
    }
}

/** Findet ein Theme – zuerst bei deinen eigenen, sonst bei den eingebauten. */
fun resolveTheme(id: String, customThemes: List<ThemeSpec>): ThemeSpec =
    customThemes.firstOrNull { it.id == id } ?: BuiltInThemes.byId(id)
