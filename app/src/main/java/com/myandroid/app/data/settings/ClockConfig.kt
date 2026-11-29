package com.myandroid.app.data.settings

import org.json.JSONObject

/** Position der Uhr auf dem Startbildschirm. */
enum class ClockAlign { LEFT, CENTER }

/** Schriftart der Uhr (nur Schriften, die auf jedem Android-Handy vorhanden sind). */
enum class ClockFont { SYSTEM, CONDENSED, SERIF, MONO }

/** Farbe von Uhr und Datum – wie beim iPhone gilt sie für beide. */
enum class ClockColor { WHITE, ACCENT }

/** Wo das Datum steht. iPhone: über der Uhrzeit. */
enum class ClockDate { ABOVE, BELOW, OFF }

/**
 * Wie die Uhr auf dem Startbildschirm aussieht. Alles davon kannst du in
 * MyAndroid → Launcher → Uhr einstellen.
 */
data class ClockConfig(
    val align: ClockAlign = ClockAlign.LEFT,
    val font: ClockFont = ClockFont.SYSTEM,
    /** 100 = hauchdünn … 900 = sehr fett */
    val weight: Int = 300,
    /** Größe der Uhrzeit in sp (iPhone-ähnlich: ca. 96) */
    val sizeSp: Int = 80,
    val color: ClockColor = ClockColor.WHITE,
    val date: ClockDate = ClockDate.BELOW,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("align", align.name)
        .put("font", font.name)
        .put("weight", weight)
        .put("sizeSp", sizeSp)
        .put("color", color.name)
        .put("date", date.name)

    companion object {
        private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
            enumValues<T>().firstOrNull { it.name == name } ?: default

        fun fromJson(json: JSONObject?): ClockConfig {
            if (json == null) return ClockConfig()
            val d = ClockConfig()
            return ClockConfig(
                align = enumOr(json.optString("align"), d.align),
                font = enumOr(json.optString("font"), d.font),
                weight = json.optInt("weight", d.weight).coerceIn(100, 900),
                sizeSp = json.optInt("sizeSp", d.sizeSp).coerceIn(40, 150),
                color = enumOr(json.optString("color"), d.color),
                date = enumOr(json.optString("date"), d.date),
            )
        }

        /** So sieht die Uhr beim iPhone-Look aus: mittig, groß, kräftig, Datum oben. */
        val IPHONE = ClockConfig(ClockAlign.CENTER, ClockFont.SYSTEM, 600, 96, ClockColor.WHITE, ClockDate.ABOVE)
    }
}
