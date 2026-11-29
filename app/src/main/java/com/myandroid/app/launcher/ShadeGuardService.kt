package com.myandroid.app.launcher

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo

/**
 * Gemeinsame Infos zwischen Launcher und Hilfsdienst.
 */
object ShadeGuard {
    /** Einstellung "Wischen von oben öffnet Control Center" */
    @Volatile var enabled: Boolean = true

    /** Ist der MyAndroid-Startbildschirm gerade vorne? */
    @Volatile var launcherOnTop: Boolean = false

    /** Wird vom Launcher gesetzt: öffnet unser Control Center. */
    @Volatile var openControlCenter: (() -> Unit)? = null

    /** Ist der Hilfsdienst in den Bedienungshilfen eingeschaltet? */
    fun isServiceEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val me = ComponentName(context, ShadeGuardService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(me, ignoreCase = true) }
    }
}

/**
 * Hilfsdienst (Bedienungshilfe): Zieht man auf dem MyAndroid-Startbildschirm Samsungs
 * Benachrichtigungs-Menü herunter, schließt er es sofort wieder und öffnet stattdessen
 * das MyAndroid Control Center. In anderen Apps passiert nichts.
 *
 * Er liest dafür NUR, welche Fenster gerade offen sind – keine Texte, keine Eingaben.
 */
class ShadeGuardService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var lastAction = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !ShadeGuard.enabled || !ShadeGuard.launcherOnTop) return
        if (event.packageName?.toString() != "com.android.systemui") return
        if (!isShadeOpen()) return
        val now = SystemClock.uptimeMillis()
        if (now - lastAction < 800) return
        lastAction = now

        performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
        handler.postDelayed({ ShadeGuard.openControlCenter?.invoke() }, 120)
    }

    /** Ist gerade ein großes System-Fenster offen, das nach Benachrichtigungs-Menü aussieht? */
    private fun isShadeOpen(): Boolean {
        val screenHeight = resources.displayMetrics.heightPixels
        val all = runCatching { windows }.getOrDefault(emptyList())
        val bounds = Rect()
        return all.any { window ->
            window.getBoundsInScreen(bounds)
            val title = window.title?.toString().orEmpty()
            Log.i("MyAndroidShade", "type=${window.type} title=$title height=${bounds.height()}")
            window.type == AccessibilityWindowInfo.TYPE_SYSTEM &&
                bounds.height() > screenHeight / 2 &&
                (title.contains("shade", ignoreCase = true) ||
                    title.contains("notification", ignoreCase = true) ||
                    title.contains("benachrichtigung", ignoreCase = true) ||
                    title.contains("quick", ignoreCase = true) ||
                    title.contains("panel", ignoreCase = true))
        }
    }

    override fun onInterrupt() = Unit
}
