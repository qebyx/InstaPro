package app.cascade.launcher.data

import android.content.ComponentName

data class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    val className: String?,
    val folderId: String? = null,
) {
    /** Component that can be launched, or null for folders. */
    val component: ComponentName?
        get() = if (!isFolder && packageName.isNotEmpty() && className != null) ComponentName(packageName, className) else null

    val isFolder: Boolean get() = folderId != null

    val letter: Char
        get() {
            val c = label.trim().firstOrNull() ?: '#'
            return if (c.isLetter()) c.uppercaseChar() else '#'
        }
}

data class Folder(
    val id: String,
    val name: String,
    val apps: List<String> = emptyList(),
    val showInAppList: Boolean = true,
)

data class LauncherSettings(
    val accent: Long = 0xFF7C9CFF,
    val themeName: String = "Midnight",
    val wallpaper: String = "none",
    val iconPack: String = "system",       // system, dots, outline, outlineChroma, material, sticker
    val iconTint: String = "original",     // original, theme, mono
    val iconShape: String = "squircle",    // squircle, circle, rounded
    val clockStyle: String = "stacked",    // stacked, minimal, split, boldDate, mono
    val clockMovedDown: Boolean = false,
    val fontFamily: String = "sans",       // sans, serif, mono, casual
    val fontScale: Float = 1f,
    val iconSize: Int = 44,
    val showFavorites: Boolean = true,
    val showNotificationDots: Boolean = true,
    val hideStatusBar: Boolean = false,
    val doubleTapToSleep: Boolean = false,
    val buttonEnabled: Boolean = false,
    val buttonAction: String = "",         // app key, empty = none
    val usageBreaker: Boolean = false,
    val usageBreakerApps: Set<String> = emptySet(),
    val plugAndPlay: Boolean = false,
    val pro: Boolean = true,
    val showWeather: Boolean = true,
    val showAgenda: Boolean = true,
    val showBattery: Boolean = true,
    val showMedia: Boolean = true,
    val showSearchBar: Boolean = true,
    val hideClock: Boolean = false,
    val favorites: List<String> = emptyList(),
    val hiddenApps: Set<String> = emptySet(),
    val folders: List<Folder> = emptyList(),
    val weatherLat: Float = Float.NaN,
    val weatherLon: Float = Float.NaN,
    val weatherPlace: String = "",
)

/** Events used by the UI to talk to the activity. */
sealed class LauncherEvent {
    object ExpandNotifications : LauncherEvent()
    object ShowToastMessage : LauncherEvent()
}
