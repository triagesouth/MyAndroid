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
    else -> spec.name
}

@Composable
fun themeDescription(spec: ThemeSpec): String = when (spec.id) {
    "wallpaper" -> stringResource(R.string.theme_wallpaper_desc)
    "samsung_style" -> stringResource(R.string.theme_samsung_desc)
    "ios_style" -> stringResource(R.string.theme_ios_desc)
    "glass" -> stringResource(R.string.theme_glass_desc)
    "minimal" -> stringResource(R.string.theme_minimal_desc)
    else -> spec.description
}
