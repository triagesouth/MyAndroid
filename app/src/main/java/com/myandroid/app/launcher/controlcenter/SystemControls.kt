package com.myandroid.app.launcher.controlcenter

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent

/**
 * Alles, was das Control Center am Handy steuern darf – nur über offizielle Android-Wege.
 * Was eine normale App NICHT direkt darf (WLAN/Bluetooth/Flugmodus an/aus), öffnet die
 * passende System-Seite oder das kleine System-Fenster dafür.
 */
class SystemControls(private val context: Context) {

    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val batteryManager = context.getSystemService(BatteryManager::class.java)

    // ---------- Taschenlampe ----------

    /** Die Kamera mit Blitz (oder null, wenn das Handy keine hat). */
    private val torchCameraId: String? = runCatching {
        cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    val hasTorch: Boolean get() = torchCameraId != null

    fun setTorch(on: Boolean) {
        val id = torchCameraId ?: return
        runCatching { cameraManager.setTorchMode(id, on) }
    }

    /** Wie viele Helligkeitsstufen die Taschenlampe hat (1 = nur an/aus). Android 13+. */
    val torchMaxLevel: Int = runCatching {
        val id = torchCameraId ?: return@runCatching 1
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
        } else {
            1
        }
    }.getOrDefault(1)

    /** Taschenlampe mit Helligkeit 1..[torchMaxLevel] einschalten. */
    fun setTorchStrength(level: Int) {
        val id = torchCameraId ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && torchMaxLevel > 1) {
            runCatching { cameraManager.turnOnTorchWithStrengthLevel(id, level.coerceIn(1, torchMaxLevel)) }
        }
    }

    /** Meldet, wenn die Taschenlampe an/aus geht (auch wenn eine andere App sie schaltet). */
    fun observeTorch(onChange: (Boolean) -> Unit): () -> Unit {
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == torchCameraId) onChange(enabled)
            }
        }
        cameraManager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        return { cameraManager.unregisterTorchCallback(callback) }
    }

    // ---------- Helligkeit & Drehen (brauchen die Erlaubnis "Systemeinstellungen ändern") ----------

    val canWriteSettings: Boolean get() = Settings.System.canWrite(context)

    /** Öffnet die System-Seite, auf der man MyAndroid das Ändern der Systemeinstellungen erlaubt. */
    fun requestWriteSettings() {
        open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")))
    }

    /** Helligkeit 0..1 */
    fun getBrightness(): Float =
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f

    fun setBrightness(value: Float) {
        if (!canWriteSettings) return
        val resolver = context.contentResolver
        // Automatische Helligkeit aus, sonst springt der Wert gleich zurück.
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, (value * 255).toInt().coerceIn(1, 255))
    }

    fun isAutoBrightness(): Boolean = Settings.System.getInt(
        context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
    ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC

    fun setAutoBrightness(on: Boolean) {
        if (!canWriteSettings) return
        Settings.System.putInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            if (on) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        )
    }

    fun isAutoRotate(): Boolean =
        Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1

    fun setAutoRotate(on: Boolean) {
        if (!canWriteSettings) return
        Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0)
    }

    // ---------- Ton ----------

    private fun getStream(stream: Int): Float {
        val max = audioManager.getStreamMaxVolume(stream).coerceAtLeast(1)
        return audioManager.getStreamVolume(stream) / max.toFloat()
    }

    private fun setStream(stream: Int, value: Float) {
        val max = audioManager.getStreamMaxVolume(stream)
        runCatching { audioManager.setStreamVolume(stream, (value * max).toInt(), 0) }
    }

    fun getVolume(): Float = getStream(AudioManager.STREAM_MUSIC)
    fun setVolume(value: Float) = setStream(AudioManager.STREAM_MUSIC, value)
    fun getRingVolume(): Float = getStream(AudioManager.STREAM_RING)
    fun setRingVolume(value: Float) = setStream(AudioManager.STREAM_RING, value)

    /** Vibration statt Klingelton. (Komplett lautlos braucht die "Nicht stören"-Erlaubnis.) */
    fun isVibrate(): Boolean = audioManager.ringerMode == AudioManager.RINGER_MODE_VIBRATE

    fun setVibrate(on: Boolean) {
        runCatching {
            audioManager.ringerMode = if (on) AudioManager.RINGER_MODE_VIBRATE else AudioManager.RINGER_MODE_NORMAL
        }
    }

    // ---------- Musik steuern (funktioniert mit Spotify, YouTube Music, …) ----------

    fun isMusicPlaying(): Boolean = audioManager.isMusicActive

    private fun mediaKey(code: Int) {
        val time = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_DOWN, code, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_UP, code, 0))
    }

    fun playPause() = mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun next() = mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    fun previous() = mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    // ---------- Akku ----------

    fun batteryPercent(): Int = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    fun isCharging(): Boolean = batteryManager.isCharging

    // ---------- System-Seiten öffnen ----------

    fun openInternetPanel() = open(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
    fun openWifiPanel() = open(Intent(Settings.Panel.ACTION_WIFI))
    fun openBluetoothSettings() = open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun openAirplaneSettings() = open(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    fun openHotspotSettings() = open(Intent("android.settings.TETHER_SETTINGS"), fallback = Intent(Settings.ACTION_WIRELESS_SETTINGS))
    fun openNfcPanel() = open(Intent(Settings.Panel.ACTION_NFC))
    fun openLocationSettings() = open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    fun openDoNotDisturb() = open(Intent("android.settings.ZEN_MODE_SETTINGS"))
    fun openBatterySaver() = open(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
    fun openDisplaySettings() = open(Intent(Settings.ACTION_DISPLAY_SETTINGS))
    fun openCastSettings() = open(Intent(Settings.ACTION_CAST_SETTINGS))
    fun openCamera() = open(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
    fun openAlarms() = open(Intent(AlarmClock.ACTION_SHOW_ALARMS))
    fun openTimers() = open(Intent(AlarmClock.ACTION_SHOW_TIMERS))
    fun openCalculator() = open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR))
    fun openSettings() = open(Intent(Settings.ACTION_SETTINGS))
    fun openVolumePanel() = open(Intent(Settings.Panel.ACTION_VOLUME))

    private fun open(intent: Intent, fallback: Intent? = null) {
        val ok = runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        if (!ok && fallback != null) {
            runCatching { context.startActivity(fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
