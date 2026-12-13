@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.cascade.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.cascade.launcher.data.AppEntry
import app.cascade.launcher.data.AppsRepository
import app.cascade.launcher.data.Folder
import app.cascade.launcher.data.LauncherSettings
import app.cascade.launcher.data.SettingsRepository
import app.cascade.launcher.service.NotificationRepository
import app.cascade.launcher.service.NotificationService
import app.cascade.launcher.util.Agenda
import app.cascade.launcher.util.AgendaEvent
import app.cascade.launcher.util.ScreenLock
import app.cascade.launcher.util.Weather
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    settingsRepo: SettingsRepository,
    appsRepo: AppsRepository,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by settingsRepo.state.collectAsState()
    val apps by appsRepo.apps.collectAsState()
    val notifications by NotificationRepository.notifications.collectAsState()
    val media by NotificationRepository.nowPlaying.collectAsState()

    var battery by remember { mutableIntStateOf(100) }
    var weather by remember { mutableStateOf(Weather.peek()) }
    var events by remember { mutableStateOf<List<AgendaEvent>>(emptyList()) }
    var searchOpen by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf<PopupTarget?>(null) }
    var sheet by remember { mutableStateOf<AppEntry?>(null) }
    var showFolderSheet by remember { mutableStateOf<Folder?>(null) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val level = intent?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100) ?: 100
                if (level >= 0 && scale > 0) battery = level * 100 / scale
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    LaunchedEffect(settings.weatherLat, settings.weatherLon, settings.showWeather) {
        if (settings.showWeather) weather = Weather.load(context, settings.weatherLat, settings.weatherLon)
    }
    LaunchedEffect(settings.showAgenda) {
        if (settings.showAgenda) events = Agenda.next(context, 2)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (settings.showAgenda) scope.launch { events = Agenda.next(context, 2) }
    }

    val accent = Color(settings.accent)
    val family = fontFor(settings.fontFamily)
    val appsByKey = remember(apps) { apps.associateBy { it.key } }
    val folders = settings.folders
    val folderEntries = remember(folders) {
        folders.filter { it.showInAppList }.map {
            AppEntry(key = "folder:${it.id}", label = it.name, packageName = "", className = null, folderId = it.id)
        }
    }
    val favorites = remember(settings.favorites, appsByKey, folderEntries) {
        settings.favorites.mapNotNull { key -> appsByKey[key] ?: folderEntries.firstOrNull { it.key == key } }
    }
    val favoriteKeys = remember(favorites) { favorites.map { it.key }.toSet() }
    val allApps = remember(apps, settings.hiddenApps, favoriteKeys, folderEntries) {
        (apps.filter { it.key !in settings.hiddenApps && it.key !in favoriteKeys } + folderEntries)
            .sortedWith(compareBy({ it.label.lowercase().firstOrNull() ?: '#' }, { it.label.lowercase() }))
    }
    val letters = remember(allApps) { allApps.map { it.letter }.distinct().sorted() }
    val rowOffset = if (settings.showFavorites && favorites.isNotEmpty()) favorites.size + 1 else 0
    val listState = rememberLazyListState()

    fun scrollToLetter(letter: Char) {
        val idx = allApps.indexOfFirst { it.letter == letter }
        if (idx >= 0) scope.launch { listState.scrollToItem(rowOffset + idx) }
    }

    fun openApp(entry: AppEntry) {
        if (entry.isFolder) {
            folders.firstOrNull { it.id == entry.folderId }?.let { showFolderSheet = it }
        } else {
            appsRepo.launch(entry)
        }
    }

    val panelOpen = searchOpen || popup != null || sheet != null || showFolderSheet != null
    val depth by animateFloatAsState(
        targetValue = if (panelOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "panelDepth",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // The home content steps back and blurs when a panel opens.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blurred(Motion.PANEL_BLUR_DP * depth, depth > 0.02f)
                .graphicsLayer {
                    val s = 1f - 0.04f * depth
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.32f * depth
                }
        ) {
            WallpaperBackground(settings)

            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Spacer(Modifier.height(if (settings.clockMovedDown) 48.dp else 14.dp))
                ClockArea(
                    settings = settings,
                    weather = weather,
                    events = events,
                    battery = battery,
                    media = media,
                    onClockClick = {
                        if (settings.hideClock) onOpenSettings() else runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    onClockLongClick = onOpenSettings,
                    onMediaClick = {
                        val pkg = media?.packageName ?: return@ClockArea
                        runCatching {
                            context.packageManager.getLaunchIntentForPackage(pkg)?.let {
                                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(it)
                            }
                        }
                    },
                    onMediaToggle = { NotificationService.toggleMediaPlayPause(context) },
                )
                Spacer(Modifier.height(10.dp))

                Box(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        if (settings.showFavorites && favorites.isNotEmpty()) {
                            itemsIndexed(favorites, key = { _, entry -> entry.key }) { index, entry ->
                                AppRow(
                                    entry = entry,
                                    index = index,
                                    settings = settings,
                                    accent = accent,
                                    appsRepo = appsRepo,
                                    notificationCount = if (settings.showNotificationDots) notifications[entry.packageName]?.size ?: 0 else 0,
                                    onClick = { openApp(entry) },
                                    onLongClick = { sheet = entry },
                                    onSwipeRight = {
                                        popup = PopupTarget(entry, folders.firstOrNull { it.id == entry.folderId })
                                    },
                                )
                            }
                            item { Spacer(Modifier.height(18.dp)) }
                        }
                        itemsIndexed(allApps, key = { _, entry -> entry.key }) { index, entry ->
                            AppRow(
                                entry = entry,
                                index = index,
                                settings = settings,
                                accent = accent,
                                appsRepo = appsRepo,
                                notificationCount = if (settings.showNotificationDots) notifications[entry.packageName]?.size ?: 0 else 0,
                                onClick = { openApp(entry) },
                                onLongClick = { sheet = entry },
                                onSwipeRight = {
                                    popup = PopupTarget(entry, folders.firstOrNull { it.id == entry.folderId })
                                },
                            )
                        }
                        item {
                            Spacer(Modifier.height(26.dp))
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { searchOpen = true }
                                        .padding(horizontal = 28.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Search, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(14.dp))
                                    Text("Search apps", color = TextSecondary, fontSize = (15 * settings.fontScale).sp, fontFamily = family)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenSettings() }
                                        .padding(horizontal = 28.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Settings, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(14.dp))
                                    Text("Cascade settings", color = TextSecondary, fontSize = (15 * settings.fontScale).sp, fontFamily = family)
                                }
                            }
                            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                        }
                    }

                    // Wave alphabet along the right edge of the app list.
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 2.dp, top = 24.dp, bottom = 64.dp)
                            .fillMaxWidth(0.16f),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        WaveAlphabet(
                            letters = letters,
                            accent = accent,
                            modifier = Modifier.align(Alignment.CenterEnd),
                            onLetterSelected = { scrollToLetter(it) },
                            onScrubEnd = {},
                            onDoubleTapAlphabet = {
                                if (settings.doubleTapToSleep) ScreenLock.lock(context)
                            },
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = settings.buttonEnabled,
                modifier = Modifier.align(Alignment.BottomEnd),
                enter = fadeIn(tween(Motion.ENTER_MS)) + slideInVertically(tween(Motion.ENTER_MS)) { it / 2 },
                exit = fadeOut(tween(Motion.EXIT_MS)) + slideOutVertically(tween(Motion.EXIT_MS)) { it / 2 },
            ) {
                FloatingAction(context, settings, appsRepo, accent)
            }
        }

        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) + slideInVertically(tween(Motion.ENTER_MS)) { -it / 12 },
            exit = fadeOut(tween(Motion.EXIT_MS)) + slideOutVertically(tween(Motion.EXIT_MS)) { -it / 16 },
        ) {
            SearchOverlay(
                apps = apps.filter { it.key !in settings.hiddenApps },
                folders = folders,
                settings = settings,
                onDismiss = { searchOpen = false },
                onPick = { entry ->
                    searchOpen = false
                    openApp(entry)
                },
            )
        }

        popup?.let { target ->
            PopupOverlay(
                target = target,
                settings = settings,
                appsRepo = appsRepo,
                appsByKey = appsByKey,
                notifications = notifications[target.entry.packageName].orEmpty(),
                onDismiss = { popup = null },
                onOpenApp = { entry ->
                    popup = null
                    appsRepo.launch(entry)
                },
                onAppInfo = { popup = null; appsRepo.appInfo(target.entry) },
            )
        }

        sheet?.let { entry ->
            ActionSheet(
                entry = entry,
                settings = settings,
                appsRepo = appsRepo,
                folder = folders.firstOrNull { it.id == entry.folderId },
                settingsRepo = settingsRepo,
                onDismiss = { sheet = null },
                onOpen = { sheet = null; openApp(entry) },
                onEditPopup = {
                    popup = PopupTarget(entry, folders.firstOrNull { it.id == entry.folderId })
                    sheet = null
                },
            )
        }

        showFolderSheet?.let { folder ->
            val folderEntry = AppEntry("folder:${folder.id}", folder.name, "", null, folder.id)
            ActionSheet(
                entry = folderEntry,
                settings = settings,
                appsRepo = appsRepo,
                folder = folder,
                settingsRepo = settingsRepo,
                onDismiss = { showFolderSheet = null },
                onOpen = {
                    showFolderSheet = null
                    popup = PopupTarget(folderEntry, folder)
                },
                onEditPopup = {
                    showFolderSheet = null
                    popup = PopupTarget(folderEntry, folder)
                },
            )
        }
    }
}

