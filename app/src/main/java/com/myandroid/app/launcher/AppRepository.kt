package com.myandroid.app.launcher

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import android.os.Process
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Zu welchem Bereich eine App gehört. */
enum class AppProfile {
    /** Dein normaler Bereich */
    MAIN,
    /** Arbeitsprofil (mit Koffer-Symbol) */
    WORK,
    /** Privater Bereich von Android (kann gesperrt sein) */
    PRIVATE,
}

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
    val profile: AppProfile = AppProfile.MAIN,
    /** Kategorie, die die App selbst angibt (ApplicationInfo.CATEGORY_…), -1 = keine. */
    val category: Int = -1,
) {
    /** Eindeutiger Name dieser App – so speichern wir, wo sie liegt. */
    val key: String = component.flattenToString() + "#" + userSerial
}

/** Aktives Symbolpaket + eigene Namen/Symbole einzelner Apps. */
data class IconConfig(
    val iconPack: String? = null,
    val customizations: Map<String, AppCustomization> = emptyMap(),
)

/** Alles, was der Startbildschirm anzeigt. */
data class LauncherData(
    val apps: List<LauncherApp>,
    val dock: List<LauncherApp>,
    /** Gibt es einen privaten Bereich – und ist er gerade gesperrt? */
    val privateSpace: PrivateSpace? = null,
)

