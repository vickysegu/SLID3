package com.vickysegu.slid3

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.vickysegu.slid3.audio.Slid3SfxEngine
import com.vickysegu.slid3.data.*
import com.vickysegu.slid3.model.*
import com.vickysegu.slid3.service.Slid3NotificationListenerService
import com.vickysegu.slid3.ui.components.Slid3StripedBackdrop
import com.vickysegu.slid3.ui.components.Slid3VectorWallpaper
import com.vickysegu.slid3.ui.screens.AllAppsScreen
import com.vickysegu.slid3.ui.screens.HomeScreen
import com.vickysegu.slid3.ui.screens.NotifHubScreen
import com.vickysegu.slid3.ui.screens.SettingsScreen
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import com.vickysegu.slid3.ui.theme.Slid3LauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private lateinit var prefs: LauncherPreferences
    private lateinit var iconPackMgr: IconPackManager
    private lateinit var appRepo: AppRepository
    private lateinit var mediaMgr: MediaControlManager
    private lateinit var sfx: Slid3SfxEngine

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost
    private val hostId = 31337

    private val appsFlow = MutableStateFlow<List<AppEntry>>(emptyList())
    private val iconCacheFlow = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    private val iconPacksFlow = MutableStateFlow<List<IconPackInfo>>(emptyList())
    private val weatherFlow = MutableStateFlow(WeatherInfo())
    private val mediaFlow = MutableStateFlow(MediaTrackState())
    private val batteryFlow = MutableStateFlow(100)
    private val notifPermFlow = MutableStateFlow(false)
    private val customWidgetViewFlow = MutableStateFlow<AppWidgetHostView?>(null)
    private val wallpaperBmpFlow = MutableStateFlow<ImageBitmap?>(null)
    private val showWidget4x1PickerFlow = MutableStateFlow(false)

    private var pendingBindWidgetId: Int = -1
    private var pendingBindInfo: AppWidgetProviderInfo? = null

    private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            lifecycleScope.launch {
                val cur = prefs.stateFlow.first()
                prefs.save(cur.copy(wallpaperUri = uri.toString(), vectorWallpaper = ""))
                loadWallpaperBitmap(uri.toString())
            }
        }
    }

    private val widgetBindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val id = pendingBindWidgetId
        val info = pendingBindInfo
        if (res.resultCode == RESULT_OK && id >= 0 && info != null) {
            completeWidgetBinding(id, info)
        } else if (id >= 0) {
            appWidgetHost.deleteAppWidgetId(id)
        }
        pendingBindWidgetId = -1
        pendingBindInfo = null
    }

    private val widgetConfigLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val id = pendingBindWidgetId
        if (res.resultCode == RESULT_OK && id >= 0) {
            mountCustomWidget(id)
        } else if (id >= 0) {
            appWidgetHost.deleteAppWidgetId(id)
        }
        pendingBindWidgetId = -1
        pendingBindInfo = null
    }

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshAppsAndIcons()
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            if (level >= 0 && scale > 0) {
                batteryFlow.value = (level * 100) / scale
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = LauncherPreferences(this)
        iconPackMgr = IconPackManager(this)
        appRepo = AppRepository(this, iconPackMgr)
        mediaMgr = MediaControlManager(this)
        sfx = Slid3SfxEngine(this)

        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, hostId)
        appWidgetHost.startListening()

        registerReceivers()
        refreshAppsAndIcons()

        lifecycleScope.launch {
            val initial = prefs.stateFlow.first()
            if (initial.customWidgetId >= 0) {
                mountCustomWidget(initial.customWidgetId, saveToPrefs = false)
            }
            if (initial.wallpaperUri.isNotBlank()) {
                loadWallpaperBitmap(initial.wallpaperUri)
            }
            refreshWeather(initial.weatherCity)
        }

        setContent {
            val state by prefs.stateFlow.collectAsStateWithLifecycle(initialValue = LauncherStateData())
            val allApps by appsFlow.collectAsStateWithLifecycle()
            val iconCache by iconCacheFlow.collectAsStateWithLifecycle()
            val iconPacks by iconPacksFlow.collectAsStateWithLifecycle()
            val weather by weatherFlow.collectAsStateWithLifecycle()
            val mediaState by mediaFlow.collectAsStateWithLifecycle()
            val batteryPct by batteryFlow.collectAsStateWithLifecycle()
            val notifPerm by notifPermFlow.collectAsStateWithLifecycle()
            val customWidgetView by customWidgetViewFlow.collectAsStateWithLifecycle()
            val wallpaperBmp by wallpaperBmpFlow.collectAsStateWithLifecycle()
            val show4x1Picker by showWidget4x1PickerFlow.collectAsStateWithLifecycle()

            val notifications by Slid3NotificationListenerService.notifications.collectAsStateWithLifecycle()

            var currentScreen by remember { mutableStateOf(LauncherScreen.HOME) }
            var showSettings by remember { mutableStateOf(false) }
            var focusSearch by remember { mutableStateOf(false) }
            var contextApp by remember { mutableStateOf<AppEntry?>(null) }
            var hubPeekProgress by remember { mutableFloatStateOf(0f) }

            // Poll active media session smoothly every 1.5s
            LaunchedEffect(Unit) {
                while (true) {
                    mediaFlow.value = mediaMgr.readCurrentTrack()
                    delay(1500L)
                }
            }

            // Undo dismiss toast state for Notif Hub
            var dismissedUndoItem by remember { mutableStateOf<NotifItem?>(null) }
            var locallyHiddenNotifKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

            LaunchedEffect(dismissedUndoItem) {
                if (dismissedUndoItem != null) {
                    delay(4000L)
                    val target = dismissedUndoItem
                    if (target != null) {
                        Slid3NotificationListenerService.dismiss(target.key)
                        dismissedUndoItem = null
                    }
                }
            }

            // Refresh icon cache whenever selected icon pack or app list changes
            LaunchedEffect(state.iconPackPackage, allApps) {
                if (allApps.isNotEmpty()) {
                    loadIconsForApps(allApps, state.iconPackPackage)
                }
            }

            // Auto-populate initial favorites once if empty
            LaunchedEffect(allApps, state.favorites) {
                if (allApps.isNotEmpty() && state.favorites.isEmpty()) {
                    val starter = allApps.take(7).map { it.packageName }
                    prefs.save(state.copy(favorites = starter))
                }
            }

            val visibleNotifications = remember(notifications, locallyHiddenNotifKeys) {
                notifications.filter { it.key !in locallyHiddenNotifKeys }
            }

            val notifCounts = remember(visibleNotifications) {
                visibleNotifications.groupingBy { it.packageName }.eachCount()
            }

            val favoriteApps = remember(allApps, state.favorites, state.hiddenApps) {
                val byPkg = allApps.filter { it.packageName !in state.hiddenApps }.associateBy { it.packageName }
                state.favorites.mapNotNull { byPkg[it] }
            }

            BackHandler(enabled = showSettings || currentScreen != LauncherScreen.HOME) {
                when {
                    showSettings -> showSettings = false
                    currentScreen != LauncherScreen.HOME -> currentScreen = LauncherScreen.HOME
                }
            }

            Slid3LauncherTheme(state = state) {
                val pal = LocalSlid3Palette.current
                val density = LocalDensity.current

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentScreen, showSettings) {
                            if (showSettings) return@pointerInput
                            val slopPx = with(density) { 12.dp.toPx() }
                            val appsCommitPx = with(density) { 64.dp.toPx() }
                            val hubPeekStartPx = with(density) { 42.dp.toPx() }
                            val hubCommitPx = with(density) { 115.dp.toPx() }

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var totalX = 0f
                                var totalY = 0f
                                var axisLockedHorizontal = false
                                var axisLockedVertical = false

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break

                                    val dx = change.position.x - change.previousPosition.x
                                    val dy = change.position.y - change.previousPosition.y
                                    totalX += dx
                                    totalY += dy

                                    if (!axisLockedHorizontal && !axisLockedVertical) {
                                        if (abs(totalX) > slopPx || abs(totalY) > slopPx) {
                                            if (abs(totalX) > abs(totalY) * 1.15f) {
                                                axisLockedHorizontal = true
                                            } else {
                                                axisLockedVertical = true
                                            }
                                        }
                                    }

                                    if (axisLockedHorizontal && currentScreen == LauncherScreen.HOME && totalX > hubPeekStartPx) {
                                        hubPeekProgress = ((totalX - hubPeekStartPx) / (hubCommitPx - hubPeekStartPx)).coerceIn(0f, 1f)
                                    }
                                }

                                if (axisLockedHorizontal) {
                                    when (currentScreen) {
                                        LauncherScreen.HOME -> {
                                            if (totalX <= -appsCommitPx) {
                                                sfx.tick(state.soundOn)
                                                currentScreen = LauncherScreen.ALL_APPS
                                            } else if (totalX >= hubCommitPx) {
                                                sfx.tick(state.soundOn)
                                                currentScreen = LauncherScreen.NOTIF_HUB
                                            }
                                        }
                                        LauncherScreen.ALL_APPS -> {
                                            if (totalX >= appsCommitPx) {
                                                sfx.back(state.soundOn)
                                                currentScreen = LauncherScreen.HOME
                                            }
                                        }
                                        LauncherScreen.NOTIF_HUB -> {
                                            if (totalX <= -appsCommitPx) {
                                                sfx.back(state.soundOn)
                                                currentScreen = LauncherScreen.HOME
                                            }
                                        }
                                    }
                                }
                                hubPeekProgress = 0f
                            }
                        }
                ) {
                    // 1. Base Backdrop (3dp BRC Stripes / Frosted / Duotone / AMOLED)
                    Slid3StripedBackdrop(bgMode = state.bgMode)

                    // 2. Built-in HTML Vector Wallpaper OR Gallery Photo Wallpaper
                    if (state.vectorWallpaper.isNotBlank()) {
                        Slid3VectorWallpaper(
                            kind = state.vectorWallpaper,
                            wallMode = state.wallpaperMode,
                            dimAlpha = state.wallpaperDim
                        )
                    } else if (wallpaperBmp != null) {
                        Image(
                            bitmap = wallpaperBmp!!,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = if (state.wallpaperMode == WallpaperMode.DUOTONE) {
                                ColorFilter.tint(pal.cobalt.copy(alpha = 0.55f), BlendMode.Color)
                            } else null,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(pal.navyDeep.copy(alpha = state.wallpaperDim.coerceIn(0f, 0.85f)))
                            if (state.wallpaperMode == WallpaperMode.GRID) {
                                val step = 20.dp.toPx()
                                val gColor = Color.White.copy(alpha = 0.08f)
                                var gx = 0f
                                while (gx < size.width) { drawLine(gColor, Offset(gx, 0f), Offset(gx, size.height), 1.dp.toPx()); gx += step }
                                var gy = 0f
                                while (gy < size.height) { drawLine(gColor, Offset(0f, gy), Offset(size.width, gy), 1.dp.toPx()); gy += step }
                            }
                        }
                    }

                    // 3. Main Animated Screen Switcher (HOME / ALL_APPS / NOTIF_HUB)
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            val toRight = targetState == LauncherScreen.ALL_APPS ||
                                (initialState == LauncherScreen.NOTIF_HUB && targetState == LauncherScreen.HOME)
                            if (toRight) {
                                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                            } else {
                                (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                            }
                        },
                        label = "screenSwitch"
                    ) { screen ->
                        when (screen) {
                            LauncherScreen.HOME -> HomeScreen(
                                state = state,
                                favoriteApps = favoriteApps,
                                iconCache = iconCache,
                                notifCounts = notifCounts,
                                notifications = visibleNotifications,
                                notifPermissionGranted = notifPerm,
                                mediaState = mediaState,
                                weather = weather,
                                batteryPct = batteryPct,
                                customWidgetView = customWidgetView,
                                onLaunchApp = { app -> launchAppAndRecord(app, state) },
                                onAppLongPress = { app -> contextApp = app },
                                onOpenAllApps = {
                                    sfx.tick(state.soundOn)
                                    currentScreen = LauncherScreen.ALL_APPS
                                },
                                onOpenNotifHub = {
                                    sfx.tick(state.soundOn)
                                    currentScreen = LauncherScreen.NOTIF_HUB
                                },
                                onOpenSettings = {
                                    sfx.confirm(state.soundOn)
                                    showSettings = true
                                },
                                onOpenSearch = {
                                    sfx.tick(state.soundOn)
                                    focusSearch = true
                                    currentScreen = LauncherScreen.ALL_APPS
                                },
                                onOpenNotifPermission = { openNotifAccessSettings() },
                                onStageIndexChange = { newIdx ->
                                    sfx.tick(state.soundOn)
                                    lifecycleScope.launch { prefs.save(state.copy(stageWidgetIndex = newIdx)) }
                                },
                                onMediaPrev = {
                                    mediaMgr.prevTrack()
                                    mediaFlow.value = mediaMgr.readCurrentTrack()
                                },
                                onMediaPlayPause = {
                                    mediaMgr.togglePlayPause()
                                    mediaFlow.value = mediaMgr.readCurrentTrack()
                                },
                                onMediaNext = {
                                    mediaMgr.nextTrack()
                                    mediaFlow.value = mediaMgr.readCurrentTrack()
                                },
                                onOpenMusicApp = { openActiveMediaApp(mediaState.packageName) },
                                onSaveQuickNote = { note ->
                                    lifecycleScope.launch { prefs.save(state.copy(quickNote = note)) }
                                },
                                onSaveWeatherCity = { city ->
                                    lifecycleScope.launch {
                                        prefs.save(state.copy(weatherCity = city))
                                        refreshWeather(city)
                                    }
                                },
                                onSaveTimerDefault = { sec ->
                                    lifecycleScope.launch { prefs.save(state.copy(timerDefaultSec = sec)) }
                                },
                                onPickCustomWidget = { showWidget4x1PickerFlow.value = true },
                                onPullControlCenter = { expandSystemStatusBar() }
                            )

                            LauncherScreen.ALL_APPS -> AllAppsScreen(
                                state = state,
                                allApps = allApps,
                                iconCache = iconCache,
                                notifCounts = notifCounts,
                                initialFocusSearch = focusSearch,
                                onSearchFocusConsumed = { focusSearch = false },
                                onLaunchApp = { app -> launchAppAndRecord(app, state) },
                                onAppLongPress = { app -> contextApp = app },
                                onToggleFavorite = { pkg ->
                                    sfx.confirm(state.soundOn)
                                    val nextFavs = if (pkg in state.favorites) state.favorites - pkg else state.favorites + pkg
                                    lifecycleScope.launch { prefs.save(state.copy(favorites = nextFavs)) }
                                },
                                onModeChange = { mode ->
                                    sfx.tick(state.soundOn)
                                    lifecycleScope.launch { prefs.save(state.copy(allAppsMode = mode)) }
                                },
                                onToggleRecentCollapsed = {
                                    lifecycleScope.launch { prefs.save(state.copy(recentCollapsed = !state.recentCollapsed)) }
                                },
                                onBackHome = {
                                    sfx.back(state.soundOn)
                                    currentScreen = LauncherScreen.HOME
                                }
                            )

                            LauncherScreen.NOTIF_HUB -> NotifHubScreen(
                                state = state,
                                notifications = visibleNotifications,
                                permissionGranted = notifPerm,
                                onOpenNotif = { item -> openNotification(item) },
                                onDismissNotif = { item ->
                                    locallyHiddenNotifKeys = locallyHiddenNotifKeys + item.key
                                    dismissedUndoItem = item
                                },
                                onClearAll = {
                                    Slid3NotificationListenerService.clearAll()
                                    locallyHiddenNotifKeys = emptySet()
                                    dismissedUndoItem = null
                                },
                                onQuickReply = { item, reply ->
                                    val ok = Slid3NotificationListenerService.sendQuickReply(item, reply)
                                    if (ok) {
                                        Toast.makeText(this@MainActivity, "Balasan terkirim.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onTogglePinApp = { pkg ->
                                    val next = if (pkg in state.pinnedNotifApps) state.pinnedNotifApps - pkg else state.pinnedNotifApps + pkg
                                    lifecycleScope.launch { prefs.save(state.copy(pinnedNotifApps = next)) }
                                },
                                onToggleMuteApp = { pkg ->
                                    val next = if (pkg in state.mutedNotifApps) state.mutedNotifApps - pkg else state.mutedNotifApps + pkg
                                    lifecycleScope.launch { prefs.save(state.copy(mutedNotifApps = next)) }
                                },
                                onRequestPermission = { openNotifAccessSettings() },
                                onBackHome = {
                                    sfx.back(state.soundOn)
                                    currentScreen = LauncherScreen.HOME
                                }
                            )
                        }
                    }

                    // 4. Hub Peek Overlay when dragging right between 42dp..115dp on Home
                    if (hubPeekProgress > 0.05f && currentScreen == LauncherScreen.HOME) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 10.dp)
                                .width(220.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(pal.navyDeep.copy(alpha = 0.94f))
                                .border(2.dp, pal.orange, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = "NOTIF PEEK (${visibleNotifications.size})",
                                    color = pal.accent2,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                if (visibleNotifications.isEmpty()) {
                                    Text("Kotak masuk bersih.", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                                } else {
                                    visibleNotifications.take(3).forEach { n ->
                                        Text(
                                            text = "${n.appName}: ${n.sender}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Undo Dismiss Toast in Notif Hub
                    AnimatedVisibility(
                        visible = dismissedUndoItem != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 68.dp, start = 16.dp, end = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(pal.navyDeep)
                                .border(1.5.dp, pal.accent2, RoundedCornerShape(8.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Notifikasi dihapus",
                                color = Color.White,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "URUNGKAN",
                                color = pal.orange,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    val restored = dismissedUndoItem
                                    if (restored != null) {
                                        locallyHiddenNotifKeys = locallyHiddenNotifKeys - restored.key
                                    }
                                    dismissedUndoItem = null
                                }
                            )
                        }
                    }

                    // 6. Settings Studio Overlay
                    AnimatedVisibility(
                        visible = showSettings,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        SettingsScreen(
                            state = state,
                            installedIconPacks = iconPacks,
                            onUpdateState = { next -> lifecycleScope.launch { prefs.save(next) } },
                            onPickWallpaper = { wallpaperPicker.launch(arrayOf("image/*")) },
                            onClearWallpaper = {
                                wallpaperBmpFlow.value = null
                                lifecycleScope.launch { prefs.save(state.copy(wallpaperUri = "", vectorWallpaper = "")) }
                            },
                            onPickCustomWidget = { showWidget4x1PickerFlow.value = true },
                            onRemoveCustomWidget = { removeCustomWidget(state) },
                            onOpenDefaultLauncherSettings = {
                                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                            },
                            onOpenNotifSettings = { openNotifAccessSettings() },
                            onExportJson = {
                                val json = prefs.exportToJson(state)
                                val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("SLID3 Theme", json))
                                Toast.makeText(this@MainActivity, "Backup JSON tema disalin ke clipboard.", Toast.LENGTH_SHORT).show()
                            },
                            onResetDefault = {
                                removeCustomWidget(state)
                                wallpaperBmpFlow.value = null
                                lifecycleScope.launch { prefs.save(LauncherStateData(favorites = state.favorites)) }
                            },
                            onOpenPortfolio = {
                                runCatching {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vickysegu.github.io")))
                                }
                            },
                            onClose = { showSettings = false }
                        )
                    }

                    // 7. In-App 4x1 Custom Widget Picker Modal (strictly 1-row 4x1 widgets)
                    if (show4x1Picker) {
                        Widget4x1PickerDialog(
                            providers = get4x1WidgetProviders(),
                            onSelect = { info ->
                                showWidget4x1PickerFlow.value = false
                                bind4x1Widget(info)
                            },
                            onDismiss = { showWidget4x1PickerFlow.value = false }
                        )
                    }

                    // 8. App Long-Press Context Dialog
                    if (contextApp != null) {
                        val target = contextApp!!
                        val isFav = target.packageName in state.favorites
                        AppContextDialog(
                            app = target,
                            isFavorite = isFav,
                            categories = state.customCategories,
                            onLaunch = {
                                contextApp = null
                                launchAppAndRecord(target, state)
                            },
                            onToggleFav = {
                                val next = if (isFav) state.favorites - target.packageName else state.favorites + target.packageName
                                lifecycleScope.launch { prefs.save(state.copy(favorites = next)) }
                                contextApp = null
                            },
                            onAssignCategory = { cat ->
                                val nextMap = state.categoryOverrides.toMutableMap().apply { put(target.packageName, cat) }
                                lifecycleScope.launch { prefs.save(state.copy(categoryOverrides = nextMap)) }
                                contextApp = null
                            },
                            onHide = {
                                lifecycleScope.launch {
                                    prefs.save(
                                        state.copy(
                                            hiddenApps = state.hiddenApps + target.packageName,
                                            favorites = state.favorites - target.packageName
                                        )
                                    )
                                }
                                contextApp = null
                            },
                            onAppInfo = {
                                contextApp = null
                                runCatching {
                                    startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", target.packageName, null)
                                        }
                                    )
                                }
                            },
                            onDismiss = { contextApp = null }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        notifPermFlow.value = isNotificationServiceEnabled()
        mediaFlow.value = mediaMgr.readCurrentTrack()
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(pkgReceiver) }
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching { appWidgetHost.stopListening() }
        sfx.release()
    }

    private fun registerReceivers() {
        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, pkgReceiver, pkgFilter, ContextCompat.RECEIVER_EXPORTED)
        ContextCompat.registerReceiver(this, batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun refreshAppsAndIcons() {
        lifecycleScope.launch(Dispatchers.IO) {
            val cur = prefs.stateFlow.first()
            val apps = appRepo.loadInstalledApps(cur.categoryOverrides)
            val packs = iconPackMgr.discoverInstalledPacks()
            appsFlow.value = apps
            iconPacksFlow.value = packs
        }
    }

    private fun loadIconsForApps(apps: List<AppEntry>, packPkg: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            appRepo.clearIconCacheIfPackChanged(packPkg)
            val map = LinkedHashMap<String, ImageBitmap>(apps.size)
            for (app in apps) {
                val bmp = appRepo.loadAppIcon(app)
                if (bmp != null) map[app.packageName] = bmp
            }
            iconCacheFlow.value = map
        }
    }

    private fun refreshWeather(city: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            weatherFlow.value = WeatherRepository.fetchWeatherForCity(city)
        }
    }

    private fun loadWallpaperBitmap(uriStr: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val bmp = runCatching {
                contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
            wallpaperBmpFlow.value = bmp
        }
    }

    private fun launchAppAndRecord(app: AppEntry, state: LauncherStateData) {
        sfx.confirm(state.soundOn)
        val launched = runCatching {
            val intent = packageManager.getLaunchIntentForPackage(app.packageName) ?: return@runCatching false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) {
            val updatedRecents = (listOf(app.packageName) + state.recentApps.filter { it != app.packageName }).take(8)
            lifecycleScope.launch { prefs.save(state.copy(recentApps = updatedRecents)) }
        }
    }

    private fun openActiveMediaApp(pkg: String) {
        if (pkg.isNotBlank()) {
            val intent = packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                startActivity(intent)
                return
            }
        }
        runCatching {
            startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))
        }
    }

    /**
     * Filter installed Android AppWidgets strictly to 4x1 (1-row height) widgets.
     */
    private fun get4x1WidgetProviders(): List<AppWidgetProviderInfo> {
        return appWidgetManager.installedProviders
            .filter { info ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val cellH = info.targetCellHeight
                    (cellH == 1) || (cellH == 0 && info.minHeight <= 115)
                } else {
                    info.minHeight <= 115
                }
            }
            .sortedBy { it.loadLabel(packageManager).lowercase() }
    }

    private fun bind4x1Widget(info: AppWidgetProviderInfo) {
        val newId = appWidgetHost.allocateAppWidgetId()
        val allowed = appWidgetManager.bindAppWidgetIdIfAllowed(newId, info.provider)
        if (allowed) {
            completeWidgetBinding(newId, info)
        } else {
            pendingBindWidgetId = newId
            pendingBindInfo = info
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            }
            widgetBindLauncher.launch(bindIntent)
        }
    }

    private fun completeWidgetBinding(widgetId: Int, info: AppWidgetProviderInfo) {
        if (info.configure != null) {
            pendingBindWidgetId = widgetId
            pendingBindInfo = info
            val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            runCatching { widgetConfigLauncher.launch(cfgIntent) }
                .onFailure { mountCustomWidget(widgetId) }
        } else {
            mountCustomWidget(widgetId)
        }
    }

    private fun mountCustomWidget(widgetId: Int, saveToPrefs: Boolean = true) {
        val info = appWidgetManager.getAppWidgetInfo(widgetId) ?: return
        val hostView = appWidgetHost.createView(applicationContext, widgetId, info)
        hostView.setAppWidget(widgetId, info)
        customWidgetViewFlow.value = hostView
        if (saveToPrefs) {
            lifecycleScope.launch {
                val cur = prefs.stateFlow.first()
                if (cur.customWidgetId >= 0 && cur.customWidgetId != widgetId) {
                    runCatching { appWidgetHost.deleteAppWidgetId(cur.customWidgetId) }
                }
                prefs.save(cur.copy(customWidgetId = widgetId))
            }
        }
    }

    private fun removeCustomWidget(state: LauncherStateData) {
        if (state.customWidgetId >= 0) {
            runCatching { appWidgetHost.deleteAppWidgetId(state.customWidgetId) }
        }
        customWidgetViewFlow.value = null
        lifecycleScope.launch { prefs.save(state.copy(customWidgetId = -1)) }
    }

    private fun openNotification(item: NotifItem) {
        val pi = item.contentIntent
        if (pi != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    pi.send(this, 0, null, null, null, null, opts.toBundle())
                } else {
                    pi.send()
                }
            }.onFailure {
                packageManager.getLaunchIntentForPackage(item.packageName)?.let { startActivity(it) }
            }
        } else {
            packageManager.getLaunchIntentForPackage(item.packageName)?.let { startActivity(it) }
        }
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(this, Slid3NotificationListenerService::class.java).flattenToString()
        return flat.contains(me) || flat.contains(packageName)
    }

    private fun openNotifAccessSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    private fun expandSystemStatusBar() {
        runCatching {
            val service = getSystemService("statusbar") ?: return
            val clazz = Class.forName("android.app.StatusBarManager")
            val method = clazz.getMethod("expandNotificationsPanel")
            method.invoke(service)
        }
    }

    @Composable
    private fun Widget4x1PickerDialog(
        providers: List<AppWidgetProviderInfo>,
        onSelect: (AppWidgetProviderInfo) -> Unit,
        onDismiss: () -> Unit
    ) {
        val pal = LocalSlid3Palette.current
        Dialog(onDismissRequest = onDismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.navyDeep)
                    .border(2.dp, pal.accent2, RoundedCornerShape(10.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "PILIH WIDGET 4x1 (${providers.size})",
                        color = pal.accent2,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.sp
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp).clickable(onClick = onDismiss)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Hanya menampilkan widget 1 baris (4x1) agar pas dengan Hero Stage SLID3.",
                    color = Color.White.copy(alpha = 0.70f),
                    fontSize = 10.5.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (providers.isEmpty()) {
                    Text(
                        text = "Tidak ada widget 4x1 yang ditemukan di perangkat ini.",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(providers, key = { it.provider.flattenToShortString() }) { info ->
                            val label = remember(info) { info.loadLabel(packageManager) ?: info.provider.shortClassName }
                            val appName = remember(info) {
                                runCatching {
                                    val ai = packageManager.getApplicationInfo(info.provider.packageName, 0)
                                    packageManager.getApplicationLabel(ai).toString()
                                }.getOrDefault(info.provider.packageName)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(pal.cobalt.copy(alpha = 0.65f))
                                    .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
                                    .clickable { onSelect(info) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = appName,
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "4x1",
                                    color = pal.navyDeep,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pal.accent2)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AppContextDialog(
        app: AppEntry,
        isFavorite: Boolean,
        categories: List<String>,
        onLaunch: () -> Unit,
        onToggleFav: () -> Unit,
        onAssignCategory: (String) -> Unit,
        onHide: () -> Unit,
        onAppInfo: () -> Unit,
        onDismiss: () -> Unit
    ) {
        val pal = LocalSlid3Palette.current
        Dialog(onDismissRequest = onDismiss) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.navyDeep)
                    .border(2.dp, pal.accent2, RoundedCornerShape(10.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = app.label.uppercase(),
                    color = pal.accent2,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 15.sp
                )
                ContextActionItem(Icons.Rounded.OpenInNew, "BUKA APLIKASI", onLaunch)
                ContextActionItem(
                    if (isFavorite) Icons.Rounded.StarBorder else Icons.Rounded.Star,
                    if (isFavorite) "HAPUS DARI FAVORIT HOME" else "SEMATKAN KE FAVORIT HOME",
                    onToggleFav
                )
                ContextActionItem(Icons.Rounded.Info, "INFO APLIKASI ANDROID", onAppInfo)
                ContextActionItem(Icons.Rounded.VisibilityOff, "SEMBUNYIKAN APLIKASI", onHide)

                Text(
                    text = "PINDAH KATEGORI FOLDER:",
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    categories.take(3).forEach { cat ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(5.dp))
                                .background(pal.cobalt)
                                .clickable { onAssignCategory(cat) }
                                .padding(vertical = 6.dp)
                        ) {
                            Text(cat.take(8), color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ContextActionItem(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        label: String,
        onClick: () -> Unit
    ) {
        val pal = LocalSlid3Palette.current
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(pal.navyBg)
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Icon(icon, contentDescription = null, tint = pal.accent2, modifier = Modifier.size(16.dp))
            Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}
