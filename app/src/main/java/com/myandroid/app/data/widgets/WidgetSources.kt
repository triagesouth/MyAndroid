package com.myandroid.app.data.widgets

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.CalendarContract
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/** Der nächste Termin aus deinem Kalender. */
data class CalendarEvent(val title: String, val beginMillis: Long, val allDay: Boolean)

/** Das aktuelle Wetter. [code] = Wettercode von Open-Meteo (0 = klar, 61 = Regen, …). */
data class Weather(val temperatureC: Double, val code: Int, val place: String?)

/** Ergebnis beim Wetter-Laden – auch WARUM es nicht geklappt hat. */
sealed interface WeatherResult {
    data class Ok(val weather: Weather) : WeatherResult
    /** Keine Standort-Erlaubnis und kein fester Ort eingestellt. */
    data object NoPermission : WeatherResult
    /** Das Handy kennt gerade keinen Standort. */
    data object NoLocation : WeatherResult
    /** Kein Internet oder Open-Meteo nicht erreichbar. */
    data object NetworkError : WeatherResult
}

/** Ein Ort aus der Ortssuche. */
data class Place(val name: String, val latitude: Double, val longitude: Double) {
    /** So wird er gespeichert: "Name|Breite|Länge" */
    fun encode(): String = "$name|$latitude|$longitude"

    companion object {
        fun decode(text: String?): Place? {
            val parts = text?.split('|') ?: return null
            if (parts.size != 3) return null
            return Place(parts[0], parts[1].toDoubleOrNull() ?: return null, parts[2].toDoubleOrNull() ?: return null)
        }
    }
}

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
 * Holt das Wetter von Open-Meteo (kostenlos, ohne Konto).
 * Entweder für einen fest eingestellten Ort oder für den ungefähren Standort des Handys
 * (auf ca. 10 km gerundet). Ergebnis wird 30 Minuten zwischengespeichert.
 */
object WeatherSource {

    private var cached: Weather? = null
    private var cachedFor: String? = null
    private var cachedAt = 0L
    private const val CACHE_MILLIS = 30 * 60 * 1000L

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Vergisst das gespeicherte Ergebnis (z. B. beim Antippen des Widgets). */
    fun invalidate() {
        cachedAt = 0L
    }

    suspend fun current(context: Context, fixedPlace: Place?): WeatherResult {
        val cacheKey = fixedPlace?.encode() ?: "device"
        cached?.let {
            if (cachedFor == cacheKey && System.currentTimeMillis() - cachedAt < CACHE_MILLIS) return WeatherResult.Ok(it)
        }
        val (lat, lon, name) = when {
            fixedPlace != null -> Triple(fixedPlace.latitude, fixedPlace.longitude, fixedPlace.name)
            !hasPermission(context) -> return WeatherResult.NoPermission
            else -> {
                val loc = location(context) ?: return WeatherResult.NoLocation
                Triple(loc.latitude, loc.longitude, null)
            }
        }
        val weather = withContext(Dispatchers.IO) { fetch(lat, lon, name) } ?: return WeatherResult.NetworkError
        cached = weather
        cachedFor = cacheKey
        cachedAt = System.currentTimeMillis()
        return WeatherResult.Ok(weather)
    }

    @SuppressLint("MissingPermission") // wird oben mit hasPermission geprüft
    private suspend fun location(context: Context): Location? {
        val manager = context.getSystemService(LocationManager::class.java)
        val providers = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER,
        )
        val last = providers
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null) return last
        // Keine gespeicherte Position: einmal kurz fragen (max. 10 Sekunden).
        val provider = providers.firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
            ?: return null
        return withTimeoutOrNull(10_000) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    manager.getCurrentLocation(provider, null, context.mainExecutor) {
                        if (cont.isActive) cont.resumeWith(Result.success(it))
                    }
                }.onFailure { if (cont.isActive) cont.resumeWith(Result.success(null)) }
            }
        }
    }

    private fun fetch(latitude: Double, longitude: Double, place: String?): Weather? = runCatching {
        // Auf eine Nachkommastelle gerundet (~10 km) – genauer braucht das Wetter nicht.
        val lat = String.format(Locale.US, "%.1f", latitude)
        val lon = String.format(Locale.US, "%.1f", longitude)
        val json = getJson("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code")
        val current = json.getJSONObject("current")
        Weather(temperatureC = current.getDouble("temperature_2m"), code = current.getInt("weather_code"), place = place)
    }.getOrNull()

    /** Ortssuche für den festen Wetter-Ort (nur der eingegebene Name wird gesendet). */
    suspend fun searchPlaces(query: String, language: String): List<Place> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode(query.trim(), "UTF-8")
            val json = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=6&language=$language")
            val results = json.optJSONArray("results") ?: return@runCatching emptyList()
            (0 until results.length()).map { i ->
                val r = results.getJSONObject(i)
                val region = listOfNotNull(r.optString("admin1").takeIf { it.isNotBlank() }, r.optString("country").takeIf { it.isNotBlank() })
                Place(
                    name = (listOf(r.getString("name")) + region).joinToString(", "),
                    latitude = r.getDouble("latitude"),
                    longitude = r.getDouble("longitude"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun getJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
        }
        try {
            return JSONObject(connection.inputStream.use { it.readBytes().decodeToString() })
        } finally {
            connection.disconnect()
        }
    }
}

/** Kleine Helfer für die weiteren Widgets (alles ohne besondere Erlaubnis). */
object DeviceInfoSource {

    fun batteryPercent(context: Context): Int =
        context.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

    fun isCharging(context: Context): Boolean = context.getSystemService(BatteryManager::class.java).isCharging

    /** Nächster Wecker (aus jeder Wecker-App) als Zeitpunkt, oder null. */
    fun nextAlarmMillis(context: Context): Long? =
        context.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime

    /** Freier und gesamter Speicher in GB. */
    fun storageGb(): Pair<Double, Double> {
        val stat = StatFs(Environment.getDataDirectory().path)
        val gb = 1024.0 * 1024 * 1024
        return stat.availableBytes / gb to stat.totalBytes / gb
    }
}
