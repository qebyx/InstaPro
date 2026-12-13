package app.cascade.launcher.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import app.cascade.launcher.LauncherApp
import app.cascade.launcher.data.AppEntry
import app.cascade.launcher.data.LauncherSettings
import app.cascade.launcher.service.UsageBreakerService
import app.cascade.launcher.util.Permissions
import app.cascade.launcher.util.ScreenLock
import java.io.File

class SettingsActivity : ComponentActivity() {

    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val app = application as LauncherApp
            val text = runCatching {
                contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text != null) app.settings.restoreJson(text)
            app.apps.refreshAsync()
        }
    }

    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            val app = application as LauncherApp
            runCatching {
                contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(app.settings.rawJson()) }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as LauncherApp
        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            SettingsScreen(
                settings = settings,
                apps = app.apps.apps.collectAsStateWithLifecycle().value,
                onUpdate = { block -> app.settings.update(block) },
                onClose = { finish() },
                onPickButtonApp = { key ->
                    app.settings.update { it.copy(buttonAction = key, buttonEnabled = true) }
                },
                onRequestUsage = { Permissions.usageAccess(this) },
                onRequestNotificationAccess = { Permissions.notificationAccess(this) },
                onRequestCalendar = { Permissions.requestCalendar(this, 41) },
                onRequestLocation = { Permissions.requestLocation(this, 42) },
                onOpenDefaultLauncher = { Permissions.defaultLauncherSettings(this) },
                onRequestAdmin = { ScreenLock.requestAdmin(this) },
                onExport = { exportLauncher.launch("cascade-backup.json") },
                onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                onReset = { app.settings.reset(); app.apps.refreshAsync() },
                onToggleUsageBreaker = { on ->
                    if (on) UsageBreakerService.start(this) else UsageBreakerService.stop(this)
                },
            )
        }
    }
}

private fun app.cascade.launcher.data.AppsRepository.refreshAsync() {
    MainScope().launch { refresh() }
}

