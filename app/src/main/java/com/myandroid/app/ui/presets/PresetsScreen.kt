package com.myandroid.app.ui.presets

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.data.settings.AppOpenAnimation
import com.myandroid.app.data.settings.AppSettings
import com.myandroid.app.data.settings.ClockAlign
import com.myandroid.app.data.settings.ClockColor
import com.myandroid.app.data.settings.ClockConfig
import com.myandroid.app.data.settings.ClockDate
import com.myandroid.app.data.settings.ClockFont
import com.myandroid.app.data.settings.HomeStyle
import com.myandroid.app.data.settings.IconStyle
import com.myandroid.app.engine.theme.BuiltInThemes
import com.myandroid.app.engine.theme.ThemeEngine
import com.myandroid.app.launcher.ui.toShape
import com.myandroid.app.ui.components.SettingsScaffold
import com.myandroid.app.ui.components.springClick
import com.myandroid.app.ui.theme.LocalDarkTheme
import com.myandroid.app.ui.theme.opaqueSurfaceColor

/** Ein fertiger Look: Theme + Launcher-Aufbau + Symbole + Animationen auf einen Tipp. */
data class LookPreset(
    val id: String,
    @param:StringRes val name: Int,
    @param:StringRes val description: Int,
    val themeId: String,
    val iconStyle: IconStyle,
    val iconSizeDp: Int,
    val showLabels: Boolean,
    val homeStyle: HomeStyle,
    val animationScale: Float,
    val appOpenAnimation: AppOpenAnimation,
    val clock: ClockConfig,
)

val lookPresets = listOf(
    LookPreset(
        "iphone", R.string.preset_iphone, R.string.preset_iphone_desc,
        themeId = "ios_style", iconStyle = IconStyle.ORIGINAL, iconSizeDp = 60, showLabels = true,
        homeStyle = HomeStyle.IOS, animationScale = 1f, appOpenAnimation = AppOpenAnimation.SCALE,
        clock = ClockConfig.IPHONE,
    ),
    LookPreset(
        "iphone_tinted", R.string.preset_iphone_tinted, R.string.preset_iphone_tinted_desc,
        themeId = "ios_style", iconStyle = IconStyle.TINTED, iconSizeDp = 60, showLabels = true,
        homeStyle = HomeStyle.IOS, animationScale = 1f, appOpenAnimation = AppOpenAnimation.SCALE,
        clock = ClockConfig.IPHONE,
    ),
    LookPreset(
        "clear_glass", R.string.preset_glass, R.string.preset_glass_desc,
        themeId = "glass", iconStyle = IconStyle.GLASS, iconSizeDp = 60, showLabels = true,
        homeStyle = HomeStyle.IOS, animationScale = 1f, appOpenAnimation = AppOpenAnimation.SCALE,
        clock = ClockConfig(ClockAlign.CENTER, ClockFont.CONDENSED, 200, 110, ClockColor.ACCENT, ClockDate.ABOVE),
    ),
    LookPreset(
        "samsung", R.string.preset_samsung, R.string.preset_samsung_desc,
        themeId = "samsung_style", iconStyle = IconStyle.ORIGINAL, iconSizeDp = 56, showLabels = true,
        homeStyle = HomeStyle.CLASSIC, animationScale = 1f, appOpenAnimation = AppOpenAnimation.REVEAL,
        clock = ClockConfig(ClockAlign.LEFT, ClockFont.SYSTEM, 300, 84, ClockColor.WHITE, ClockDate.BELOW),
    ),
    LookPreset(
        "wallpaper", R.string.preset_wallpaper, R.string.preset_wallpaper_desc,
        themeId = "wallpaper", iconStyle = IconStyle.TINTED, iconSizeDp = 56, showLabels = true,
        homeStyle = HomeStyle.CLASSIC, animationScale = 1f, appOpenAnimation = AppOpenAnimation.SCALE,
        clock = ClockConfig(ClockAlign.LEFT, ClockFont.SYSTEM, 500, 80, ClockColor.ACCENT, ClockDate.BELOW),
    ),
    LookPreset(
        "minimal", R.string.preset_minimal, R.string.preset_minimal_desc,
        themeId = "minimal", iconStyle = IconStyle.MONO, iconSizeDp = 52, showLabels = false,
        homeStyle = HomeStyle.CLASSIC, animationScale = 0.6f, appOpenAnimation = AppOpenAnimation.SYSTEM,
        clock = ClockConfig(ClockAlign.CENTER, ClockFont.SERIF, 300, 88, ClockColor.WHITE, ClockDate.BELOW),
    ),
    LookPreset(
        "oled", R.string.preset_oled, R.string.preset_oled_desc,
        themeId = "oled", iconStyle = IconStyle.ORIGINAL, iconSizeDp = 56, showLabels = true,
        homeStyle = HomeStyle.IOS, animationScale = 1f, appOpenAnimation = AppOpenAnimation.SCALE,
        clock = ClockConfig(ClockAlign.CENTER, ClockFont.SYSTEM, 200, 110, ClockColor.WHITE, ClockDate.ABOVE),
    ),
    LookPreset(
        "sunset", R.string.preset_sunset, R.string.preset_sunset_desc,
        themeId = "sunset", iconStyle = IconStyle.TINTED, iconSizeDp = 58, showLabels = true,
        homeStyle = HomeStyle.IOS, animationScale = 1f, appOpenAnimation = AppOpenAnimation.SCALE,
        clock = ClockConfig(ClockAlign.CENTER, ClockFont.SYSTEM, 600, 96, ClockColor.ACCENT, ClockDate.ABOVE),
    ),
    LookPreset(
        "forest", R.string.preset_forest, R.string.preset_forest_desc,
        themeId = "forest", iconStyle = IconStyle.ORIGINAL, iconSizeDp = 56, showLabels = true,
        homeStyle = HomeStyle.CLASSIC, animationScale = 1f, appOpenAnimation = AppOpenAnimation.REVEAL,
        clock = ClockConfig(ClockAlign.LEFT, ClockFont.SERIF, 400, 80, ClockColor.WHITE, ClockDate.BELOW),
    ),
    LookPreset(
        "nord", R.string.preset_nord, R.string.preset_nord_desc,
        themeId = "nord", iconStyle = IconStyle.MONO, iconSizeDp = 54, showLabels = true,
        homeStyle = HomeStyle.CLASSIC, animationScale = 1f, appOpenAnimation = AppOpenAnimation.SCALE,
        clock = ClockConfig(ClockAlign.CENTER, ClockFont.CONDENSED, 300, 100, ClockColor.WHITE, ClockDate.BELOW),
    ),
    LookPreset(
        "pastel", R.string.preset_pastel, R.string.preset_pastel_desc,
        themeId = "pastel", iconStyle = IconStyle.TINTED, iconSizeDp = 60, showLabels = true,
        homeStyle = HomeStyle.IOS, animationScale = 1.5f, appOpenAnimation = AppOpenAnimation.SCALE,
        clock = ClockConfig(ClockAlign.CENTER, ClockFont.SYSTEM, 700, 90, ClockColor.ACCENT, ClockDate.ABOVE),
    ),
    LookPreset(
        "neon", R.string.preset_neon, R.string.preset_neon_desc,
        themeId = "neon", iconStyle = IconStyle.TINTED, iconSizeDp = 56, showLabels = false,
        homeStyle = HomeStyle.IOS, animationScale = 0.6f, appOpenAnimation = AppOpenAnimation.REVEAL,
        clock = ClockConfig(ClockAlign.CENTER, ClockFont.MONO, 700, 84, ClockColor.ACCENT, ClockDate.BELOW),
    ),
)

