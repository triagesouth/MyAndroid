package com.myandroid.app.launcher.controlcenter

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.ui.graphics.vector.ImageVector
import com.myandroid.app.R

/** Eine Kachel, die man im Control Center ein- oder ausblenden kann. */
data class CcTileInfo(val id: String, @param:StringRes val label: Int, val icon: ImageVector)

/** Alle Kacheln in ihrer Reihenfolge. Die IDs werden gespeichert – nicht umbenennen. */
val ccTileCatalog = listOf(
    CcTileInfo("torch", R.string.cc_torch, Icons.Rounded.FlashlightOn),
    CcTileInfo("rotate", R.string.cc_rotate, Icons.Rounded.ScreenRotation),
    CcTileInfo("vibrate", R.string.cc_vibrate, Icons.Rounded.Vibration),
    CcTileInfo("auto_brightness", R.string.cc_auto_brightness, Icons.Rounded.LightMode),
    CcTileInfo("internet", R.string.cc_internet, Icons.Rounded.Language),
    CcTileInfo("wifi", R.string.cc_wifi, Icons.Rounded.Wifi),
    CcTileInfo("bluetooth", R.string.cc_bluetooth, Icons.Rounded.Bluetooth),
    CcTileInfo("airplane", R.string.cc_airplane, Icons.Rounded.AirplanemodeActive),
    CcTileInfo("hotspot", R.string.cc_hotspot, Icons.Rounded.WifiTethering),
    CcTileInfo("nfc", R.string.cc_nfc, Icons.Rounded.Nfc),
    CcTileInfo("location", R.string.cc_location, Icons.Rounded.LocationOn),
    CcTileInfo("dnd", R.string.cc_dnd, Icons.Rounded.DoNotDisturbOn),
    CcTileInfo("battery_saver", R.string.cc_battery_saver, Icons.Rounded.BatterySaver),
    CcTileInfo("cast", R.string.cc_cast, Icons.Rounded.Cast),
    CcTileInfo("camera", R.string.cc_camera, Icons.Rounded.PhotoCamera),
    CcTileInfo("alarm", R.string.cc_alarm, Icons.Rounded.Alarm),
    CcTileInfo("timer", R.string.cc_timer, Icons.Rounded.Timer),
    CcTileInfo("calculator", R.string.cc_calculator, Icons.Rounded.Calculate),
    CcTileInfo("recents", R.string.recents_title, Icons.Rounded.History),
    CcTileInfo("settings", R.string.cc_settings, Icons.Rounded.Settings),
    CcTileInfo("myandroid", R.string.app_name, Icons.Rounded.Palette),
)
