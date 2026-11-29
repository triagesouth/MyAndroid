package com.myandroid.app.engine.theme

import org.json.JSONArray
import org.json.JSONObject

/**
 * Wandelt ein Theme in Text (JSON) um und zurück.
 * So kann man Themes speichern, als Datei exportieren und wieder importieren.
 */
object ThemeJson {

    const val FORMAT = "myandroid-theme"

    fun toJson(spec: ThemeSpec): JSONObject = JSONObject()
        .put("format", FORMAT)
        .put("version", 1)
        .put("id", spec.id)
        .put("name", spec.name)
        .put("description", spec.description)
        .put("light", paletteToJson(spec.light))
        .put("dark", paletteToJson(spec.dark))
        .put("useWallpaperColors", spec.useWallpaperColors)
        .put("cornerRadiusDp", spec.cornerRadiusDp)
        .put("headingFont", spec.headingFont.name)
        .put("headingWeight", spec.headingWeight)
        .put("iconShape", spec.iconShape.name)

    /** @throws org.json.JSONException wenn wichtige Teile fehlen */
    fun fromJson(json: JSONObject): ThemeSpec = ThemeSpec(
        id = json.getString("id"),
        name = json.optString("name", "Theme"),
        description = json.optString("description"),
        light = paletteFromJson(json.getJSONObject("light")),
        dark = paletteFromJson(json.getJSONObject("dark")),
        useWallpaperColors = json.optBoolean("useWallpaperColors", false),
        cornerRadiusDp = json.optInt("cornerRadiusDp", 24).coerceIn(0, 40),
        headingFont = enumOr(json.optString("headingFont"), HeadingFont.SYSTEM),
        headingWeight = json.optInt("headingWeight", 600).coerceIn(100, 900),
        iconShape = enumOr(json.optString("iconShape"), IconShape.CIRCLE),
    )

    private inline fun <reified T : Enum<T>> enumOr(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private fun paletteToJson(p: ColorPalette): JSONObject = JSONObject()
        .put("accent", p.accent)
        .put("onAccent", p.onAccent)
        .put("accentContainer", p.accentContainer)
        .put("onAccentContainer", p.onAccentContainer)
        .put("background", p.background)
        .put("surface", p.surface)
        .put("surfaceHigh", p.surfaceHigh)
        .put("text", p.text)
        .put("textSecondary", p.textSecondary)
        .put("divider", p.divider)
        .put("backgroundGradient", p.backgroundGradient?.let { JSONArray(it) } ?: JSONObject.NULL)

    private fun paletteFromJson(o: JSONObject): ColorPalette = ColorPalette(
        accent = o.getLong("accent"),
        onAccent = o.getLong("onAccent"),
        accentContainer = o.getLong("accentContainer"),
        onAccentContainer = o.getLong("onAccentContainer"),
        background = o.getLong("background"),
        surface = o.getLong("surface"),
        surfaceHigh = o.getLong("surfaceHigh"),
        text = o.getLong("text"),
        textSecondary = o.getLong("textSecondary"),
        divider = o.getLong("divider"),
        backgroundGradient = o.optJSONArray("backgroundGradient")?.let { arr ->
            (0 until arr.length()).map { arr.getLong(it) }
        },
    )
}
