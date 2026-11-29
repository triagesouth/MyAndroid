package com.myandroid.app.launcher

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.myandroid.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Eine App, die man starten kann. */
data class LauncherApp(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    /** Feste Nummer des Benutzerprofils (normal oder Arbeitsprofil). */
    val userSerial: Long,
    val icon: ImageBitmap,
    /** true = modernes Android-Symbol, das wir in jede Form zuschneiden dürfen. */
    val adaptiveIcon: Boolean,
    /** Vorinstallierte System-Apps kann man nicht deinstallieren. */
    val isSystemApp: Boolean,
    /** Einfarbige Version des Symbols (nur Form, ohne Farbe) – für getönte Symbole. null = gibt es nicht. */
    val monoIcon: ImageBitmap? = null,
) {
    /** Eindeutiger Name dieser App – so speichern wir, wo sie liegt. */
    val key: String = component.flattenToString() + "#" + userSerial
}

/** Alles, was der Startbildschirm anzeigt. */
data class LauncherData(
    val apps: List<LauncherApp>,
    val dock: List<LauncherApp>,
)

/**
 * Lädt die installierten Apps (mit Symbolen) und startet sie.
 * Die Liste aktualisiert sich von selbst, wenn du eine App installierst oder löschst.
 */
class AppRepository(
    private val context: Context,
    scope: CoroutineScope,
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    /** Meldet "neu laden!" – einmal am Anfang und bei jeder App-Änderung. */
    private val changes = callbackFlow {
        trySend(Unit)
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) { trySend(Unit) }
            override fun onPackageAdded(packageName: String?, user: UserHandle?) { trySend(Unit) }
            override fun onPackageChanged(packageName: String?, user: UserHandle?) { trySend(Unit) }
            override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) { trySend(Unit) }
            override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) { trySend(Unit) }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose { launcherApps.unregisterCallback(callback) }
    }

    /** null = wird noch geladen. Läuft im Hintergrund, damit nichts ruckelt. */
    val data: StateFlow<LauncherData?> = changes
        .conflate()
        .map { load() }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private fun load(): LauncherData {
        val iconSizePx = (context.resources.displayMetrics.density * 64).toInt()
        val density = context.resources.displayMetrics.densityDpi
        val apps = userManager.userProfiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            launcherApps.getActivityList(null, user).map { info ->
                val drawable = if (user == android.os.Process.myUserHandle()) {
                    info.getIcon(density)
                } else {
                    info.getBadgedIcon(density) // Arbeitsprofil: mit kleinem Koffer-Abzeichen
                }
                val (bitmap, adaptive) = renderIcon(drawable, iconSizePx)
                LauncherApp(
                    label = info.label.toString(),
                    component = info.componentName,
                    user = user,
                    userSerial = serial,
                    icon = bitmap,
                    adaptiveIcon = adaptive,
                    isSystemApp = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    monoIcon = renderMono(drawable, iconSizePx),
                )
            }
        }.sortedBy { it.label.lowercase() }

        return LauncherData(apps = apps, dock = defaultDock(apps))
    }

    /**
     * Malt ein App-Symbol in ein Bild. Moderne Symbole bestehen aus zwei Ebenen
     * (Hintergrund + Vordergrund). Wir malen sie OHNE die Samsung-Form, damit
     * das Theme die Form bestimmen kann.
     */
    private fun renderIcon(drawable: Drawable, size: Int): Pair<ImageBitmap, Boolean> {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        return if (drawable is AdaptiveIconDrawable) {
            // Die Ebenen sind 1,5x so groß wie der sichtbare Bereich.
            val inset = size / 4
            val bounds = Rect(-inset, -inset, size + inset, size + inset)
            drawable.background?.let { it.bounds = bounds; it.draw(canvas) }
            drawable.foreground?.let { it.bounds = bounds; it.draw(canvas) }
            bitmap.asImageBitmap() to true
        } else {
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bitmap.asImageBitmap() to false
        }
    }

    /**
     * Malt die einfarbige Ebene eines Symbols (Android 13+), falls die App eine hat.
     * Als ALPHA_8-Bild: nur Deckkraft, 1 Byte pro Pixel – spart Speicher.
     */
    private fun renderMono(drawable: Drawable, size: Int): ImageBitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || drawable !is AdaptiveIconDrawable) return null
        val mono = drawable.monochrome ?: return null
        return runCatching {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8)
            val inset = size / 4
            mono.bounds = Rect(-inset, -inset, size + inset, size + inset)
            mono.draw(Canvas(bitmap))
            bitmap.asImageBitmap()
        }.getOrNull()
    }

    /** Telefon, Nachrichten, Browser, Kamera – je nachdem, was bei dir Standard ist. */
    private fun defaultDock(apps: List<LauncherApp>): List<LauncherApp> {
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.example.com")).addCategory(Intent.CATEGORY_BROWSABLE),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        )
        val pm = context.packageManager
        return intents.mapNotNull { intent ->
            val pkg = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            apps.firstOrNull { it.component.packageName == pkg && it.user == android.os.Process.myUserHandle() }
        }.distinctBy { it.key }
    }

    /**
     * Startet eine App.
     * @param sourceBounds wo das Symbol ist (Android nutzt das z. B. für die Rückkehr-Animation)
     * @param options die Öffnen-Animation (siehe LauncherActivity)
     */
    fun launch(app: LauncherApp, sourceBounds: Rect? = null, options: Bundle? = null) {
        try {
            launcherApps.startMainActivity(app.component, app.user, sourceBounds, options)
        } catch (e: ActivityNotFoundException) {
            toast(R.string.toast_open_failed)
        } catch (e: SecurityException) {
            toast(R.string.toast_open_failed)
        }
    }

    /** Öffnet die Android-Einstellungen dieser App (Berechtigungen, Speicher, …). */
    fun openAppSettings(app: LauncherApp) {
        try {
            launcherApps.startAppDetailsActivity(app.component, app.user, null, null)
        } catch (e: Exception) {
            toast(R.string.toast_settings_failed)
        }
    }

    /**
     * Fragt Android, die App zu deinstallieren. Android zeigt dazu immer
     * selbst einen Bestätigungsdialog – es wird also nichts ohne Nachfrage gelöscht.
     */
    fun uninstall(app: LauncherApp) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.component.packageName, null))
            .putExtra(Intent.EXTRA_USER, app.user)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            toast(R.string.toast_uninstall_failed)
        }
    }

    private fun toast(@StringRes text: Int) {
        Toast.makeText(context, context.getString(text), Toast.LENGTH_SHORT).show()
    }
}