/** Der private Bereich von Android (ab Android 15). */
data class PrivateSpace(val user: UserHandle, val locked: Boolean)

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

    /** Findet und lädt Symbolpakete (Icon Packs). */
    val iconPacks = IconPackManager(context)

    /** Welches Symbolpaket aktiv ist und welche Apps eigene Namen/Symbole haben. */
    private val iconConfig = MutableStateFlow(IconConfig())

    /** Wird von der App gesetzt, wenn sich Symbolpaket oder eigene Namen/Symbole ändern. */
    fun setIconConfig(config: IconConfig) {
        iconConfig.value = config
    }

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

        // Wenn ein Profil (Arbeit/Privat) gesperrt oder entsperrt wird, neu laden.
        val profileReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) { trySend(Unit) }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                addAction(Intent.ACTION_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
            }
        }
        context.registerReceiver(profileReceiver, filter, Context.RECEIVER_NOT_EXPORTED)

        awaitClose {
            launcherApps.unregisterCallback(callback)
            runCatching { context.unregisterReceiver(profileReceiver) }
        }
    }

    /** null = wird noch geladen. Läuft im Hintergrund, damit nichts ruckelt. */
    val data: StateFlow<LauncherData?> = combine(changes, iconConfig) { _, config -> config }
        .conflate()
        .map { load(it) }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private fun load(config: IconConfig): LauncherData {
        val pack = config.iconPack?.let { iconPacks.load(it) }
        val iconSizePx = (context.resources.displayMetrics.density * 64).toInt()
        val density = context.resources.displayMetrics.densityDpi
        var privateSpace: PrivateSpace? = null
        // LauncherApps.profiles enthält – anders als UserManager – auch den privaten Bereich
        // (bei Samsung: der Sichere Ordner), sofern MyAndroid der Startbildschirm ist.
        val profiles = runCatching { launcherApps.profiles }.getOrNull()?.takeIf { it.isNotEmpty() } ?: userManager.userProfiles
        val apps = profiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            val profile = profileOf(user)
            if (profile == AppProfile.PRIVATE) {
                val locked = runCatching { userManager.isQuietModeEnabled(user) }.getOrDefault(true)
                privateSpace = PrivateSpace(user, locked)
                if (locked) return@flatMap emptyList() // gesperrt: Apps nicht zeigen
            }
            launcherApps.getActivityList(null, user).map { info ->
                val key = info.componentName.flattenToString() + "#" + serial
                val custom = config.customizations[key]
                val original = if (user == Process.myUserHandle()) {
                    info.getIcon(density)
                } else {
                    info.getBadgedIcon(density) // Arbeitsprofil: mit kleinem Koffer-Abzeichen
                }
                // Reihenfolge: selbst gewähltes Symbol → Symbolpaket → Original
                val drawable = custom?.icon?.let { iconFromPack(it, density) }
                    ?: pack?.iconFor(info.componentName, density)
                    ?: original
                val (bitmap, adaptive) = renderIcon(drawable, iconSizePx)
                LauncherApp(
                    label = custom?.label ?: info.label.toString(),
                    component = info.componentName,
                    user = user,
                    userSerial = serial,
                    icon = bitmap,
                    adaptiveIcon = adaptive,
                    isSystemApp = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    monoIcon = renderMono(drawable, iconSizePx),
                    profile = profile,
                    category = info.applicationInfo.category,
                )
            }
        }.sortedBy { it.label.lowercase() }

        return LauncherData(apps = apps, dock = defaultDock(apps), privateSpace = privateSpace)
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
        if (drawable !is AdaptiveIconDrawable) return null
        // 1. Wahl: die einfarbige Ebene, die die App selbst mitbringt (Android 13+)
        val mono = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) drawable.monochrome else null
        // 2. Wahl: der Vordergrund des Symbols (das Motiv ohne Hintergrund) als Umriss
        val layer = mono ?: drawable.foreground ?: return null
        return runCatching {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8)
            val inset = size / 4
            layer.bounds = Rect(-inset, -inset, size + inset, size + inset)
            layer.draw(Canvas(bitmap))
            // Füllt der Vordergrund fast alles aus, ist er kein echtes Motiv → nicht benutzen.
            if (mono == null && coverage(bitmap) > 0.72f) return@runCatching null
            bitmap.asImageBitmap()
        }.getOrNull()
    }

    /** Wie viel vom sichtbaren Bereich (mittlere 2/3) bedeckt ist: 0 = nichts, 1 = alles. */
    private fun coverage(bitmap: Bitmap): Float {
        val from = bitmap.width / 6
        val to = bitmap.width - from
        var covered = 0
        var total = 0
        for (y in from until to step 3) {
            for (x in from until to step 3) {
                total++
                if (android.graphics.Color.alpha(bitmap.getPixel(x, y)) > 40) covered++
            }
        }
        return if (total == 0) 0f else covered.toFloat() / total
    }

    /** "Paket|Bildname" → Bild aus diesem Symbolpaket. */
    private fun iconFromPack(ref: String, density: Int): Drawable? {
        val pkg = ref.substringBefore('|')
        val name = ref.substringAfter('|')
        return iconPacks.load(pkg)?.drawable(name, density)
    }

    /** Ein Bild aus einem Symbolpaket für die Vorschau (z. B. in der Symbol-Auswahl). */
    fun renderPackIcon(packageName: String, name: String, sizePx: Int): ImageBitmap? {
        val drawable = iconPacks.load(packageName)?.drawable(name, context.resources.displayMetrics.densityDpi) ?: return null
        return renderIcon(drawable, sizePx).first
    }

    /** Normal, Arbeit oder Privat? (Privater Bereich gibt es ab Android 15.) */
    private fun profileOf(user: UserHandle): AppProfile {
        if (user == Process.myUserHandle()) return AppProfile.MAIN
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val type = runCatching { launcherApps.getLauncherUserInfo(user)?.userType }.getOrNull()
            if (type == UserManager.USER_TYPE_PROFILE_PRIVATE) return AppProfile.PRIVATE
        }
        return AppProfile.WORK
    }

    /**
     * Privaten Bereich sperren oder entsperren. Android fragt beim Entsperren selbst
     * nach PIN/Fingerabdruck. Klappt nur, wenn MyAndroid der Standard-Startbildschirm ist.
     */
    fun setPrivateSpaceLocked(space: PrivateSpace, locked: Boolean) {
        val ok = runCatching { userManager.requestQuietModeEnabled(locked, space.user) }.isSuccess
        if (!ok) toast(R.string.private_needs_default)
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
            apps.firstOrNull { it.component.packageName == pkg && it.user == Process.myUserHandle() }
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
