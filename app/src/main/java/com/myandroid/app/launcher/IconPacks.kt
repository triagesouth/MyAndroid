package com.myandroid.app.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/** Ein installiertes Symbolpaket (Icon Pack) aus dem Play Store. */
data class IconPackInfo(val packageName: String, val label: String)

/**
 * Ein geladenes Symbolpaket. Symbolpakete enthalten eine Liste "appfilter.xml",
 * die sagt: für App X nimm Bild Y. Das ist ein Standard, den fast alle Pakete benutzen.
 */
class IconPack(
    val packageName: String,
    private val resources: Resources,
    /** "ComponentInfo{paket/klasse}" → Bildname */
    private val mapping: Map<String, String>,
) {
    /** Alle Bilder im Paket (für die Auswahl "Symbol ändern"), alphabetisch. */
    val drawableNames: List<String> by lazy { mapping.values.distinct().sorted() }

    fun iconFor(component: ComponentName, density: Int): Drawable? =
        mapping["ComponentInfo{${component.packageName}/${component.className}}"]?.let { drawable(it, density) }

    fun drawable(name: String, density: Int): Drawable? {
        @Suppress("DiscouragedApi") // Symbolpakete funktionieren nur über Namen
        val id = resources.getIdentifier(name, "drawable", packageName)
        if (id == 0) return null
        return runCatching { resources.getDrawableForDensity(id, density, null) }.getOrNull()
    }
}

/** Findet und lädt Symbolpakete. Geladene Pakete werden gemerkt (Laden dauert etwas). */
class IconPackManager(private val context: Context) {

    private val cache = mutableMapOf<String, IconPack?>()

    /** Alle installierten Symbolpakete (die üblichen Erkennungs-Merkmale von Nova/ADW). */
    fun installedPacks(): List<IconPackInfo> {
        val pm = context.packageManager
        return listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")
            .flatMap { action -> runCatching { pm.queryIntentActivities(Intent(action), 0) }.getOrDefault(emptyList()) }
            .map { it.activityInfo.packageName }
            .distinct()
            .map { pkg ->
                val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
                IconPackInfo(pkg, label)
            }
            .sortedBy { it.label.lowercase() }
    }

    @Synchronized
    fun load(packageName: String): IconPack? = cache.getOrPut(packageName) {
        runCatching {
            val resources = context.packageManager.getResourcesForApplication(packageName)
            IconPack(packageName, resources, readAppFilter(resources, packageName))
        }.getOrNull()
    }

    @Suppress("DiscouragedApi")
    private fun readAppFilter(res: Resources, pkg: String): Map<String, String> {
        val parser: XmlPullParser = res.getIdentifier("appfilter", "xml", pkg).takeIf { it != 0 }
            ?.let { res.getXml(it) }
            ?: XmlPullParserFactory.newInstance().newPullParser().apply {
                setInput(res.assets.open("appfilter.xml"), "UTF-8")
            }
        val map = HashMap<String, String>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (component != null && drawable != null) map[component] = drawable
            }
            event = parser.next()
        }
        return map
    }

    /** Prüft, ob ein Paket noch installiert ist. */
    fun isInstalled(packageName: String): Boolean =
        runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess
}
