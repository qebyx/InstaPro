@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cascade.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cascade.launcher.data.AppEntry
import app.cascade.launcher.data.AppsRepository
import app.cascade.launcher.data.Folder
import app.cascade.launcher.data.LauncherSettings
import app.cascade.launcher.data.SettingsRepository
import app.cascade.launcher.service.NotifInfo
import app.cascade.launcher.service.NotificationService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PopupTarget(val entry: AppEntry, val folder: Folder?)

/** The swipe-right panel: notifications, shortcuts and, for folders, the apps inside. */
@Composable
fun PopupOverlay(
    target: PopupTarget,
    settings: LauncherSettings,
    appsRepo: AppsRepository,
    appsByKey: Map<String, AppEntry>,
    notifications: List<NotifInfo>,
    onDismiss: () -> Unit,
    onOpenApp: (AppEntry) -> Unit,
    onAppInfo: () -> Unit,
) {
    val accent = Color(settings.accent)
    val family = fontFor(settings.fontFamily)
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, Motion.gentle) }
    val drawable = remember(target.entry.key, settings.iconPack) {
        if (target.entry.isFolder) null else appsRepo.icon(target.entry)
    }
    val shortcuts = remember(target.entry.key) {
        if (target.entry.isFolder || target.entry.packageName.isEmpty()) emptyList()
        else appsRepo.shortcuts(target.entry)
    }
    val folderApps = remember(target.entry.key, settings.folders) {
        target.folder?.apps?.mapNotNull { appsByKey[it] }.orEmpty()
    }
    var replyTo by remember { mutableStateOf<NotifInfo?>(null) }
    var replyText by remember { mutableStateOf("") }
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = appear.value }
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable { onDismiss() }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .graphicsLayer {
                    val p = appear.value
                    alpha = p
                    translationX = (1f - p) * size.width * 0.16f
                    scaleX = 0.94f + 0.06f * p
                    scaleY = 0.94f + 0.06f * p
                }
                .padding(top = 40.dp)
                .clip(RoundedCornerShape(topEnd = 32.dp, topStart = 6.dp))
                .background(Color(0xF217181C))
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (target.entry.isFolder) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) { Text("◦", color = accent, fontSize = 24.sp) }
                } else {
                    AppIcon(
                        entry = target.entry,
                        drawable = drawable,
                        label = target.entry.label,
                        size = 56.dp,
                        pack = settings.iconPack,
                        tintMode = settings.iconTint,
                        shape = settings.iconShape,
                        accent = accent,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        target.entry.label,
                        color = TextPrimary,
                        fontSize = (24 * settings.fontScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = family,
                    )
                    Text(
                        when {
                            target.entry.isFolder -> "${folderApps.size} apps"
                            shortcuts.isNotEmpty() -> "${shortcuts.size} shortcuts"
                            else -> target.entry.packageName
                        },
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontFamily = family,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (folderApps.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text("IN THIS POP-UP", color = TextSecondary.copy(alpha = 0.7f), fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(10.dp))
                Column {
                    folderApps.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { app ->
                                Column(
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenApp(app) }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    AppIcon(
                                        entry = app,
                                        drawable = remember(app.key) { appsRepo.icon(app) },
                                        label = app.label,
                                        size = 42.dp,
                                        pack = settings.iconPack,
                                        tintMode = settings.iconTint,
                                        shape = settings.iconShape,
                                        accent = accent,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        app.label,
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.width(72.dp)) }
                        }
                    }
                }
            }

            if (shortcuts.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text("SHORTCUTS", color = TextSecondary.copy(alpha = 0.7f), fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(shortcuts.size) { i ->
                        val shortcut = shortcuts[i]
                        Column(
                            modifier = Modifier
                                .width(80.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable {
                                    appsRepo.openShortcut(shortcut)
                                    onDismiss()
                                }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val icon = remember(shortcut.id) { appsRepo.shortcutIcon(shortcut) }
                            AppIcon(
                                entry = null,
                                drawable = icon,
                                label = appsRepo.shortcutLabel(shortcut).toString(),
                                size = 34.dp,
                                pack = settings.iconPack,
                                tintMode = settings.iconTint,
                                shape = "circle",
                                accent = accent,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                appsRepo.shortcutLabel(shortcut).toString(),
                                color = TextSecondary,
                                fontSize = 10.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text("NOTIFICATIONS", color = TextSecondary.copy(alpha = 0.7f), fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            if (notifications.isEmpty()) {
                Text(
                    "No notifications",
                    color = TextSecondary.copy(alpha = 0.5f),
                    fontSize = 13.sp,
                    fontFamily = family,
                    modifier = Modifier.padding(vertical = 14.dp),
                )
            } else {
                notifications.forEach { notif ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { if (notif.canReply) replyTo = notif }
                            .padding(vertical = 10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                notif.title,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(notif.time)),
                                color = TextSecondary.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                            )
                        }
                        if (notif.text.isNotBlank()) {
                            Text(
                                notif.text,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        if (notif.canReply) {
                            Text(
                                "Swipe here to reply",
                                color = accent,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            if (replyTo != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            val n = replyTo
                            if (n != null && replyText.isNotBlank()) {
                                NotificationService.reply(context, n, replyText)
                            }
                            replyText = ""
                            replyTo = null
                        }),
                        decorationBox = { inner ->
                            if (replyText.isEmpty()) Text("Reply to ${replyTo?.title}", color = TextSecondary, fontSize = 14.sp)
                            inner()
                        },
                    )
                    Text(
                        "Send",
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val n = replyTo
                                if (n != null && replyText.isNotBlank()) {
                                    NotificationService.reply(context, n, replyText)
                                }
                                replyText = ""
                                replyTo = null
                            }
                            .padding(6.dp),
                    )
                }
            }

            Spacer(Modifier.height(26.dp))
            Row(modifier = Modifier.padding(bottom = 30.dp)) {
                if (!target.entry.isFolder) {
                    PillButton("App info", accent) { onAppInfo() }
                    Spacer(Modifier.width(10.dp))
                }
                PillButton("Close", accent) { onDismiss() }
            }
        }
    }
}

@Composable
fun PillButton(text: String, accent: Color, onClick: () -> Unit) {
    Text(
        text,
        color = TextPrimary,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 9.dp),
    )
}

/** Long-press sheet for apps and pop-up folders. */
@Composable
fun ActionSheet(
    entry: AppEntry,
    settings: LauncherSettings,
    appsRepo: AppsRepository,
    folder: Folder?,
    settingsRepo: SettingsRepository,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onEditPopup: () -> Unit,
) {
    val accent = Color(settings.accent)
    val family = fontFor(settings.fontFamily)
    val context = LocalContext.current
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, Motion.gentle) }
    val isFavorite = settings.favorites.contains(entry.key)
    val shortcuts = remember(entry.key) {
        if (entry.isFolder || entry.packageName.isEmpty()) emptyList() else appsRepo.shortcuts(entry)
    }
    var showFolderPicker by remember { mutableStateOf(false) }
    val apps = appsRepo.apps.collectAsState().value

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = appear.value }
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { onDismiss() }
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    val p = appear.value
                    alpha = p
                    translationY = (1f - p) * size.height * 0.28f
                }
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFF17181C))
                .padding(horizontal = 22.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.2f))
            )
            Spacer(Modifier.height(18.dp))
            Text(
                entry.label,
                color = TextPrimary,
                fontSize = (20 * settings.fontScale).sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = family,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (entry.isFolder) "Pop-up folder" else entry.packageName,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))

            SheetRow("Open") { onOpen() }
            if (isFavorite) {
                SheetRow("Remove from favorites") {
                    settingsRepo.update { s -> s.copy(favorites = s.favorites - entry.key) }
                    onDismiss()
                }
            } else if (!entry.isFolder) {
                SheetRow("Add to favorites") {
                    settingsRepo.update { s -> s.copy(favorites = s.favorites + entry.key) }
                    onDismiss()
                }
            }
            SheetRow(if (entry.isFolder) "Edit pop-up" else "Edit ${entry.label} pop-up") { onEditPopup() }

            if (!entry.isFolder) {
                if (entry.packageName in settings.usageBreakerApps) {
                    SheetRow("Remove from Usage Breaker") {
                        settingsRepo.update { s -> s.copy(usageBreakerApps = s.usageBreakerApps - entry.packageName) }
                        onDismiss()
                    }
                } else {
                    SheetRow("Add to Usage Breaker") {
                        settingsRepo.update { s -> s.copy(usageBreakerApps = s.usageBreakerApps + entry.packageName, usageBreaker = true) }
                        onDismiss()
                    }
                }
                SheetRow("Add to pop-up folder") { showFolderPicker = true }
                SheetRow("Hide app") {
                    settingsRepo.update { s ->
                        s.copy(hiddenApps = s.hiddenApps + entry.key, favorites = s.favorites - entry.key)
                    }
                    onDismiss()
                }
                SheetRow("App info") {
                    appsRepo.appInfo(entry)
                    onDismiss()
                }
                SheetRow("Uninstall") {
                    appsRepo.uninstall(entry)
                    onDismiss()
                }
            } else if (folder != null) {
                SheetRow(if (folder.showInAppList) "Remove from app list" else "Show in app list") {
                    settingsRepo.update { s ->
                        s.copy(folders = s.folders.map {
                            if (it.id == folder.id) it.copy(showInAppList = !it.showInAppList) else it
                        })
                    }
                    onDismiss()
                }
                SheetRow("Delete pop-up folder") {
                    settingsRepo.update { s ->
                        s.copy(
                            folders = s.folders.filterNot { it.id == folder.id },
                            favorites = s.favorites - entry.key,
                        )
                    }
                    onDismiss()
                }
            }

            if (shortcuts.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("SHORTCUTS", color = TextSecondary.copy(alpha = 0.7f), fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(6.dp))
                shortcuts.take(4).forEach { sc ->
                    SheetRow(appsRepo.shortcutLabel(sc).toString()) {
                        appsRepo.openShortcut(sc)
                        onDismiss()
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Close",
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onDismiss() }
                    .padding(vertical = 14.dp),
            )
            Spacer(Modifier.height(30.dp))
        }
    }

    if (showFolderPicker && !entry.isFolder) {
        val existing = settings.folders
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { showFolderPicker = false }
            )
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(30.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF1E2025))
                    .padding(20.dp)
                    .heightIn(max = 420.dp)
            ) {
                Text("Add to pop-up folder", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    item {
                        SheetRow("＋ New folder with ${entry.label}") {
                            val id = System.currentTimeMillis().toString()
                            settingsRepo.update { s ->
                                s.copy(folders = s.folders + Folder(id, "Folder", listOf(entry.key)))
                            }
                            showFolderPicker = false
                            onDismiss()
                        }
                    }
                    items(existing.size) { i ->
                        val f = existing[i]
                        SheetRow(f.name) {
                            settingsRepo.update { s ->
                                s.copy(folders = s.folders.map {
                                    if (it.id == f.id) it.copy(apps = (it.apps + entry.key).distinct()) else it
                                })
                            }
                            showFolderPicker = false
                            onDismiss()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetRow(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = TextPrimary,
        fontSize = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 13.dp),
    )
}

/** Swipe-down search across apps and pop-up folders. */
@Composable
fun SearchOverlay(
    apps: List<AppEntry>,
    folders: List<Folder>,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onPick: (AppEntry) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val accent = Color(settings.accent)
    val family = fontFor(settings.fontFamily)
    val folderEntries = folders.map {
        AppEntry("folder:${it.id}", it.name, "", null, it.id)
    }
    val results = remember(query, apps) {
        if (query.isBlank()) apps.take(8)
        else (apps + folderEntries)
            .filter { it.label.contains(query, ignoreCase = true) }
            .sortedBy { it.label.lowercase().indexOf(query.lowercase()).let { i -> if (i < 0) 999 else i } }
            .take(30)
    }
    LaunchedEffect(Unit) {
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xF2101113)).imePadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    textStyle = TextStyle(color = TextPrimary, fontSize = 22.sp, fontFamily = family),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { results.firstOrNull()?.let(onPick) }),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text("Search apps", color = TextSecondary.copy(alpha = 0.5f), fontSize = 22.sp, fontFamily = family)
                        }
                        inner()
                    },
                )
                Text(
                    "Cancel",
                    color = accent,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(8.dp),
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(results.size) { i ->
                    val entry = results[i]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(entry) }
                            .padding(horizontal = 22.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (entry.isFolder) {
                            Text("◦", color = accent, fontSize = 20.sp, modifier = Modifier.size(34.dp))
                        } else {
                            AppIcon(
                                entry = entry,
                                drawable = appIconOf(entry),
                                label = entry.label,
                                size = 34.dp,
                                pack = settings.iconPack,
                                tintMode = settings.iconTint,
                                shape = settings.iconShape,
                                accent = accent,
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(
                            entry.label,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontFamily = family,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }
}

@Composable
private fun appIconOf(entry: AppEntry): android.graphics.drawable.Drawable? {
    val repo = remember { appRepo() }
    return remember(entry.key) { repo?.icon(entry) }
}

private fun appRepo(): AppsRepository? = runCatching {
    app.cascade.launcher.LauncherApp.instance.apps
}.getOrNull()