@Composable
private fun SettingsScreen(
    settings: LauncherSettings,
    apps: List<AppEntry>,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onClose: () -> Unit,
    onPickButtonApp: (String) -> Unit,
    onRequestUsage: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRequestCalendar: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onRequestAdmin: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
    onToggleUsageBreaker: (Boolean) -> Unit,
) {
    val accent = Color(settings.accent)
    val context = LocalContext.current
    var picker by remember { mutableStateOf<PickerKind?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E11))) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Cascade", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(10.dp))
            Text(
                if (settings.pro) "PRO" else "FREE",
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                "Done",
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { onClose() }.padding(8.dp),
            )
        }

        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            SectionTitle("Ready-made themes")
            LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp)) {
                items(themes.size) { i ->
                    val theme = themes[i]
                    val locked = theme.pro && !settings.pro
                    Column(
                        modifier = Modifier
                            .width(132.dp)
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(theme.wallpaperFrom), Color(theme.wallpaperTo)),
                                    endY = 260f,
                                )
                            )
                            .clickable {
                                if (!locked) {
                                    onUpdate {
                                        it.copy(
                                            themeName = theme.name,
                                            accent = theme.accent,
                                            wallpaper = "gradient",
                                            fontFamily = theme.font,
                                            iconPack = theme.iconPack,
                                            clockStyle = theme.clockStyle,
                                        )
                                    }
                                }
                            }
                            .padding(14.dp),
                    ) {
                        Text(
                            "12:30",
                            color = Color(theme.wallpaperFrom).let { bg ->
                                if (bg.luminance() > 0.6f) Color(0xFF15161A) else Color.White
                            },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Light,
                        )
                        Spacer(Modifier.height(50.dp))
                        Text(
                            theme.name,
                            color = Color(theme.wallpaperFrom).let { bg ->
                                if (bg.luminance() > 0.6f) Color(0xFF15161A) else Color.White
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (locked) "PRO" else theme.tagline,
                            color = Color(theme.wallpaperFrom).let { bg ->
                                if (bg.luminance() > 0.6f) Color(0x9915161A) else Color(0x88FFFFFF)
                            },
                            fontSize = 10.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            SectionTitle("Color")
            AccentRow(settings.accent) { color -> onUpdate { it.copy(accent = color) } }

            SectionTitle("Appearance")
            SwitchRow("Usage Breaker", settings.usageBreaker) { on ->
                onUpdate { it.copy(usageBreaker = on) }
                onToggleUsageBreaker(on)
                if (on && !Permissions.hasUsageAccess(context)) onRequestUsage()
            }
            ActionRow("Choose apps for Usage Breaker", "${settings.usageBreakerApps.size} selected") {
                picker = PickerKind.Usage
            }
            SwitchRow("Plug and Play", settings.plugAndPlay) { on -> onUpdate { it.copy(plugAndPlay = on) } }
            SwitchRow("Hide status bar", settings.hideStatusBar) { on -> onUpdate { it.copy(hideStatusBar = on) } }
            ActionRow("Default launcher", if (Permissions.isDefaultLauncher(context)) "Cascade is the default" else "Choose Cascade") {
                onOpenDefaultLauncher()
            }
            SwitchRow("Double tap alphabet to sleep", settings.doubleTapToSleep) { on ->
                onUpdate { it.copy(doubleTapToSleep = on) }
                if (on) onRequestAdmin()
            }

            SectionTitle("Icons")
            Chips(iconPackOptions.map { it.first }, iconPackOptions.map { it.second }, settings.iconPack) { key ->
                onUpdate { it.copy(iconPack = key) }
            }
            Chips(listOf("original", "theme", "mono"), listOf("App colors", "Theme", "Mono"), settings.iconTint) { key ->
                onUpdate { it.copy(iconTint = key) }
            }
            Chips(listOf("squircle", "circle", "rounded"), listOf("Squircle", "Circle", "Rounded"), settings.iconShape) { key ->
                onUpdate { it.copy(iconShape = key) }
            }
            SliderRow("Icon size", settings.iconSize.toFloat(), 34f, 60f) { v ->
                onUpdate { it.copy(iconSize = v.toInt()) }
            }

            SectionTitle("Clock")
            Chips(
                listOf("stacked", "minimal", "split", "boldDate", "mono"),
                listOf("Stacked", "Minimal", "Split", "Bold date", "Mono"),
                settings.clockStyle,
            ) { key -> onUpdate { it.copy(clockStyle = key) } }
            SwitchRow("Hide clock", settings.hideClock) { on -> onUpdate { it.copy(hideClock = on) } }
            SwitchRow("Move clock down", settings.clockMovedDown) { on -> onUpdate { it.copy(clockMovedDown = on) } }
            SwitchRow("Weather in clock", settings.showWeather) { on ->
                onUpdate { it.copy(showWeather = on) }
                if (on) {
                    onRequestLocation()
                    onUpdate { it.copy(weatherLat = Float.NaN, weatherLon = Float.NaN) }
                }
            }
            SwitchRow("Agenda line", settings.showAgenda) { on ->
                onUpdate { it.copy(showAgenda = on) }
                if (on) onRequestCalendar()
            }
            SwitchRow("Battery percentage", settings.showBattery) { on -> onUpdate { it.copy(showBattery = on) } }
            SwitchRow("Now playing row", settings.showMedia) { on -> onUpdate { it.copy(showMedia = on) } }

            SectionTitle("Text")
            Chips(fontOptions.map { it.first }, fontOptions.map { it.second }, settings.fontFamily) { key ->
                onUpdate { it.copy(fontFamily = key) }
            }
            Text(
                "Aa Bb Cc — the quick brown fox",
                color = TextPrimary,
                fontSize = 20.sp,
                fontFamily = fontFor(settings.fontFamily),
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp),
            )
            SliderRow("Text size", settings.fontScale, 0.8f, 1.25f) { v -> onUpdate { it.copy(fontScale = v) } }

            SectionTitle("Home screen")
            SwitchRow("Show favorites", settings.showFavorites) { on -> onUpdate { it.copy(showFavorites = on) } }
            ActionRow("Edit favorites", "${settings.favorites.size} apps") { picker = PickerKind.Favorites }
            SwitchRow("Notification dots", settings.showNotificationDots) { on -> onUpdate { it.copy(showNotificationDots = on) } }
            SwitchRow("Floating button", settings.buttonEnabled) { on -> onUpdate { it.copy(buttonEnabled = on) } }
            ActionRow("Button action", apps.firstOrNull { it.key == settings.buttonAction }?.label ?: "Not set") {
                picker = PickerKind.Button
            }
            ActionRow("Manage pop-ups", "${settings.folders.size} folders") { picker = PickerKind.Folders }

            SectionTitle("Permissions")
            ActionRow("Notification access", grantedText(Permissions.isNotificationAccess(context))) { onRequestNotificationAccess() }
            ActionRow("Usage access", grantedText(Permissions.hasUsageAccess(context))) { onRequestUsage() }
            ActionRow("Calendar access", grantedText(Permissions.calendarGranted(context))) { onRequestCalendar() }
            ActionRow("Location for weather", grantedText(Permissions.hasLocation(context))) { onRequestLocation() }
            ActionRow("Device admin (double tap sleep)", grantedText(ScreenLock.isAdmin(context))) { onRequestAdmin() }

            SectionTitle("Backup")
            ActionRow("Export settings", "JSON file") { onExport() }
            ActionRow("Import settings", "Restore from JSON") { onImport() }

            SectionTitle("About")
            SwitchRow("Pro features unlocked (demo)", settings.pro) { on -> onUpdate { it.copy(pro = on) } }
            Text(
                "Cascade Launcher 1.0 · an original minimalist list launcher.\nNot affiliated with Niagara Launcher.",
                color = TextSecondary.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp),
            )
            ActionRow("Reset everything", "Delete all settings") { onReset() }
            Spacer(Modifier.height(60.dp))
        }
    }

    picker?.let { kind ->
        when (kind) {
            PickerKind.Favorites, PickerKind.Button, PickerKind.Usage -> AppPickerDialog(
                title = when (kind) {
                    PickerKind.Favorites -> "Favorites"
                    PickerKind.Button -> "Button action"
                    else -> "Usage Breaker apps"
                },
                apps = apps,
                selected = when (kind) {
                    PickerKind.Favorites -> settings.favorites.toSet()
                    PickerKind.Button -> setOf(settings.buttonAction)
                    else -> settings.usageBreakerApps.map { k -> apps.firstOrNull { it.packageName == k }?.key ?: k }.toSet()
                },
                single = kind == PickerKind.Button,
                onToggle = { entry, checked ->
                    when (kind) {
                        PickerKind.Favorites -> onUpdate { s ->
                            s.copy(favorites = if (checked) s.favorites + entry.key else s.favorites - entry.key)
                        }
                        PickerKind.Button -> {
                            if (checked) onPickButtonApp(entry.key)
                        }
                        else -> onUpdate { s ->
                            s.copy(
                                usageBreakerApps = if (checked) s.usageBreakerApps + entry.packageName
                                else s.usageBreakerApps - entry.packageName
                            )
                        }
                    }
                },
                onDismiss = { picker = null },
            )
            PickerKind.Folders -> FolderManagerDialog(settings, onUpdate) { picker = null }
        }
    }
}

