package com.myandroid.app.lockscreen

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.IBinder
import com.myandroid.app.R

/**
 * Läuft im Hintergrund (mit kleiner Dauer-Mitteilung, so verlangt es Android) und zeigt
 * beim Ausschalten des Bildschirms den MyAndroid-Sperrbildschirm an, damit er beim
 * Einschalten schon da ist. Die echte Sperre (PIN/Fingerabdruck) bleibt Samsungs.
 */
class LockScreenService : Service() {

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) showLockScreen()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.lock_channel), NotificationManager.IMPORTANCE_MIN),
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(getString(R.string.lock_running))
            .setOngoing(true)
            .build()
        startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF), RECEIVER_NOT_EXPORTED)
    }

    private fun showLockScreen() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        // Nur wenn das Handy überhaupt eine Sperre hat (sonst gäbe es nichts zu ersetzen)
        if (!keyguard.isDeviceSecure && !keyguard.isKeyguardSecure) return
        runCatching {
            startActivity(
                Intent(this, LockScreenActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
            )
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL = "lockscreen"

        fun start(context: Context) {
            runCatching { context.startForegroundService(Intent(context, LockScreenService::class.java)) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, LockScreenService::class.java)) }
        }
    }
}
