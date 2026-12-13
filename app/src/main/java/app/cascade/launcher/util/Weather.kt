package app.cascade.launcher.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class WeatherNow(
    val tempC: Int,
    val code: Int,
    val high: Int,
    val low: Int,
    val place: String,
)

object Weather {
    private var cached: WeatherNow? = null
    private var cachedAt = 0L

    fun description(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly cloudy"
        3 -> "Cloudy"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Weather"
    }

    fun gorilla(code: Int): String = when (code) {
        0 -> "☀"; 1, 2 -> "🌤"; 3 -> "☁"; 45, 48 -> "🌫"
        in 51..57 -> "🌦"; in 61..67 -> "🌧"; in 71..77 -> "❄"
        in 80..82 -> "🌧"; 85, 86 -> "🌨"; in 95..99 -> "⛈"
        else -> "🌡"
    }

    suspend fun load(context: Context, lat: Float, lon: Float): WeatherNow? = withContext(Dispatchers.IO) {
        if (System.currentTimeMillis() - cachedAt < 30 * 60_000L) return@withContext cached
        val useLat = if (!lat.isNaN()) lat else lastLocation(context)?.first ?: return@withContext cached
        val useLon = if (!lon.isNaN()) lon else lastLocation(context)?.second ?: return@withContext cached
        runCatching {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$useLat&longitude=$useLon" +
                    "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min" +
                    "&forecast_days=1&timezone=auto"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val root = JSONObject(body)
            val cur = root.getJSONObject("current")
            val daily = root.getJSONObject("daily")
            val result = WeatherNow(
                tempC = Math.round(cur.getDouble("temperature_2m")).toInt(),
                code = cur.getInt("weather_code"),
                high = Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0)).toInt(),
                low = Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0)).toInt(),
                place = "",
            )
            cached = result
            cachedAt = System.currentTimeMillis()
            result
        }.getOrNull() ?: cached
    }

    private fun lastLocation(context: Context): Pair<Float, Float>? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        for (p in providers) {
            runCatching {
                lm.getLastKnownLocation(p)?.let { return it.latitude.toFloat() to it.longitude.toFloat() }
            }
        }
        return null
    }

    fun peek(): WeatherNow? = cached
}

data class AgendaEvent(val title: String, val time: String, val allDay: Boolean, val start: Long)

object Agenda {
    suspend fun next(context: Context, limit: Int = 2): List<AgendaEvent> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR)
            != PackageManager.PERMISSION_GRANTED
        ) return@withContext emptyList()
        val begin = System.currentTimeMillis() - 5 * 60_000L
        val end = begin + 7L * 24 * 60 * 60 * 1000
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        android.content.ContentUris.appendId(builder, begin)
        android.content.ContentUris.appendId(builder, end)
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY,
        )
        val out = mutableListOf<AgendaEvent>()
        runCatching {
            context.contentResolver.query(
                builder.build(), projection, null, null, CalendarContract.Instances.BEGIN + " ASC"
            )?.use { c ->
                val today = Calendar.getInstance()
                while (c.moveToNext() && out.size < limit) {
                    val start = c.getLong(1)
                    val allDay = c.getInt(2) == 1
                    val cal = Calendar.getInstance().apply { timeInMillis = start }
                    val time: String = when {
                        allDay -> "All day"
                        cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) &&
                            cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) ->
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(start))
                        else -> SimpleDateFormat("EEE HH:mm", Locale.getDefault()).format(Date(start))
                    }
                    out.add(AgendaEvent(c.getString(0) ?: "Event", time, allDay, start))
                }
            }
        }
        out
    }
}
