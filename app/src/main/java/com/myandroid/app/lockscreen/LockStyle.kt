package com.myandroid.app.lockscreen

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.lockStore: DataStore<Preferences> by preferencesDataStore(name = "lock_style")

/** Schriften für die große Uhr. */
enum class LockFont(val family: FontFamily) {
    CLASSIC(FontFamily.SansSerif),
    SERIF(FontFamily.Serif),
    MONO(FontFamily.Monospace),
    HANDWRITTEN(FontFamily.Cursive),
}

/** Farben für Uhr und Datum. */
val lockColors = listOf(
    Color.White,
    Color(0xFFFFE6A7),
    Color(0xFFA7D8FF),
    Color(0xFFFFB3C7),
    Color(0xFFB8F2C2),
    Color(0xFFD6C2FF),
    Color(0xFFFF9F45),
)

/**
 * So sieht dein Sperrbildschirm aus.
 * @param background "g:3" = eingebauter Farbverlauf Nr. 3, "p:datei.jpg" = eigenes Foto, "" = Samsungs Hintergrund
 */
data class LockStyle(
    val background: String = "g:0",
    val font: LockFont = LockFont.CLASSIC,
    val bold: Boolean = true,
    val colorIndex: Int = 0,
    val showBattery: Boolean = true,
    val showAlarm: Boolean = true,
    val showNotifications: Boolean = true,
    val dim: Float = 0.15f,
) {
    val color: Color get() = lockColors.getOrElse(colorIndex) { Color.White }
    val weight: FontWeight get() = if (bold) FontWeight.SemiBold else FontWeight.Light

    fun toJson(): String = JSONObject()
        .put("bg", background).put("font", font.name).put("bold", bold).put("color", colorIndex)
        .put("battery", showBattery).put("alarm", showAlarm).put("notes", showNotifications)
        .put("dim", dim.toDouble())
        .toString()

    companion object {
        fun fromJson(json: String?): LockStyle {
            if (json.isNullOrBlank()) return LockStyle()
            return runCatching {
                val o = JSONObject(json)
                val d = LockStyle()
                LockStyle(
                    background = o.optString("bg", d.background),
                    font = LockFont.entries.firstOrNull { it.name == o.optString("font") } ?: d.font,
                    bold = o.optBoolean("bold", d.bold),
                    colorIndex = o.optInt("color", 0).coerceIn(0, lockColors.lastIndex),
                    showBattery = o.optBoolean("battery", true),
                    showAlarm = o.optBoolean("alarm", true),
                    showNotifications = o.optBoolean("notes", true),
                    dim = o.optDouble("dim", 0.15).toFloat().coerceIn(0f, 0.7f),
                )
            }.getOrDefault(LockStyle())
        }
    }
}

class LockStyleRepository(context: Context) {
    private val store = context.applicationContext.lockStore
    private val key = stringPreferencesKey("style")

    val style: Flow<LockStyle> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { LockStyle.fromJson(it[key]) }

    suspend fun update(change: (LockStyle) -> LockStyle) {
        store.edit { prefs -> prefs[key] = change(LockStyle.fromJson(prefs[key])).toJson() }
    }
}
