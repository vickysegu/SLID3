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
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.palette.graphics.Palette
import com.vickysegu.slid3.audio.Slid3SfxEngine
import com.vickysegu.slid3.data.*
import com.vickysegu.slid3.model.*
import com.vickysegu.slid3.service.Slid3AccessibilityService
import com.vickysegu.slid3.service.Slid3NotificationListenerService
import com.vickysegu.slid3.ui.components.*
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
import kotlin.math.roundToInt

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
    private val defaultHomeFlow = MutableStateFlow(true)
    private val accessibilityFlow = MutableStateFlow(false)
    private val customWidgetViewFlow = MutableStateFlow<AppWidgetHostView?>(null)
    private val wallpaperBmpFlow = MutableStateFlow<ImageBitmap?>(null)
    private val wallpaperAndroidBmpFlow = MutableStateFlow<Bitmap?>(null)
    private val showWidget4x1PickerFlow = MutableStateFlow(false)
    private val widget4x1ProvidersFlow = MutableStateFlow<List<AppWidgetProviderInfo>>(emptyList())
    private val homeSignalFlow = MutableStateFlow(0L)
    private val hintFlow = MutableStateFlow<Slid3HintMessage?>(null)
    private val launchFlashFlow = MutableStateFlow(0L)

    private var pendingBindWidgetId: Int = -1
    private var pendingBindInfo: AppWidgetProviderInfo? = null
    private var pendingCustomIconPkg: String? = null

    private fun showHint(tag: String, text: String, tone: String = "ok") {
        val id = System.nanoTime()
        val dur = (1100L + text.length * 42L).coerceIn(1700L, 3400L)
        hintFlow.value = Slid3HintMessage(id = id, tag = tag, text = text, tone = tone, durationMs = dur)
        lifecycleScope.launch {
            delay(dur)
            if (hintFlow.value?.id == id) hintFlow.value = null
        }
    }

    private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            lifecycleScope.launch {
                prefs.update { it.copy(wallpaperUri = uri.toString(), vectorWallpaper = "") }
                loadWallpaperBitmap(uri.toString())
                showHint("WALLPAPER", "Wallpaper galeri dipasang.", "ok")
            }
        }
    }

    private val customAppIconPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val targetPkg = pendingCustomIconPkg
        pendingCustomIconPkg = null
        if (uri != null && !targetPkg.isNullOrBlank()) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            lifecycleScope.launch {
                appRepo.evictIcon(targetPkg)
                prefs.update { cur ->
                    val nextIcons = cur.customIcons.toMutableMap().apply { put(targetPkg, uri.toString()) }
                    cur.copy(customIcons = nextIcons)
                }
                showHint("IKON KUSTOM", "Ikon aplikasi berhasil dipasang.", "ok")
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        homeSignalFlow.value = System.nanoTime()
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

        // Lifecycle-aware media polling (stops when launcher is backgrounded)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    mediaFlow.value = mediaMgr.readCurrentTrack()
                    delay(1500L)
                }
            }
        }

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
            val isDefaultHome by defaultHomeFlow.collectAsStateWithLifecycle()
            val accessibilityOn by accessibilityFlow.collectAsStateWithLifecycle()
            val customWidgetView by customWidgetViewFlow.collectAsStateWithLifecycle()
            val wallpaperBmp by wallpaperBmpFlow.collectAsStateWithLifecycle()
            val show4x1Picker by showWidget4x1PickerFlow.collectAsStateWithLifecycle()
            val widgetProviders by widget4x1ProvidersFlow.collectAsStateWithLifecycle()
            val homeSignal by homeSignalFlow.collectAsStateWithLifecycle()
            val activeHint by hintFlow.collectAsStateWithLifecycle()
            val launchFlashId by launchFlashFlow.collectAsStateWithLifecycle()

            val notifications by Slid3NotificationListenerService.notifications.collectAsStateWithLifecycle()

            var currentScreen by remember { mutableStateOf(LauncherScreen.HOME) }
            var scanWipeId by remember { mutableLongStateOf(0L) }
            var showSettings by remember { mutableStateOf(false) }
            var showManageCategories by remember { mutableStateOf(false) }
            var focusSearch by remember { mutableStateOf(false) }
            var contextApp by remember { mutableStateOf<AppEntry?>(null) }

            // Hoisted Home Dial & Timer state (persists across screen switches)
            var activeDialIdx by remember { mutableIntStateOf(0) }
            var timerRemainingSec by remember(state.timerDefaultSec) { mutableIntStateOf(state.timerDefaultSec) }
            var timerTotalSec by remember(state.timerDefaultSec) { mutableIntStateOf(state.timerDefaultSec) }
            var timerRunning by remember { mutableStateOf(false) }

            LaunchedEffect(timerRunning) {
                while (timerRunning && timerRemainingSec > 0) {
                    delay(1000L)
                    timerRemainingSec = (timerRemainingSec - 1).coerceAtLeast(0)
                    if (timerRemainingSec == 0) {
                        timerRunning = false
                        sfx.chime(state.soundOn)
                        sfx.haptic(24L)
                        showHint("TIMER SELESAI", "Waktu hitung mundur telah habis!", "accent")
                    }
                }
            }

            // Return to HOME on Android Home button press (onNewIntent)
            LaunchedEffect(homeSignal) {
                if (homeSignal > 0L) {
                    if (currentScreen != LauncherScreen.HOME) {
                        scanWipeId = System.nanoTime()
                        currentScreen = LauncherScreen.HOME
                    }
                    showSettings = false
                    showManageCategories = false
                    contextApp = null
                    showWidget4x1PickerFlow.value = false
                }
            }

            // Load 4x1 widget providers off UI thread when picker opens
            LaunchedEffect(show4x1Picker) {
                if (show4x1Picker) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        widget4x1ProvidersFlow.value = get4x1WidgetProviders()
                    }
                }
            }

            // Full-height left-edge Hub Peek Drawer state
            var hubPeekProgress by remember { mutableFloatStateOf(0f) }
            var hubPeekCommitted by remember { mutableStateOf(false) }
            var hubPeekScrubIdx by remember { mutableIntStateOf(-1) }

            var dismissedUndoItem by remember { mutableStateOf<NotifItem?>(null) }
            var locallyHiddenNotifKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

            LaunchedEffect(dismissedUndoItem?.key) {
                val target = dismissedUndoItem ?: return@LaunchedEffect
                delay(4000L)
                if (dismissedUndoItem?.key == target.key) {
                    Slid3NotificationListenerService.dismiss(target.key)
                    locallyHiddenNotifKeys = locallyHiddenNotifKeys - target.key
                    dismissedUndoItem = null
                }
            }

            LaunchedEffect(state.iconPackPackage, state.customIcons, allApps) {
                if (allApps.isNotEmpty()) {
                    loadIconsForApps(allApps, state.iconPackPackage, state.customIcons)
                }
            }

            LaunchedEffect(allApps, state.favorites) {
                if (allApps.isNotEmpty() && state.favorites.isEmpty()) {
                    val starter = allApps.take(6).map { it.packageName }
                    prefs.update { if (it.favorites.isEmpty()) it.copy(favorites = starter) else it }
                }
            }

            val visibleNotifications = remember(notifications, locallyHiddenNotifKeys, state.mutedNotifApps) {
                notifications.filter { it.key !in locallyHiddenNotifKeys && it.packageName !in state.mutedNotifApps }
            }

            val notifCounts = remember(visibleNotifications) {
                visibleNotifications.groupingBy { it.packageName }.eachCount()
            }

            val favoriteApps = remember(allApps, state.favorites, state.hiddenApps, state.categoryOverrides) {
                val byPkg = allApps
                    .filter { it.packageName !in state.hiddenApps }
                    .associateBy { it.packageName }
                state.favorites.mapNotNull { pkg ->
                    val entry = byPkg[pkg] ?: return@mapNotNull null
                    val overrideCat = state.categoryOverrides[pkg]
                    if (!overrideCat.isNullOrBlank()) entry.copy(category = overrideCat) else entry
                }
            }

            fun navigateTo(target: LauncherScreen) {
                if (currentScreen != target) {
                    scanWipeId = System.nanoTime()
                    currentScreen = target
                }
            }

            BackHandler(enabled = showManageCategories || showSettings || currentScreen != LauncherScreen.HOME) {
                when {
                    showManageCategories -> showManageCategories = false
                    showSettings -> showSettings = false
                    currentScreen != LauncherScreen.HOME -> {
                        sfx.back(state.soundOn)
                        navigateTo(LauncherScreen.HOME)
                    }
                }
            }

            Slid3LauncherTheme(state = state) {
                val pal = LocalSlid3Palette.current
                val density = LocalDensity.current

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentScreen, showSettings, showManageCategories, visibleNotifications) {
                            if (showSettings || showManageCategories) return@pointerInput
                            val slopPx = with(density) { 14.dp.toPx() }
                            val stageExcludeBottomPx = with(density) { 215.dp.toPx() }
                            val topPullEdgePx = with(density) { 64.dp.toPx() }
                            val notifHubRightEdgePx = with(density) { 48.dp.toPx() }
                            val appsCommitPx = with(density) { 58.dp.toPx() }
                            val hubPeekStartPx = with(density) { 26.dp.toPx() }
                            val hubCommitPx = with(density) { 120.dp.toPx() }
                            val cardRowHeightPx = with(density) { 64.dp.toPx() }
                            val peekListTopPx = with(density) { 96.dp.toPx() }

                            awaitEachGesture {
                                val pass = if (currentScreen == LauncherScreen.NOTIF_HUB) PointerEventPass.Main else PointerEventPass.Initial
                                val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
                                // On Home, let Hero Stage handle its own horizontal/vertical card swipe!
                                if (currentScreen == LauncherScreen.HOME && down.position.y < stageExcludeBottomPx) {
                                    return@awaitEachGesture
                                }

                                var totalX = 0f
                                var totalY = 0f
                                var axisLockedHorizontal = false
                                var axisLockedVertical = false
                                var lastScrub = -1

                                while (true) {
                                    val event = awaitPointerEvent(pass)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    if (pass == PointerEventPass.Main && change.isConsumed) break

                                    val dx = change.position.x - change.previousPosition.x
                                    val dy = change.position.y - change.previousPosition.y
                                    totalX += dx
                                    totalY += dy

                                    if (!axisLockedHorizontal && !axisLockedVertical) {
                                        if (abs(totalX) > slopPx || abs(totalY) > slopPx) {
                                            if (abs(totalX) > abs(totalY) * 1.25f) {
                                                axisLockedHorizontal = true
                                            } else {
                                                axisLockedVertical = true
                                            }
                                        }
                                    }

                                    if (axisLockedHorizontal) {
                                        change.consume()
                                        if (currentScreen == LauncherScreen.HOME && totalX > hubPeekStartPx) {
                                            val prog = ((totalX - hubPeekStartPx) / (hubCommitPx - hubPeekStartPx)).coerceIn(0f, 1f)
                                            hubPeekProgress = prog
                                            val isCommit = totalX >= hubCommitPx
                                            if (isCommit && !hubPeekCommitted) {
                                                sfx.haptic(12L)
                                            }
                                            hubPeekCommitted = isCommit
                                            // Live vertical scrub on Hub Peek notification cards when not yet full-commit
                                            if (!isCommit && visibleNotifications.isNotEmpty()) {
                                                val idx = ((change.position.y - peekListTopPx) / cardRowHeightPx).toInt()
                                                val clamped = if (idx in visibleNotifications.indices) idx else -1
                                                if (clamped != lastScrub) {
                                                    lastScrub = clamped
                                                    hubPeekScrubIdx = clamped
                                                    if (clamped >= 0) sfx.tick(state.soundOn, clamped)
                                                }
                                            } else {
                                                hubPeekScrubIdx = -1
                                            }
                                        }
                                    }
                                }

                                if (axisLockedHorizontal) {
                                    when (currentScreen) {
                                        LauncherScreen.HOME -> {
                                            if (totalX <= -appsCommitPx) {
                                                sfx.tick(state.soundOn)
                                                navigateTo(LauncherScreen.ALL_APPS)
                                            } else if (hubPeekCommitted) {
                                                sfx.tick(state.soundOn)
                                                navigateTo(LauncherScreen.NOTIF_HUB)
                                            } else if (hubPeekScrubIdx in visibleNotifications.indices) {
                                                openNotification(visibleNotifications[hubPeekScrubIdx])
                                            }
                                        }
                                        LauncherScreen.ALL_APPS -> {
                                            if (totalX >= appsCommitPx) {
                                                sfx.back(state.soundOn)
                                                navigateTo(LauncherScreen.HOME)
                                            }
                                        }
                                        LauncherScreen.NOTIF_HUB -> {
                                            if (totalX <= -appsCommitPx) {
                                                sfx.back(state.soundOn)
                                                navigateTo(LauncherScreen.HOME)
                                            }
                                        }
                                    }
                                }
                                if (axisLockedVertical && down.position.y <= topPullEdgePx && totalY > with(density) { 86.dp.toPx() }) {
                                    sfx.tick(state.soundOn)
                                    expandSystemControlCenter()
                                }
                                hubPeekProgress = 0f
                                hubPeekCommitted = false
                                hubPeekScrubIdx = -1
                            }
                        }
                ) {
                    // 1. Base Backdrop (3dp BRC Stripes / Frosted / Duotone / AMOLED)
                    Slid3StripedBackdrop(bgMode = state.bgMode)

                    // 2. Built-in Vector Wallpaper OR Gallery Photo Wallpaper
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
                                isDefaultLauncher = isDefaultHome,
                                mediaState = mediaState,
                                weather = weather,
                                batteryPct = batteryPct,
                                customWidgetView = customWidgetView,
                                activeDialIdx = activeDialIdx,
                                onActiveDialIdxChange = { idx ->
                                    activeDialIdx = idx
                                    sfx.move(state.soundOn, idx)
                                },
                                timerRemainingSec = timerRemainingSec,
                                timerTotalSec = timerTotalSec,
                                timerRunning = timerRunning,
                                onTimerToggle = {
                                    sfx.confirm(state.soundOn)
                                    if (timerRemainingSec == 0) {
                                        timerRemainingSec = state.timerDefaultSec
                                        timerTotalSec = state.timerDefaultSec
                                    }
                                    timerRunning = !timerRunning
                                },
                                onTimerAddMinute = {
                                    sfx.tick(state.soundOn)
                                    timerRemainingSec = (timerRemainingSec + 60).coerceAtMost(10800)
                                    timerTotalSec = maxOf(timerTotalSec, timerRemainingSec)
                                },
                                onTimerReset = {
                                    sfx.back(state.soundOn)
                                    timerRunning = false
                                    timerRemainingSec = state.timerDefaultSec
                                    timerTotalSec = state.timerDefaultSec
                                },
                                onLaunchApp = { app -> launchAppAndRecord(app, state) },
                                onAppLongPress = { app ->
                                    sfx.tick(state.soundOn)
                                    contextApp = app
                                },
                                onOpenAllApps = {
                                    sfx.tick(state.soundOn)
                                    navigateTo(LauncherScreen.ALL_APPS)
                                },
                                onOpenNotifHub = {
                                    sfx.tick(state.soundOn)
                                    navigateTo(LauncherScreen.NOTIF_HUB)
                                },
                                onOpenSettings = {
                                    sfx.confirm(state.soundOn)
                                    showSettings = true
                                },
                                onOpenSearch = {
                                    sfx.tick(state.soundOn)
                                    focusSearch = true
                                    navigateTo(LauncherScreen.ALL_APPS)
                                },
                                onOpenNotifPermission = { openNotifAccessSettings() },
                                onOpenHomeRoleSettings = {
                                    runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                                },
                                onStageIndexChange = { newIdx ->
                                    sfx.tick(state.soundOn, newIdx)
                                    lifecycleScope.launch { prefs.update { it.copy(stageWidgetIndex = newIdx) } }
                                },
                                onMediaPrev = {
                                    sfx.music(state.soundOn, "prev")
                                    mediaMgr.prevTrack()
                                    lifecycleScope.launch {
                                        delay(260L)
                                        mediaFlow.value = mediaMgr.readCurrentTrack()
                                    }
                                },
                                onMediaPlayPause = {
                                    sfx.music(state.soundOn, "play")
                                    mediaMgr.togglePlayPause()
                                    lifecycleScope.launch {
                                        delay(260L)
                                        mediaFlow.value = mediaMgr.readCurrentTrack()
                                    }
                                },
                                onMediaNext = {
                                    sfx.music(state.soundOn, "next")
                                    mediaMgr.nextTrack()
                                    lifecycleScope.launch {
                                        delay(260L)
                                        mediaFlow.value = mediaMgr.readCurrentTrack()
                                    }
                                },
                                onMediaSeek = { posMs ->
                                    sfx.tick(state.soundOn)
                                    mediaMgr.seekTo(posMs)
                                    lifecycleScope.launch {
                                        delay(200L)
                                        mediaFlow.value = mediaMgr.readCurrentTrack()
                                    }
                                },
                                onOpenMusicApp = { openActiveMediaApp(mediaState.packageName) },
                                onSaveQuickNote = { note ->
                                    sfx.confirm(state.soundOn)
                                    lifecycleScope.launch { prefs.update { it.copy(quickNote = note) } }
                                    showHint("CATATAN", "Catatan cepat disimpan.", "ok")
                                },
                                onSaveWeatherCity = { city ->
                                    sfx.confirm(state.soundOn)
                                    lifecycleScope.launch {
                                        prefs.update { it.copy(weatherCity = city) }
                                        refreshWeather(city)
                                    }
                                    showHint("CUACA", "Memuat cuaca $city...", "info")
                                },
                                onRefreshWeather = {
                                    sfx.tick(state.soundOn)
                                    refreshWeather(state.weatherCity)
                                    showHint("CUACA", "Menyegarkan cuaca ${state.weatherCity}...", "info")
                                },
                                onSaveTimerDefault = { sec ->
                                    sfx.confirm(state.soundOn)
                                    timerRunning = false
                                    timerRemainingSec = sec
                                    timerTotalSec = sec
                                    lifecycleScope.launch { prefs.update { it.copy(timerDefaultSec = sec) } }
                                },
                                onPickCustomWidget = { showWidget4x1PickerFlow.value = true },
                                onPullControlCenter = { sfx.tick(state.soundOn); expandSystemControlCenter() }
                            )

                            LauncherScreen.ALL_APPS -> AllAppsScreen(
                                state = state,
                                allApps = allApps,
                                iconCache = iconCache,
                                notifCounts = notifCounts,
                                notifications = visibleNotifications,
                                initialFocusSearch = focusSearch,
                                onSearchFocusConsumed = { focusSearch = false },
                                onLaunchApp = { app -> launchAppAndRecord(app, state) },
                                onAppLongPress = { app ->
                                    sfx.tick(state.soundOn)
                                    contextApp = app
                                },
                                onToggleFavorite = { pkg ->
                                    sfx.confirm(state.soundOn)
                                    lifecycleScope.launch {
                                        prefs.update { cur ->
                                            val nextFavs = if (pkg in cur.favorites) cur.favorites - pkg else cur.favorites + pkg
                                            cur.copy(favorites = nextFavs)
                                        }
                                    }
                                },
                                onModeChange = { mode ->
                                    sfx.tick(state.soundOn)
                                    lifecycleScope.launch { prefs.update { it.copy(allAppsMode = mode) } }
                                },
                                onCycleGridCols = {
                                    sfx.tick(state.soundOn)
                                    val nextCols = when (state.gridCols) {
                                        3 -> 4
                                        4 -> 5
                                        else -> 3
                                    }
                                    lifecycleScope.launch { prefs.update { it.copy(gridCols = nextCols) } }
                                    showHint("GRID", "Kepadatan Grid diubah ke ${nextCols}x", "info")
                                },
                                onOpenManageCategories = {
                                    sfx.confirm(state.soundOn)
                                    showManageCategories = true
                                },
                                onScrubTick = { sfx.tick(state.soundOn) },
                                onToggleRecentCollapsed = {
                                    sfx.tick(state.soundOn)
                                    lifecycleScope.launch { prefs.update { it.copy(recentCollapsed = !it.recentCollapsed) } }
                                },
                                onBackHome = {
                                    sfx.back(state.soundOn)
                                    navigateTo(LauncherScreen.HOME)
                                }
                            )

                            LauncherScreen.NOTIF_HUB -> NotifHubScreen(
                                state = state,
                                notifications = visibleNotifications,
                                iconCache = iconCache,
                                permissionGranted = notifPerm,
                                onOpenNotif = { item -> openNotification(item) },
                                onDismissNotif = { item ->
                                    sfx.back(state.soundOn)
                                    // Flush any previous pending undo item before overwriting to avoid leak
                                    val prev = dismissedUndoItem
                                    if (prev != null && prev.key != item.key) {
                                        Slid3NotificationListenerService.dismiss(prev.key)
                                        locallyHiddenNotifKeys = locallyHiddenNotifKeys - prev.key
                                    }
                                    locallyHiddenNotifKeys = locallyHiddenNotifKeys + item.key
                                    dismissedUndoItem = item
                                },
                                onClearAll = {
                                    sfx.back(state.soundOn)
                                    Slid3NotificationListenerService.clearAll()
                                    locallyHiddenNotifKeys = emptySet()
                                    dismissedUndoItem = null
                                    showHint("NOTIF HUB", "Semua notifikasi dibersihkan.", "info")
                                },
                                onQuickReply = { item, reply ->
                                    val ok = Slid3NotificationListenerService.sendQuickReply(item, reply)
                                    if (ok) {
                                        sfx.send(state.soundOn)
                                        showHint("BALAS CEPAT", "Balasan terkirim ke ${item.sender}.", "ok")
                                    } else {
                                        showHint("GAGAL", "Tidak dapat mengirim balasan.", "err")
                                    }
                                },
                                onTogglePinApp = { pkg ->
                                    sfx.confirm(state.soundOn)
                                    lifecycleScope.launch {
                                        prefs.update { cur ->
                                            val next = if (pkg in cur.pinnedNotifApps) cur.pinnedNotifApps - pkg else cur.pinnedNotifApps + pkg
                                            cur.copy(pinnedNotifApps = next)
                                        }
                                    }
                                },
                                onToggleMuteApp = { pkg ->
                                    sfx.tick(state.soundOn)
                                    lifecycleScope.launch {
                                        prefs.update { cur ->
                                            val next = if (pkg in cur.mutedNotifApps) cur.mutedNotifApps - pkg else cur.mutedNotifApps + pkg
                                            cur.copy(mutedNotifApps = next)
                                        }
                                    }
                                    showHint("NOTIF HUB", "Status bisu aplikasi diperbarui.", "warn")
                                },
                                onUnmuteAll = {
                                    sfx.confirm(state.soundOn)
                                    lifecycleScope.launch { prefs.update { it.copy(mutedNotifApps = emptySet()) } }
                                    showHint("NOTIF HUB", "Semua aplikasi yang dibisukan dipulihkan.", "ok")
                                },
                                onOpenSettings = {
                                    sfx.confirm(state.soundOn)
                                    showSettings = true
                                },
                                onRequestPermission = { openNotifAccessSettings() },
                                onBackHome = {
                                    sfx.back(state.soundOn)
                                    navigateTo(LauncherScreen.HOME)
                                }
                            )
                        }
                    }

                    // 4. 1:1 FULL-HEIGHT LEFT-EDGE SLIDING HUB PEEK DRAWER (#hub-peek-drawer)
                    if (hubPeekProgress > 0.02f && currentScreen == LauncherScreen.HOME) {
                        val drawerWidthPx = with(density) { 276.dp.toPx() }
                        val offsetX = (-drawerWidthPx * (1f - hubPeekProgress)).roundToInt()

                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight()
                                .width(276.dp)
                                .offset { IntOffset(offsetX, 0) }
                                .background(pal.navyDeep.copy(alpha = 0.96f))
                                .border(
                                    width = 2.dp,
                                    color = if (hubPeekCommitted) pal.orange else pal.accent2.copy(alpha = 0.72f)
                                )
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            // Top Progress Track
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(hubPeekProgress.coerceIn(0.08f, 1f))
                                        .background(if (hubPeekCommitted) pal.orange else pal.accent2)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            // Header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = "HUB PEEK",
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 14.sp,
                                    letterSpacing = 1.2.sp
                                )
                                Text(
                                    text = if (hubPeekCommitted) "LEPAS -> BUKA" else "${visibleNotifications.size} AKTIF",
                                    color = if (hubPeekCommitted) pal.orange else pal.accent2,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.22f)))
                            Spacer(modifier = Modifier.height(8.dp))

                            // Notification Cards List
                            Column(
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f)
                            ) {
                                if (visibleNotifications.isEmpty()) {
                                    Text(
                                        text = "ALL CLEAR // NO SIGNAL",
                                        color = pal.accent2,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 20.dp)
                                    )
                                } else {
                                    visibleNotifications.take(8).forEachIndexed { idx, n ->
                                        val isScrubbed = idx == hubPeekScrubIdx
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isScrubbed) pal.orange else pal.cobalt.copy(alpha = 0.45f))
                                                .border(1.dp, if (isScrubbed) Color.White else Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                        ) {
                                            Slid3AppIcon(
                                                bitmap = iconCache[n.packageName],
                                                fallbackLetter = n.appName,
                                                iconStyle = state.iconStyle,
                                                size = 26.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                    Text(n.sender, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                    Text(n.timeLabel, color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp)
                                                }
                                                Text(n.text, color = Color.White.copy(alpha = 0.88f), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }

                            // Footer
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.18f)))
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (hubPeekCommitted) "LEPAS -> MASUK HUB" else "GESER VERTIKAL PILIH",
                                    color = if (hubPeekCommitted) pal.orange else Color.White.copy(alpha = 0.75f),
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
                                Text(
                                    text = if (hubPeekCommitted) "[LOCKED]" else "[PEEK]",
                                    color = if (hubPeekCommitted) pal.orange else pal.accent2,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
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
                            Text("Notifikasi dihapus", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(
                                text = "URUNGKAN",
                                color = pal.orange,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    val restored = dismissedUndoItem
                                    if (restored != null) locallyHiddenNotifKeys = locallyHiddenNotifKeys - restored.key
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
                        var isFullscreen by remember { mutableStateOf(false) }
                        SettingsScreen(
                            state = state,
                            allApps = allApps,
                            installedIconPacks = iconPacks,
                            isDefaultLauncher = isDefaultHome,
                            notifPermissionGranted = notifPerm,
                            accessibilityEnabled = accessibilityOn,
                            fullscreenImmersive = isFullscreen,
                            onToggleFullscreen = {
                                isFullscreen = !isFullscreen
                                val ctrl = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                                if (isFullscreen) {
                                    ctrl.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                                    ctrl.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                                } else {
                                    ctrl.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                                }
                            },
                            onUpdateState = { next -> lifecycleScope.launch { prefs.save(next) } },
                            onUnhideApp = { pkg ->
                                sfx.confirm(state.soundOn)
                                lifecycleScope.launch { prefs.update { it.copy(hiddenApps = it.hiddenApps - pkg) } }
                                showHint("TERSEMBUNYI", "Aplikasi ditampilkan kembali di All Apps.", "ok")
                            },
                            onOpenManageCategories = {
                                sfx.confirm(state.soundOn)
                                showManageCategories = true
                            },
                            onPickWallpaper = { wallpaperPicker.launch(arrayOf("image/*")) },
                            onClearWallpaper = {
                                wallpaperBmpFlow.value = null
                                wallpaperAndroidBmpFlow.value = null
                                lifecycleScope.launch { prefs.update { it.copy(wallpaperUri = "", vectorWallpaper = "") } }
                                showHint("WALLPAPER", "Wallpaper dihapus.", "info")
                            },
                            onExtractPaletteFromWallpaper = { extractPaletteAndApply(state) },
                            onPickCustomWidget = { showWidget4x1PickerFlow.value = true },
                            onRemoveCustomWidget = { removeCustomWidget(state) },
                            onOpenDefaultLauncherSettings = {
                                runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                            },
                            onOpenNotifSettings = { openNotifAccessSettings() },
                            onOpenAccessibilitySettings = {
                                runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                            },
                            onTestControlCenter = {
                                sfx.tick(state.soundOn)
                                showSettings = false
                                expandSystemControlCenter()
                            },
                            onExportJson = {
                                val json = prefs.exportToJson(state)
                                val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("SLID3 Theme", json))
                                sfx.confirm(state.soundOn)
                                showHint("BACKUP JSON", "Tema disalin ke clipboard.", "ok")
                            },
                            onImportJson = { rawJson ->
                                val parsed = prefs.importFromJson(rawJson, state)
                                parsed.onSuccess { restored ->
                                    sfx.confirm(state.soundOn)
                                    lifecycleScope.launch { prefs.save(restored) }
                                    showHint("IMPORT JSON", "Konfigurasi SLID3 berhasil dipulihkan.", "ok")
                                }.onFailure {
                                    sfx.back(state.soundOn)
                                    showHint("IMPORT GAGAL", "Format JSON tidak valid.", "err")
                                }
                            },
                            onResetDefault = {
                                sfx.back(state.soundOn)
                                if (state.customWidgetId >= 0) {
                                    runCatching { appWidgetHost.deleteAppWidgetId(state.customWidgetId) }
                                }
                                customWidgetViewFlow.value = null
                                wallpaperBmpFlow.value = null
                                wallpaperAndroidBmpFlow.value = null
                                lifecycleScope.launch {
                                    prefs.update { cur -> LauncherStateData(favorites = cur.favorites) }
                                }
                                showHint("RESET", "Pengaturan dikembalikan ke bawaan SLID3.", "warn")
                            },
                            onOpenPortfolio = {
                                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vickysegu.github.io"))) }
                            },
                            onClose = { showSettings = false }
                        )
                    }

                    // 7. In-App 4x1 Custom Widget Picker Modal
                    if (show4x1Picker) {
                        Widget4x1PickerDialog(
                            providers = widgetProviders,
                            onSelect = { info ->
                                showWidget4x1PickerFlow.value = false
                                bind4x1Widget(info)
                            },
                            onDismiss = { showWidget4x1PickerFlow.value = false }
                        )
                    }

                    // 8. Manage Categories Modal (#cat-custom-modal)
                    if (showManageCategories) {
                        ManageCategoriesDialog(
                            categories = state.customCategories,
                            categoryIcons = state.categoryIcons,
                            onAddCategory = { newName ->
                                val clean = newName.trim().uppercase()
                                if (clean.isNotEmpty() && clean !in state.customCategories) {
                                    sfx.confirm(state.soundOn)
                                    lifecycleScope.launch {
                                        prefs.update { cur ->
                                            cur.copy(customCategories = cur.customCategories + clean)
                                        }
                                    }
                                    showHint("KATEGORI", "Folder $clean ditambahkan.", "ok")
                                }
                            },
                            onRenameCategory = { oldName, newName ->
                                val clean = newName.trim().uppercase()
                                if (clean.isNotEmpty() && clean != oldName && clean !in state.customCategories) {
                                    sfx.confirm(state.soundOn)
                                    lifecycleScope.launch {
                                        prefs.update { cur ->
                                            val nextCats = cur.customCategories.map { if (it == oldName) clean else it }
                                            val nextOverrides = cur.categoryOverrides.mapValues { (_, v) -> if (v == oldName) clean else v }
                                            val nextIcons = cur.categoryIcons.toMutableMap().apply {
                                                val prevIcon = remove(oldName)
                                                if (prevIcon != null) put(clean, prevIcon)
                                            }
                                            cur.copy(
                                                customCategories = nextCats,
                                                categoryOverrides = nextOverrides,
                                                categoryIcons = nextIcons
                                            )
                                        }
                                    }
                                    showHint("KATEGORI", "$oldName diubah ke $clean.", "ok")
                                }
                            },
                            onCycleCategoryIcon = { catName ->
                                sfx.tick(state.soundOn)
                                lifecycleScope.launch {
                                    prefs.update { cur ->
                                        val curKey = cur.categoryIcons[catName]
                                        val idx = SLID3_CAT_ICON_KEYS.indexOf(curKey)
                                        val nextKey = SLID3_CAT_ICON_KEYS[(idx + 1) % SLID3_CAT_ICON_KEYS.size]
                                        val nextIcons = cur.categoryIcons.toMutableMap().apply { put(catName, nextKey) }
                                        cur.copy(categoryIcons = nextIcons)
                                    }
                                }
                            },
                            onDeleteCategory = { catName ->
                                if (state.customCategories.size > 1) {
                                    sfx.back(state.soundOn)
                                    lifecycleScope.launch {
                                        prefs.update { cur ->
                                            val nextCats = cur.customCategories.filterNot { it == catName }
                                            val fallbackCat = nextCats.firstOrNull() ?: "LAINNYA"
                                            val nextOverrides = cur.categoryOverrides.mapValues { (_, v) ->
                                                if (v == catName) fallbackCat else v
                                            }
                                            val nextIcons = cur.categoryIcons - catName
                                            cur.copy(
                                                customCategories = nextCats,
                                                categoryOverrides = nextOverrides,
                                                categoryIcons = nextIcons
                                            )
                                        }
                                    }
                                    showHint("KATEGORI", "Folder $catName dihapus.", "warn")
                                }
                            },
                            onDismiss = { showManageCategories = false }
                        )
                    }

                    // 9. App Long-Press Context Dialog (Favorite Reorder, Unhide, Uninstall, Custom Icon, 2-Col Categories)
                    if (contextApp != null) {
                        val target = contextApp!!
                        val favIndex = state.favorites.indexOf(target.packageName)
                        val isFav = favIndex >= 0
                        val isHidden = target.packageName in state.hiddenApps
                        val hasCustomIcon = !state.customIcons[target.packageName].isNullOrBlank()
                        val canUninstall = remember(target.packageName) {
                            runCatching {
                                val ai = packageManager.getApplicationInfo(target.packageName, 0)
                                (ai.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                            }.getOrDefault(false)
                        }
                        AppContextDialog(
                            app = target,
                            isFavorite = isFav,
                            canMoveUp = isFav && favIndex > 0,
                            canMoveDown = isFav && favIndex < state.favorites.lastIndex,
                            isHidden = isHidden,
                            canUninstall = canUninstall,
                            hasCustomIcon = hasCustomIcon,
                            categories = state.customCategories,
                            onLaunch = {
                                contextApp = null
                                launchAppAndRecord(target, state)
                            },
                            onToggleFav = {
                                sfx.confirm(state.soundOn)
                                lifecycleScope.launch {
                                    prefs.update { cur ->
                                        val next = if (target.packageName in cur.favorites) {
                                            cur.favorites - target.packageName
                                        } else {
                                            cur.favorites + target.packageName
                                        }
                                        cur.copy(favorites = next)
                                    }
                                }
                                contextApp = null
                            },
                            onMoveFavUp = {
                                sfx.tick(state.soundOn)
                                lifecycleScope.launch {
                                    prefs.update { cur ->
                                        val list = cur.favorites.toMutableList()
                                        val i = list.indexOf(target.packageName)
                                        if (i > 0) {
                                            val tmp = list[i - 1]
                                            list[i - 1] = list[i]
                                            list[i] = tmp
                                        }
                                        cur.copy(favorites = list)
                                    }
                                }
                            },
                            onMoveFavDown = {
                                sfx.tick(state.soundOn)
                                lifecycleScope.launch {
                                    prefs.update { cur ->
                                        val list = cur.favorites.toMutableList()
                                        val i = list.indexOf(target.packageName)
                                        if (i >= 0 && i < list.lastIndex) {
                                            val tmp = list[i + 1]
                                            list[i + 1] = list[i]
                                            list[i] = tmp
                                        }
                                        cur.copy(favorites = list)
                                    }
                                }
                            },
                            onPickCustomIcon = {
                                contextApp = null
                                pendingCustomIconPkg = target.packageName
                                customAppIconPicker.launch(arrayOf("image/*"))
                            },
                            onResetCustomIcon = {
                                sfx.back(state.soundOn)
                                contextApp = null
                                appRepo.evictIcon(target.packageName)
                                lifecycleScope.launch {
                                    prefs.update { cur ->
                                        cur.copy(customIcons = cur.customIcons - target.packageName)
                                    }
                                }
                                showHint("IKON", "Ikon dikembalikan ke bawaan.", "info")
                            },
                            onAssignCategory = { cat ->
                                sfx.confirm(state.soundOn)
                                lifecycleScope.launch {
                                    prefs.update { cur ->
                                        val nextMap = cur.categoryOverrides.toMutableMap().apply { put(target.packageName, cat) }
                                        cur.copy(categoryOverrides = nextMap)
                                    }
                                }
                                showHint("KATEGORI", "${target.label} -> $cat", "ok")
                                contextApp = null
                            },
                            onToggleHide = {
                                sfx.tick(state.soundOn)
                                lifecycleScope.launch {
                                    prefs.update { cur ->
                                        if (target.packageName in cur.hiddenApps) {
                                            cur.copy(hiddenApps = cur.hiddenApps - target.packageName)
                                        } else {
                                            cur.copy(
                                                hiddenApps = cur.hiddenApps + target.packageName,
                                                favorites = cur.favorites - target.packageName
                                            )
                                        }
                                    }
                                }
                                showHint(
                                    if (isHidden) "TAMPILKAN" else "SEMBUNYIKAN",
                                    if (isHidden) "${target.label} ditampilkan di All Apps." else "${target.label} disembunyikan.",
                                    "info"
                                )
                                contextApp = null
                            },
                            onUninstall = {
                                contextApp = null
                                runCatching {
                                    startActivity(
                                        Intent(Intent.ACTION_DELETE, Uri.fromParts("package", target.packageName, null))
                                    )
                                }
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

                    // 10. Kinetic Transition Overlays (#brc-scan-wipe + #brc-launch-flash + #y2k-hint-popup)
                    Slid3ScanWipeOverlay(triggerId = scanWipeId)
                    Slid3LaunchFlashOverlay(triggerId = launchFlashId)
                    Slid3Y2kHintPopup(
                        hint = activeHint,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 10.dp)
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        notifPermFlow.value = isNotificationServiceEnabled()
        defaultHomeFlow.value = isDefaultHomeLauncher()
        accessibilityFlow.value = Slid3AccessibilityService.isConnected()
        mediaFlow.value = mediaMgr.readCurrentTrack()
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(pkgReceiver) }
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching { appWidgetHost.stopListening() }
        sfx.release()
    }

    private fun isDefaultHomeLauncher(): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val ri = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        ri?.activityInfo?.packageName == packageName
    }.getOrDefault(false)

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

    private fun loadIconsForApps(apps: List<AppEntry>, packPkg: String, customIcons: Map<String, String>) {
        lifecycleScope.launch(Dispatchers.IO) {
            appRepo.clearIconCacheIfPackChanged(packPkg)
            val map = LinkedHashMap<String, ImageBitmap>(apps.size)
            for (app in apps) {
                val bmp = appRepo.loadAppIcon(app, customIcons[app.packageName])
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

    /** Memory-safe downsampled gallery wallpaper loader (prevents OOM on high-res photos) */
    private fun loadWallpaperBitmap(uriStr: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val uri = Uri.parse(uriStr)
            val rawBmp = runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val maxDim = 1440
                var sampleSize = 1
                val w = boundsOpts.outWidth
                val h = boundsOpts.outHeight
                if (w > maxDim || h > maxDim) {
                    val halfW = w / 2
                    val halfH = h / 2
                    while ((halfW / sampleSize) >= maxDim || (halfH / sampleSize) >= maxDim) {
                        sampleSize *= 2
                    }
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize.coerceAtLeast(1) }
                contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            }.getOrNull()
            wallpaperAndroidBmpFlow.value = rawBmp
            wallpaperBmpFlow.value = rawBmp?.asImageBitmap()
        }
    }

    private fun extractPaletteAndApply(state: LauncherStateData) {
        val rawBmp = wallpaperAndroidBmpFlow.value
        if (rawBmp != null) {
            Palette.from(rawBmp).generate { palette ->
                if (palette != null) {
                    val primary = palette.getDominantColor(state.cobaltHex.toInt()).toLong() and 0xFFFFFFFFL
                    val accent = palette.getVibrantColor(state.orangeHex.toInt()).toLong() and 0xFFFFFFFFL
                    val surface = palette.getDarkMutedColor(state.navyHex.toInt()).toLong() and 0xFFFFFFFFL
                    lifecycleScope.launch {
                        prefs.update { it.copy(cobaltHex = primary, orangeHex = accent, accent2Hex = accent, navyHex = surface) }
                    }
                    showHint("PALET WARNA", "Diekstrak dari wallpaper galeri.", "ok")
                }
            }
            return
        }
        // Fallback: extract harmonic palette for active built-in vector wallpaper
        val next = when (state.vectorWallpaper) {
            "shibuya" -> state.copy(cobaltHex = 0xFF2E53A8, orangeHex = 0xFFE86A28, accent2Hex = 0xFF38BDF8, navyHex = 0xFF151A48)
            "dreamcast" -> state.copy(cobaltHex = 0xFF334155, orangeHex = 0xFFFF5A1F, accent2Hex = 0xFF38BDF8, navyHex = 0xFF0F172A)
            "cybergrid" -> state.copy(cobaltHex = 0xFF0F766E, orangeHex = 0xFFA3E635, accent2Hex = 0xFFA3E635, navyHex = 0xFF0B1F2A)
            "tokyo" -> state.copy(cobaltHex = 0xFF2563EB, orangeHex = 0xFFFF5A1F, accent2Hex = 0xFF38BDF8, navyHex = 0xFF080D24)
            "sunset" -> state.copy(cobaltHex = 0xFF3B82F6, orangeHex = 0xFFFF5A1F, accent2Hex = 0xFFFBBF24, navyHex = 0xFF1A103C)
            "pulse" -> state.copy(cobaltHex = 0xFF1E46B8, orangeHex = 0xFFFF5A1F, accent2Hex = 0xFFC8FF2E, navyHex = 0xFF070C1E)
            else -> {
                showHint("WALLPAPER", "Pilih wallpaper dulu untuk ekstrak palet.", "warn")
                return
            }
        }
        lifecycleScope.launch { prefs.save(next) }
        showHint("PALET WARNA", "Disinkronkan dengan wallpaper vektor.", "ok")
    }

    private fun launchAppAndRecord(app: AppEntry, state: LauncherStateData) {
        sfx.confirm(state.soundOn)
        launchFlashFlow.value = System.nanoTime()
        val launched = runCatching {
            val intent = packageManager.getLaunchIntentForPackage(app.packageName) ?: return@runCatching false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) {
            lifecycleScope.launch {
                prefs.update { cur ->
                    val updatedRecents = (listOf(app.packageName) + cur.recentApps.filter { it != app.packageName }).take(8)
                    cur.copy(recentApps = updatedRecents)
                }
            }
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
                prefs.update { cur ->
                    if (cur.customWidgetId >= 0 && cur.customWidgetId != widgetId) {
                        runCatching { appWidgetHost.deleteAppWidgetId(cur.customWidgetId) }
                    }
                    cur.copy(customWidgetId = widgetId)
                }
            }
        }
    }

    private fun removeCustomWidget(state: LauncherStateData) {
        if (state.customWidgetId >= 0) {
            runCatching { appWidgetHost.deleteAppWidgetId(state.customWidgetId) }
        }
        customWidgetViewFlow.value = null
        lifecycleScope.launch { prefs.update { it.copy(customWidgetId = -1) } }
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
    private fun expandSystemControlCenter() {
        // Tier 1: Official Android AccessibilityService GLOBAL_ACTION_QUICK_SETTINGS
        if (Slid3AccessibilityService.expandQuickSettings()) return
        if (Slid3AccessibilityService.expandNotifications()) return

        // Tier 2: StatusBarManager reflection
        val reflected = runCatching {
            val service = getSystemService("statusbar") ?: return@runCatching false
            val clazz = Class.forName("android.app.StatusBarManager")
            val qsOk = runCatching {
                clazz.getMethod("expandSettingsPanel").invoke(service)
                true
            }.getOrDefault(false)
            if (qsOk) return@runCatching true
            clazz.getMethod("expandNotificationsPanel").invoke(service)
            true
        }.getOrDefault(false)
        if (reflected) return

        // Tier 3: Guide user to enable SLID3 Gesture Service in Accessibility Settings
        showHint("AKSESIBILITAS", "Aktifkan 'SLID3 Gesture Service' untuk menarik Control Center.", "warn")
        runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
    }

    @Composable
    private fun ManageCategoriesDialog(
        categories: List<String>,
        categoryIcons: Map<String, String>,
        onAddCategory: (String) -> Unit,
        onRenameCategory: (String, String) -> Unit,
        onCycleCategoryIcon: (String) -> Unit,
        onDeleteCategory: (String) -> Unit,
        onDismiss: () -> Unit
    ) {
        val pal = LocalSlid3Palette.current
        var newCatName by remember { mutableStateOf("") }
        var editingCat by remember { mutableStateOf<String?>(null) }
        var editText by remember { mutableStateOf("") }

        Dialog(onDismissRequest = onDismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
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
                    Text("ATUR KATEGORI FOLDER", color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 14.sp)
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onDismiss))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.navyBg)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        if (newCatName.isEmpty()) {
                            Text("Nama folder baru...", color = Color.White.copy(alpha = 0.45f), fontSize = 11.5.sp)
                        }
                        BasicTextField(
                            value = newCatName,
                            onValueChange = { newCatName = it.take(22) },
                            singleLine = true,
                            cursorBrush = SolidColor(pal.accent2),
                            textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.orange)
                            .clickable {
                                if (newCatName.isNotBlank()) {
                                    onAddCategory(newCatName)
                                    newCatName = ""
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("+ TAMBAH", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f, fill = false)) {
                    items(categories, key = { "manage_$it" }) { cat ->
                        val isEditing = editingCat == cat
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.navyBg)
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 7.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(pal.cobalt)
                                    .clickable { onCycleCategoryIcon(cat) }
                            ) {
                                Icon(
                                    imageVector = categoryIconVector(cat, categoryIcons[cat]),
                                    contentDescription = "Ganti Ikon",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (isEditing) {
                                BasicTextField(
                                    value = editText,
                                    onValueChange = { editText = it.take(22) },
                                    singleLine = true,
                                    cursorBrush = SolidColor(pal.accent2),
                                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pal.navyDeep)
                                        .border(1.dp, pal.accent2, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Simpan",
                                    tint = pal.accent2,
                                    modifier = Modifier.size(18.dp).clickable {
                                        onRenameCategory(cat, editText)
                                        editingCat = null
                                    }
                                )
                            } else {
                                Text(
                                    text = cat,
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Ubah Nama",
                                    tint = pal.accent2,
                                    modifier = Modifier.size(17.dp).clickable {
                                        editingCat = cat
                                        editText = cat
                                    }
                                )
                                if (categories.size > 1) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus",
                                        tint = pal.orange,
                                        modifier = Modifier.size(17.dp).clickable { onDeleteCategory(cat) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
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
                    Text("PILIH WIDGET 4x1 (${providers.size})", color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 14.sp)
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onDismiss))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Hanya menampilkan widget 1 baris (4x1) agar pas dengan Hero Stage SLID3.", color = Color.White.copy(alpha = 0.70f), fontSize = 10.5.sp)
                Spacer(modifier = Modifier.height(10.dp))

                if (providers.isEmpty()) {
                    Text("Tidak ada widget 4x1 yang ditemukan di perangkat ini.", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(vertical = 18.dp))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f, fill = false)) {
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
                                    Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(appName, color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = "4x1",
                                    color = pal.navyDeep,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(pal.accent2).padding(horizontal = 6.dp, vertical = 2.dp)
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
        canMoveUp: Boolean,
        canMoveDown: Boolean,
        isHidden: Boolean,
        canUninstall: Boolean,
        hasCustomIcon: Boolean,
        categories: List<String>,
        onLaunch: () -> Unit,
        onToggleFav: () -> Unit,
        onMoveFavUp: () -> Unit,
        onMoveFavDown: () -> Unit,
        onPickCustomIcon: () -> Unit,
        onResetCustomIcon: () -> Unit,
        onAssignCategory: (String) -> Unit,
        onToggleHide: () -> Unit,
        onUninstall: () -> Unit,
        onAppInfo: () -> Unit,
        onDismiss: () -> Unit
    ) {
        val pal = LocalSlid3Palette.current
        Dialog(onDismissRequest = onDismiss) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.navyDeep)
                    .border(2.dp, pal.accent2, RoundedCornerShape(10.dp))
                    .padding(16.dp)
            ) {
                item {
                    Text(app.label.uppercase(), color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 15.sp)
                }
                item { ContextActionItem(Icons.Rounded.OpenInNew, "BUKA APLIKASI", onLaunch) }
                item {
                    ContextActionItem(
                        if (isFavorite) Icons.Rounded.StarBorder else Icons.Rounded.Star,
                        if (isFavorite) "HAPUS DARI FAVORIT HOME" else "SEMATKAN KE FAVORIT HOME",
                        onToggleFav
                    )
                }
                if (isFavorite && (canMoveUp || canMoveDown)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            if (canMoveUp) {
                                Box(modifier = Modifier.weight(1f)) {
                                    ContextActionItem(Icons.Rounded.KeyboardArrowUp, "NAIK URUTAN", onMoveFavUp)
                                }
                            }
                            if (canMoveDown) {
                                Box(modifier = Modifier.weight(1f)) {
                                    ContextActionItem(Icons.Rounded.KeyboardArrowDown, "TURUN URUTAN", onMoveFavDown)
                                }
                            }
                        }
                    }
                }
                item { ContextActionItem(Icons.Rounded.Image, "GANTI IKON KUSTOM (GALERI)", onPickCustomIcon) }
                if (hasCustomIcon) {
                    item { ContextActionItem(Icons.Rounded.Restore, "RESET IKON BAWAAN", onResetCustomIcon) }
                }
                item { ContextActionItem(Icons.Rounded.Info, "INFO APLIKASI ANDROID", onAppInfo) }
                item {
                    ContextActionItem(
                        if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        if (isHidden) "TAMPILKAN DI ALL APPS" else "SEMBUNYIKAN APLIKASI",
                        onToggleHide
                    )
                }
                if (canUninstall) {
                    item { ContextActionItem(Icons.Rounded.DeleteOutline, "COPOT PEMASANGAN (UNINSTALL)", onUninstall) }
                }
                item {
                    Text("PINDAH KATEGORI FOLDER:", color = Color.White.copy(alpha = 0.72f), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        categories.chunked(2).forEach { rowCats ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                rowCats.forEach { cat ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (app.category == cat) pal.orange else pal.cobalt)
                                            .border(
                                                1.dp,
                                                if (app.category == cat) Color.White else Color.White.copy(alpha = 0.25f),
                                                RoundedCornerShape(5.dp)
                                            )
                                            .clickable { onAssignCategory(cat) }
                                            .padding(vertical = 7.dp, horizontal = 6.dp)
                                    ) {
                                        Text(
                                            text = cat,
                                            color = Color.White,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (rowCats.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ContextActionItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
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
            Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