private enum class PickerKind { Favorites, Button, Usage, Folders }

private fun grantedText(granted: Boolean) = if (granted) "Granted" else "Not granted"

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        color = TextSecondary.copy(alpha = 0.55f),
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 22.dp, top = 26.dp, bottom = 10.dp),
    )
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 22.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF4B5B8C)),
        )
    }
}

@Composable
private fun ActionRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value, color = TextSecondary, fontSize = 13.sp)
    }
}

@Composable
private fun SliderRow(title: String, value: Float, min: Float, max: Float, onChange: (Float) -> Unit) {
    Column(Modifier.padding(horizontal = 22.dp, vertical = 6.dp)) {
        Text(title, color = TextPrimary, fontSize = 15.sp)
        Slider(value = value, onValueChange = onChange, valueRange = min..max)
    }
}

@Composable
private fun Chips(keys: List<String>, labels: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp)) {
        items(keys.size) { i ->
            val key = keys[i]
            val active = key == selected
            Text(
                labels[i],
                color = if (active) Color.Black else TextPrimary,
                fontSize = 13.sp,
                modifier = Modifier
                    .padding(end = 8.dp, top = 4.dp, bottom = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) Color(0xFFDCE3F5) else Color.White.copy(alpha = 0.08f))
                    .clickable { onSelect(key) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun AccentRow(selected: Long, onSelect: (Long) -> Unit) {
    val colors = listOf(
        0xFF7C9CFF, 0xFF6FBF8B, 0xFFFF9BB3, 0xFFFFB86B, 0xFF4FD1C5,
        0xFFC9A227, 0xFFB9BEC9, 0xFFFFFFFF, 0xFF9B8CFF, 0xFFFF7A45,
    )
    LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp)) {
        items(colors.size) { i ->
            val c = colors[i]
            Box(
                modifier = Modifier
                    .padding(end = 12.dp, top = 4.dp, bottom = 4.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(if (c == selected) Color.Black.copy(alpha = 0.25f) else Color.Transparent)
                    .clickable { onSelect(c) },
            )
        }
    }
}

@Composable
private fun AppPickerDialog(
    title: String,
    apps: List<AppEntry>,
    selected: Set<String>,
    single: Boolean,
    onToggle: (AppEntry, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = apps.filter { it.label.contains(query, ignoreCase = true) }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize(0.86f)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(Color(0xFF16171B))
                .clickable { }
                .padding(top = 20.dp),
        ) {
            Text(title, color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 22.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 15.sp),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text("Search", color = TextSecondary, fontSize = 15.sp)
                    inner()
                },
            )
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered.size) { i ->
                    val app = filtered[i]
                    val checked = app.key in selected || app.packageName in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(app, !checked) }
                            .padding(horizontal = 22.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(app.label, color = TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(if (checked) "✓" else "", color = Color(0xFF7C9CFF), fontSize = 16.sp)
                    }
                }
            }
            Text(
                "Done",
                color = Color(0xFF7C9CFF),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDismiss() }
                    .padding(22.dp),
            )
        }
    }
}

