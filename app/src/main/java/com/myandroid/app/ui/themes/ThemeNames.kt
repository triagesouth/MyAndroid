package com.myandroid.app.ui.themes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.myandroid.app.R
import com.myandroid.app.engine.theme.ThemeSpec

/**
 * Der Name eines Themes in der aktuellen Sprache.
 * Eingebaute Themes haben übersetzte Namen; eigene Themes (später) behalten ihren Namen.
 */
@Composable
fun themeName(spec: ThemeSpec): String = when (spec.id) {
    "wallpaper" -> stringResource(R.string.theme_wallpaper_name)
    "samsung_style" -> stringResource(R.string.theme_samsung_name)
    "ios_style" -> stringResource(R.string.theme_ios_name)
    "glass" -> stringResource(R.string.theme_glass_name)
    "minimal" -> stringResource(R.string.theme_minimal_name)
    "oled" -> stringResource(R.string.theme_oled_name)
    "sunset" -> stringResource(R.string.theme_sunset_name)
    "forest" -> stringResource(R.string.theme_forest_name)
    "nord" -> stringResource(R.string.theme_nord_name)
    "pastel" -> stringResource(R.string.theme_pastel_name)
    "neon" -> stringResource(R.string.theme_neon_name)
    else -> spec.name
}

@Composable
fun themeDescription(spec: ThemeSpec): String = when (spec.id) {
    "wallpaper" -> stringResource(R.string.theme_wallpaper_desc)
    "samsung_style" -> stringResource(R.string.theme_samsung_desc)
    "ios_style" -> stringResource(R.string.theme_ios_desc)
    "glass" -> stringResource(R.string.theme_glass_desc)
    "minimal" -> stringResource(R.string.theme_minimal_desc)
    "oled" -> stringResource(R.string.theme_oled_desc)
    "sunset" -> stringResource(R.string.theme_sunset_desc)
    "forest" -> stringResource(R.string.theme_forest_desc)
    "nord" -> stringResource(R.string.theme_nord_desc)
    "pastel" -> stringResource(R.string.theme_pastel_desc)
    "neon" -> stringResource(R.string.theme_neon_desc)
    else -> spec.description
}
