package com.myandroid.app.data.widgets

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.provider.CalendarContract
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/** Der nächste Termin aus deinem Kalender. */
data class CalendarEvent(val title: String, val beginMillis: Long, val allDay: Boolean)

/** Das aktuelle Wetter. [code] = Wettercode von Open-Meteo (0 = klar, 61 = Regen, …). */
data class Weather(val temperatureC: Double, val code: Int)

/** Liest den nächsten Termin (nur lesen, nichts wird verändert). Braucht die Kalender-Erlaubnis. */
object CalendarSource {

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    suspend fun nextEvent(context: Context): CalendarEvent? = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext null
        val now = System.currentTimeMillis()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            android.content.ContentUris.appendId(it, now)
            android.content.ContentUris.appendId(it, now + 7L * 24 * 60 * 60 * 1000) // nächste 7 Tage
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        runCatching {
            context.contentResolver.query(uri, projection, null, null, "${CalendarContract.Instances.BEGIN} ASC")
                ?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val end = cursor.getLong(2)
                        if (end < now) continue // schon vorbei
                        return@use CalendarEvent(
                            title = cursor.getString(0) ?: "",
                            beginMillis = cursor.getLong(1),
                            allDay = cursor.getInt(3) == 1,
                        )
                    }
                    null
                }
        }.getOrNull()
    }
}

/**
 * Holt das Wetter von Open-Meteo (kostenlos, ohne Konto). Dafür wird nur dein
 * ungefährer Ort (auf ca. 10 km gerundet) an Open-Meteo geschickt.
 * Das Ergebnis wird 30 Minuten zwischengespeichert, um Akku und Daten zu sparen.
 */
object WeatherSource {

    private var cached: Weather? = null
    private var cachedAt = 0L
    private const val CACHE_MILLIS = 30 * 60 * 1000L

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    suspend fun current(context: Context): Weather? {
        cached?.let { if (System.currentTimeMillis() - cachedAt < CACHE_MILLIS) return it }
        if (!hasPermission(context)) return null
        val location = location(context) ?: return cached
        val weather = withContext(Dispatchers.IO) { fetch(location) } ?: return cached
        cached = weather
        cachedAt = System.currentTimeMillis()
        return weather
    }

    @SuppressLint("MissingPermission") // wird oben mit hasPermission geprüft
    private suspend fun location(context: Context): Location? {
        val manager = context.getSystemService(LocationManager::class.java)
        val last = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null) return last
        // Keine gespeicherte Position: einmal kurz fragen (max. 10 Sekunden).
        return withTimeoutOrNull(10_000) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    manager.getCurrentLocation(LocationManager.NETWORK_PROVIDER, null, context.mainExecutor) {
                        if (cont.isActive) cont.resumeWith(Result.success(it))
                    }
                }.onFailure { if (cont.isActive) cont.resumeWith(Result.success(null)) }
            }
        }
    }

    private fun fetch(location: Location): Weather? = runCatching {
        // Auf eine Nachkommastelle gerundet (~10 km) – genauer braucht das Wetter nicht.
        val lat = String.format(Locale.US, "%.1f", location.latitude)
        val lon = String.format(Locale.US, "%.1f", location.longitude)
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
        }
        try {
            val body = connection.inputStream.use { it.readBytes().decodeToString() }
            val current = JSONObject(body).getJSONObject("current")
            Weather(temperatureC = current.getDouble("temperature_2m"), code = current.getInt("weather_code"))
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}
