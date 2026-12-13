package app.cascade.launcher.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Small, dependency-free settings store. Everything lives in a single JSON blob so
 * backup and restore is just a copy of that blob.
 */
class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("cascade_launcher", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<LauncherSettings> = _state

    val current: LauncherSettings get() = _state.value

    fun update(block: (LauncherSettings) -> LauncherSettings) {
        val next = block(_state.value)
        if (next == _state.value) return
        _state.value = next
        prefs.edit().putString(KEY, encode(next).toString()).apply()
    }

    fun rawJson(): String = encode(_state.value).toString()

    fun restoreJson(json: String): Boolean = runCatching {
        val s = decode(JSONObject(json))
        _state.value = s
        prefs.edit().putString(KEY, json).apply()
        true
    }.getOrDefault(false)

    fun reset() {
        val s = LauncherSettings()
        _state.value = s
        prefs.edit().putString(KEY, encode(s).toString()).apply()
    }

    private fun load(): LauncherSettings {
        val raw = prefs.getString(KEY, null) ?: return LauncherSettings()
        return runCatching { decode(JSONObject(raw)) }.getOrDefault(LauncherSettings())
    }

    private fun encode(s: LauncherSettings): JSONObject = JSONObject().apply {
        put("accent", s.accent)
        put("themeName", s.themeName)
        put("wallpaper", s.wallpaper)
        put("iconPack", s.iconPack)
        put("iconTint", s.iconTint)
        put("iconShape", s.iconShape)
        put("clockStyle", s.clockStyle)
        put("clockMovedDown", s.clockMovedDown)
        put("fontFamily", s.fontFamily)
        put("fontScale", s.fontScale.toDouble())
        put("iconSize", s.iconSize)
        put("showFavorites", s.showFavorites)
        put("showNotificationDots", s.showNotificationDots)
        put("hideStatusBar", s.hideStatusBar)
        put("doubleTapToSleep", s.doubleTapToSleep)
        put("buttonEnabled", s.buttonEnabled)
        put("buttonAction", s.buttonAction)
        put("usageBreaker", s.usageBreaker)
        put("usageBreakerApps", JSONArray(s.usageBreakerApps.toList()))
        put("plugAndPlay", s.plugAndPlay)
        put("pro", s.pro)
        put("showWeather", s.showWeather)
        put("showAgenda", s.showAgenda)
        put("showBattery", s.showBattery)
        put("showMedia", s.showMedia)
        put("showSearchBar", s.showSearchBar)
        put("hideClock", s.hideClock)
        put("favorites", JSONArray(s.favorites))
        put("hiddenApps", JSONArray(s.hiddenApps.toList()))
        if (!s.weatherLat.isNaN()) put("weatherLat", s.weatherLat.toDouble())
        if (!s.weatherLon.isNaN()) put("weatherLon", s.weatherLon.toDouble())
        put("weatherPlace", s.weatherPlace)
        put("folders", JSONArray().apply {
            s.folders.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("showInAppList", f.showInAppList)
                    put("apps", JSONArray(f.apps))
                })
            }
        })
    }

    private fun decode(o: JSONObject): LauncherSettings {
        val d = LauncherSettings()
        fun str(k: String, def: String) = if (o.has(k) && !o.isNull(k)) o.getString(k) else def
        fun bool(k: String, def: Boolean) = if (o.has(k)) o.optBoolean(k, def) else def
        fun list(k: String): List<String> {
            val arr = o.optJSONArray(k) ?: return emptyList()
            return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotEmpty() }
        }
        val folders = mutableListOf<Folder>()
        o.optJSONArray("folders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val apps = mutableListOf<String>()
                f.optJSONArray("apps")?.let { a -> for (j in 0 until a.length()) apps.add(a.optString(j)) }
                folders.add(Folder(f.optString("id"), f.optString("name"), apps, f.optBoolean("showInAppList", true)))
            }
        }
        return LauncherSettings(
            accent = o.optLong("accent", d.accent),
            themeName = str("themeName", d.themeName),
            wallpaper = str("wallpaper", d.wallpaper),
            iconPack = str("iconPack", d.iconPack),
            iconTint = str("iconTint", d.iconTint),
            iconShape = str("iconShape", d.iconShape),
            clockStyle = str("clockStyle", d.clockStyle),
            clockMovedDown = bool("clockMovedDown", d.clockMovedDown),
            fontFamily = str("fontFamily", d.fontFamily),
            fontScale = o.optDouble("fontScale", 1.0).toFloat(),
            iconSize = o.optInt("iconSize", d.iconSize),
            showFavorites = bool("showFavorites", d.showFavorites),
            showNotificationDots = bool("showNotificationDots", d.showNotificationDots),
            hideStatusBar = bool("hideStatusBar", d.hideStatusBar),
            doubleTapToSleep = bool("doubleTapToSleep", d.doubleTapToSleep),
            buttonEnabled = bool("buttonEnabled", d.buttonEnabled),
            buttonAction = str("buttonAction", d.buttonAction),
            usageBreaker = bool("usageBreaker", d.usageBreaker),
            usageBreakerApps = list("usageBreakerApps").toSet(),
            plugAndPlay = bool("plugAndPlay", d.plugAndPlay),
            pro = bool("pro", d.pro),
            showWeather = bool("showWeather", d.showWeather),
            showAgenda = bool("showAgenda", d.showAgenda),
            showBattery = bool("showBattery", d.showBattery),
            showMedia = bool("showMedia", d.showMedia),
            showSearchBar = bool("showSearchBar", d.showSearchBar),
            hideClock = bool("hideClock", d.hideClock),
            favorites = list("favorites"),
            hiddenApps = list("hiddenApps").toSet(),
            folders = folders,
            weatherLat = o.optDouble("weatherLat", Double.NaN).toFloat(),
            weatherLon = o.optDouble("weatherLon", Double.NaN).toFloat(),
            weatherPlace = str("weatherPlace", d.weatherPlace),
        )
    }

    companion object {
        private const val KEY = "settings_v1"
    }
}