@Composable
private fun FolderManagerDialog(
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize(0.86f)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(Color(0xFF16171B))
                .padding(top = 20.dp),
        ) {
            Text("Pop-up folders", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 22.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(settings.folders.size) { i ->
                    val f = settings.folders[i]
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(f.name, color = TextPrimary, fontSize = 15.sp)
                        Spacer(Modifier.width(8.dp))
                        Text("${f.apps.size} apps", color = TextSecondary, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (f.showInAppList) "In list" else "Hidden",
                            color = Color(0xFF7C9CFF),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                onUpdate { s ->
                                    s.copy(folders = s.folders.map {
                                        if (it.id == f.id) it.copy(showInAppList = !it.showInAppList) else it
                                    })
                                }
                            }.padding(6.dp),
                        )
                        Text(
                            "Delete",
                            color = Color(0xFFFF8B8B),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                onUpdate { s ->
                                    s.copy(
                                        folders = s.folders.filterNot { it.id == f.id },
                                        favorites = s.favorites - "folder:${f.id}",
                                    )
                                }
                            }.padding(6.dp),
                        )
                    }
                }
                item {
                    Text(
                        "Add apps to a pop-up from an app's long-press menu.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(22.dp),
                    )
                }
            }
            Text(
                "Done",
                color = Color(0xFF7C9CFF),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().clickable { onDismiss() }.padding(22.dp),
            )
        }
    }
}

private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue
