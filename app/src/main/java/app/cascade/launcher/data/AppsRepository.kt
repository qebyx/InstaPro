package app.cascade.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

class AppsRepository(
    private val context: Context,
    private val settings: SettingsRepository,
) {
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading

    private val iconCache = mutableMapOf<String, Drawable>()
    private val pm: PackageManager get() = context.packageManager

    suspend fun refresh() = withContext(Dispatchers.IO) {
        _loading.value = true
        val result = mutableListOf<AppEntry>()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val infos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        for (info in infos) {
            val activity = info.activityInfo ?: continue
            val label = activity.loadLabel(pm)?.toString()?.trim().orEmpty()
            if (label.isEmpty()) continue
            val key = ComponentName(activity.packageName, activity.name).flattenToString()
            result.add(
                AppEntry(
                    key = key,
                    label = label,
                    packageName = activity.packageName,
                    className = activity.name,
                )
            )
        }
        _apps.value = result.sortedWith(compareBy({ it.label.lowercase().firstOrNull() ?: '#' }, { it.label.lowercase() }))
        _loading.value = false
        iconCache.clear()
    }

    fun icon(entry: AppEntry): Drawable? {
        iconCache[entry.key]?.let { return it }
        val c = entry.component ?: return null
        val d = runCatching { pm.getActivityIcon(c) }.getOrNull() ?: return null
        iconCache[entry.key] = d
        return d
    }

    fun label(packageName: String): String = runCatching {
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName.substringAfterLast('.'))

    fun launch(entry: AppEntry) {
        val c = entry.component ?: return
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = c
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        runCatching { context.startActivity(intent) }.onFailure {
            Log.w("Cascade", "launch failed $c", it)
        }
    }

    fun launchFolderApp(key: String) {
        _apps.value.firstOrNull { it.key == key }?.let { launch(it) }
    }

    fun openShortcut(shortcut: ShortcutInfo) {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return
        runCatching { launcherApps.startShortcut(shortcut.`package`, shortcut.id, null, null, android.os.Process.myUserHandle()) }
    }

    fun shortcuts(entry: AppEntry): List<ShortcutInfo> {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        val c = entry.component ?: return emptyList()
        return runCatching {
            launcherApps.getShortcuts(
                LauncherApps.ShortcutQuery()
                    .setPackage(entry.packageName)
                    .setActivity(c)
                    .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED),
                android.os.Process.myUserHandle()
            ) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun shortcutsForPackage(pkg: String): List<ShortcutInfo> {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        return runCatching {
            launcherApps.getShortcuts(
                LauncherApps.ShortcutQuery()
                    .setPackage(pkg)
                    .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED),
                android.os.Process.myUserHandle()
            ) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun shortcutLabel(shortcut: ShortcutInfo): CharSequence =
        shortcut.shortLabel?.takeIf { it.isNotEmpty() } ?: shortcut.longLabel ?: "Shortcut"

    fun shortcutIcon(shortcut: ShortcutInfo): Drawable? =
        runCatching {
            context.getSystemService(LauncherApps::class.java)?.getShortcutIconDrawable(shortcut, 0)
        }.getOrNull()

    fun appInfo(entry: AppEntry) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", entry.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun open(entry: AppEntry) {
        val c = entry.component ?: return
        val intent = Intent(Intent.ACTION_MAIN).apply {
            component = c
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun uninstall(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:${entry.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun allAppsIncludingHidden(): List<AppEntry> = _apps.value

    fun withFolders(state: LauncherSettings): List<AppEntry> {
        val folders = state.folders.map { f ->
            AppEntry(
                key = "folder:${f.id}",
                label = f.name,
                packageName = "",
                className = null,
                folderId = f.id,
            )
        }
        return _apps.value.filter { it.key !in state.hiddenApps }
    }
}