private fun LookPreset.matches(s: AppSettings) =
    s.clock == clock && s.activeThemeId == themeId && s.iconStyle == iconStyle && s.homeStyle == homeStyle &&
        s.iconSizeDp == iconSizeDp && s.showLabels == showLabels

/**
 * Fertige Looks. Ein Tipp → Nachfrage → alles auf einmal umgestellt.
 * Deine Apps, Ordner und eigenen Themes bleiben dabei erhalten.
 */
@Composable
fun PresetsScreen(
    settings: AppSettings,
    onApply: (LookPreset) -> Unit,
    onOrganize: (OrganizeMode) -> Unit,
    onBack: () -> Unit,
) {
    var pending by remember { mutableStateOf<LookPreset?>(null) }
    var pendingOrganize by remember { mutableStateOf<OrganizeMode?>(null) }

    SettingsScaffold(title = stringResource(R.string.presets_title), onBack = onBack) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Apps ordnen
            item(span = { GridItemSpan(maxLineSpan) }) { GroupTitle(stringResource(R.string.organize_title)) }
            item { OrganizeCard(OrganizeMode.CATEGORIES, Icons.Rounded.Category) { pendingOrganize = OrganizeMode.CATEGORIES } }
            item { OrganizeCard(OrganizeMode.ALPHABETICAL, Icons.Rounded.SortByAlpha) { pendingOrganize = OrganizeMode.ALPHABETICAL } }

            // Looks
            item(span = { GridItemSpan(maxLineSpan) }) { GroupTitle(stringResource(R.string.presets_looks)) }
            items(lookPresets, key = { it.id }) { preset ->
                PresetCard(preset, active = preset.matches(settings), onClick = { pending = preset })
            }
        }
    }

    pendingOrganize?.let { mode ->
        AlertDialog(
            onDismissRequest = { pendingOrganize = null },
            containerColor = opaqueSurfaceColor(),
            title = { Text(stringResource(mode.title)) },
            text = { Text(stringResource(R.string.organize_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingOrganize = null
                    onOrganize(mode)
                }) { Text(stringResource(R.string.preset_apply)) }
            },
            dismissButton = { TextButton(onClick = { pendingOrganize = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    pending?.let { preset ->
        AlertDialog(
            onDismissRequest = { pending = null },
            containerColor = opaqueSurfaceColor(),
            title = { Text(stringResource(R.string.preset_apply_title, stringResource(preset.name))) },
            text = { Text(stringResource(R.string.preset_apply_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    onApply(preset)
                }) { Text(stringResource(R.string.preset_apply)) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Wie die Apps geordnet werden sollen. */
enum class OrganizeMode(@param:StringRes val title: Int, @param:StringRes val subtitle: Int) {
    CATEGORIES(R.string.organize_categories, R.string.organize_categories_sub),
    ALPHABETICAL(R.string.organize_alpha, R.string.organize_alpha_sub),
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@Composable
private fun OrganizeCard(mode: OrganizeMode, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .springClick(onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary) }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(mode.title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(mode.subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Karte mit einer kleinen Handy-Vorschau des Looks. */
@Composable
private fun PresetCard(preset: LookPreset, active: Boolean, onClick: () -> Unit) {
    val spec = BuiltInThemes.byId(preset.themeId)
    val dark = LocalDarkTheme.current
    val scheme = ThemeEngine.colorScheme(spec, dark, LocalContext.current)
    val palette = if (dark) spec.dark else spec.light
    // Hintergrund wie ein Hintergrundbild: Theme-Verlauf oder ein ruhiger Farbverlauf in der Akzentfarbe.
    val wallpaper = palette.backgroundGradient?.takeIf { !spec.useWallpaperColors }?.map { Color(it) }
        ?: listOf(scheme.primary.copy(alpha = 0.9f), Color(0xFF101018), scheme.primary.copy(alpha = 0.5f))
    val frame = RoundedCornerShape(26.dp)
    val iconShape = spec.iconShape.toShape()
    val sampleColors = listOf(0xFF34C759, 0xFF0A84FF, 0xFFFF9500, 0xFFFF2D55, 0xFFAF52DE, 0xFF32ADE6, 0xFFFFCC00, 0xFF5856D6)

    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .springClick(onClick = onClick)
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.62f)
                .clip(frame)
                .background(Brush.linearGradient(wallpaper))
                .border(if (active) 3.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f), frame)
                .padding(10.dp),
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Uhr wie im Look: mittig (iPhone) oder links, Datum oben oder unten
                val centered = preset.clock.align == ClockAlign.CENTER
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val clockColor = if (preset.clock.color == ClockColor.ACCENT) scheme.primary else Color.White
                    if (preset.clock.date == ClockDate.ABOVE) {
                        Box(Modifier.size(width = 36.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(clockColor.copy(alpha = 0.7f)))
                    }
                    Box(
                        Modifier
                            .size(width = (preset.clock.sizeSp * 0.75f).dp, height = (6 + preset.clock.weight / 60).dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(clockColor),
                    )
                    if (preset.clock.date == ClockDate.BELOW) {
                        Box(Modifier.size(width = 36.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(clockColor.copy(alpha = 0.7f)))
                    }
                }
                if (preset.homeStyle == HomeStyle.CLASSIC) Spacer(Modifier.weight(1f))
                repeat(2) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        repeat(4) { col ->
                            MiniIcon(
                                style = preset.iconStyle,
                                color = Color(sampleColors[(row * 4 + col) % sampleColors.size]),
                                accent = scheme.primary,
                                shape = iconShape,
                            )
                        }
                    }
                }
                if (preset.homeStyle == HomeStyle.IOS) Spacer(Modifier.weight(1f))
                // Dock
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = if (preset.homeStyle == HomeStyle.IOS) 0.22f else 0.14f))
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    repeat(4) { i ->
                        MiniIcon(preset.iconStyle, Color(sampleColors[(i + 3) % sampleColors.size]), scheme.primary, iconShape)
                    }
                }
            }
            if (active) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
        Text(
            stringResource(preset.name),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 4.dp, top = 10.dp),
        )
        Text(
            stringResource(preset.description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/** Ein angedeutetes App-Symbol im Stil des Looks. */
@Composable
private fun MiniIcon(style: IconStyle, color: Color, accent: Color, shape: androidx.compose.ui.graphics.Shape) {
    val (bg, dot) = when (style) {
        IconStyle.ORIGINAL -> color to Color.White.copy(alpha = 0.9f)
        IconStyle.TINTED -> Color(0xFF1C1C1E) to accent
        IconStyle.MONO -> Color.White.copy(alpha = 0.22f) to Color.White
        IconStyle.GLASS -> Color.White.copy(alpha = 0.3f) to Color.White
    }
    Box(
        Modifier
            .size(22.dp)
            .clip(shape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
    }
}
