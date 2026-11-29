package com.myandroid.app.launcher.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Eine Mitteilung, wie MyAndroid sie anzeigt. */
data class AppNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val contentIntent: PendingIntent?,
)

/**
 * Sammelstelle für Mitteilungen: Der Dienst unten trägt sie hier ein,
 * Launcher (Punkte an Symbolen, Liste im Control Center) und Insel lesen sie hier.
 * Alles bleibt auf dem Handy.
 */
object NotificationHub {
    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    /** Ob die animierte Insel bei neuen Mitteilungen erscheinen soll (aus den Einstellungen). */
    @Volatile var islandEnabled: Boolean = false

    internal var service: NotificationService? = null

    internal fun set(list: List<AppNotification>) {
        _notifications.value = list.sortedByDescending { it.postTime }
    }

    /** Hat der Nutzer MyAndroid den Zugriff auf Mitteilungen erlaubt? */
    fun hasAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(context, NotificationService::class.java).flattenToString()
        return enabled.split(':').any { it == me }
    }

    /** Mitteilung wegwischen (auch aus Samsungs Liste). */
    fun dismiss(key: String) {
        runCatching { service?.cancelNotification(key) }
    }

    fun dismissAll() {
        runCatching { service?.cancelAllNotifications() }
    }

    /** Antippen: öffnet, was die App für die Mitteilung vorgesehen hat. */
    fun open(notification: AppNotification) {
        runCatching { notification.contentIntent?.send() }
        dismiss(notification.key)
    }
}

/**
 * Liest Mitteilungen mit (nur wenn du es erlaubst). Daraus macht MyAndroid
 * Punkte an den Symbolen, die Liste im Control Center und die animierte Insel.
 */
class NotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationHub.service = this
        refresh()
    }

    override fun onListenerDisconnected() {
        NotificationHub.service = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        refresh()
        val item = sbn.toItem() ?: return
        if (NotificationHub.islandEnabled && sbn.packageName != packageName) {
            IslandOverlay.show(this, item)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        refresh()
    }

    private fun refresh() {
        val active = runCatching { activeNotifications?.toList() }.getOrNull().orEmpty()
        NotificationHub.set(active.mapNotNull { it.toItem() })
    }

    /** Nur "echte" Mitteilungen: keine dauerhaften (Musik, Laden …) und keine Sammel-Überschriften. */
    private fun StatusBarNotification.toItem(): AppNotification? {
        if (isOngoing) return null
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return null
        return AppNotification(key, packageName, title, text, postTime, notification.contentIntent)
    }
}