@Composable
private fun WallpaperBackground(settings: LauncherSettings) {
    val theme = remember(settings.themeName) { themeByName(settings.themeName) }
    if (settings.wallpaper == "none") return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(theme.wallpaperFrom), Color(theme.wallpaperTo))))
    )
    // A soft light source in the top right, like light bleeding into the room.
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(settings.accent).copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.12f),
                radius = size.width * 0.9f,
            ),
            radius = size.width * 0.9f,
            center = Offset(size.width * 0.85f, size.height * 0.12f),
        )
    }
    // Keeps the clock and the top rows readable on bright themes.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.42f)
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.30f), Color.Black.copy(alpha = 0.06f), Color.Transparent)
                )
            )
    )
}

@Composable
private fun AppRow(
    entry: AppEntry,
    index: Int,
    settings: LauncherSettings,
    accent: Color,
    appsRepo: AppsRepository,
    notificationCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeRight: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val family = fontFor(settings.fontFamily)
    val density = LocalDensity.current
    val drawable = remember(entry.key, settings.iconPack) {
        if (entry.isFolder) null else appsRepo.icon(entry)
    }
    val interaction = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val pressScale = rememberPressScale(interaction, pressedScale = 0.97f)
    val dragX = remember(entry.key) { Animatable(0f) }
    val appear = remember(entry.key) { Animatable(0f) }
    val maxDrag = with(density) { 110.dp.toPx() }

    LaunchedEffect(entry.key) {
        if (index < Motion.STAGGER_MAX) delay(index * Motion.STAGGER_MS.toLong())
        appear.animateTo(1f, tween(durationMillis = Motion.ENTER_MS, easing = FastOutSlowInEasing))
    }

    val rise = with(density) { 16.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = appear.value
                translationX = dragX.value
                translationY = (1f - p) * rise
                alpha = p
                scaleX = pressScale * (0.985f + 0.015f * p)
                scaleY = pressScale * (0.985f + 0.015f * p)
            }
            .pointerInput(entry.key) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragX.value > maxDrag * 0.6f) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch { dragX.snapTo(0f) }
                            onSwipeRight()
                        } else {
                            scope.launch { dragX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)) }
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragX.animateTo(0f, Motion.snappy) }
                    },
                    onHorizontalDrag = { change, amount ->
                        if (amount > 0f || dragX.value > 0f) {
                            scope.launch { dragX.snapTo((dragX.value + amount).coerceIn(0f, maxDrag * 1.2f)) }
                            change.consume()
                        }
                    },
                )
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = indication,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp)
            .height((settings.iconSize + 16).dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (entry.isFolder) {
                FolderIcon(accent = accent, settings = settings, appsRepo = appsRepo, folderId = entry.folderId!!, settingsFolders = settings.folders)
            } else {
                AppIcon(
                    entry = entry,
                    drawable = drawable,
                    label = entry.label,
                    size = settings.iconSize.dp,
                    pack = settings.iconPack,
                    tintMode = settings.iconTint,
                    shape = settings.iconShape,
                    accent = accent,
                )
            }
            Spacer(Modifier.width(18.dp))
            Text(
                entry.label,
                color = TextPrimary,
                fontSize = (16.5f * settings.fontScale).sp,
                fontFamily = family,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.1).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = Shadow(color = Color(0x88000000), offset = Offset(0f, 1f), blurRadius = 10f)),
                modifier = Modifier.weight(1f, fill = false),
            )
            if (notificationCount > 0) {
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.9f))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        if (notificationCount > 99) "99+" else notificationCount.toString(),
                        color = Color.Black.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderIcon(
    accent: Color,
    settings: LauncherSettings,
    appsRepo: AppsRepository,
    folderId: String,
    settingsFolders: List<Folder>,
) {
    val folder = settingsFolders.firstOrNull { it.id == folderId }
    val size = settings.iconSize.dp
    val members = folder?.apps?.take(4)?.mapNotNull { appsRepo.allAppsIncludingHidden().firstOrNull { a -> a.key == it } }
        .orEmpty()
    Box(
        modifier = Modifier
            .size(size)
            .clip(shapeFor(settings.iconShape))
            .background(Color.White.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        if (members.isEmpty()) {
            Text("◦", color = accent, fontSize = 20.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                members.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        rowItems.forEach { m ->
                            val d = remember(m.key, settings.iconPack) { appsRepo.icon(m) }
                            AppIcon(
                                entry = m,
                                drawable = d,
                                label = m.label,
                                size = size / 2.4f,
                                pack = settings.iconPack,
                                tintMode = settings.iconTint,
                                shape = "rounded",
                                accent = accent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingAction(
    context: Context,
    settings: LauncherSettings,
    appsRepo: AppsRepository,
    accent: Color,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val all = appsRepo.apps.collectAsState().value
    val target = remember(settings.buttonAction, all) { all.firstOrNull { it.key == settings.buttonAction } }
    val dragY = remember { Animatable(0f) }
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, pressedScale = 0.9f)

    Box(
        modifier = Modifier
            .padding(end = 22.dp, bottom = 34.dp)
            .size(56.dp)
            .graphicsLayer {
                translationY = dragY.value
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .pointerInput(settings.buttonAction) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        val secondary = dragY.value < -40f
                        scope.launch { dragY.animateTo(0f, Motion.snappy) }
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        buttonAction(context, settings, appsRepo, secondary)
                    },
                    onDragCancel = { scope.launch { dragY.animateTo(0f, Motion.snappy) } },
                    onVerticalDrag = { change, amount ->
                        scope.launch { dragY.snapTo((dragY.value + amount).coerceIn(-70f, 0f)) }
                        change.consume()
                    },
                )
            }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
            ) { buttonAction(context, settings, appsRepo, secondary = false) }
            .padding(9.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (target != null) {
            val d = remember(target.key, settings.iconPack) { appsRepo.icon(target) }
            AppIcon(
                entry = target,
                drawable = d,
                label = target.label,
                size = 36.dp,
                pack = settings.iconPack,
                tintMode = settings.iconTint,
                shape = "circle",
                accent = accent,
            )
        } else {
            Text("✦", color = TextPrimary, fontSize = 20.sp)
        }
    }
}

private fun buttonAction(context: Context, settings: LauncherSettings, appsRepo: AppsRepository, secondary: Boolean) {
    val key = settings.buttonAction
    if (key.isBlank()) return
    val entry = appsRepo.apps.value.firstOrNull { it.key == key } ?: return
    if (secondary) {
        runCatching {
            context.packageManager.getLaunchIntentForPackage(entry.packageName)?.let { context.startActivity(it) }
        }
    } else {
        appsRepo.launch(entry)
    }
}
