package com.myandroid.app.launcher.controlcenter

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings

/**
 * Alles, was das Control Center am Handy steuern darf – nur über offizielle Android-Wege.
 * Was eine normale App NICHT direkt darf (WLAN/Bluetooth an/aus), öffnet die passende
 * System-Seite oder das kleine System-Fenster dafür.
 */
class SystemControls(private val context: Context) {

    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val audioManager = context.getSystemService(AudioManager::class.java)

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
        open(
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")),
        )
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

    fun isAutoRotate(): Boolean =
        Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1

    fun setAutoRotate(on: Boolean) {
        if (!canWriteSettings) return
        Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0)
    }

    // ---------- Lautstärke (Medien) ----------

    fun getVolume(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
    }

    fun setVolume(value: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (value * max).toInt(), 0) }
    }

    // ---------- System-Seiten öffnen ----------

    fun openInternetPanel() = open(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
    fun openWifiPanel() = open(Intent(Settings.Panel.ACTION_WIFI))
    fun openBluetoothSettings() = open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun openDoNotDisturb() = open(Intent("android.settings.ZEN_MODE_SETTINGS"))
    fun openCamera() = open(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
    fun openSettings() = open(Intent(Settings.ACTION_SETTINGS))
    fun openVolumePanel() = open(Intent(Settings.Panel.ACTION_VOLUME))

    private fun open(intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
