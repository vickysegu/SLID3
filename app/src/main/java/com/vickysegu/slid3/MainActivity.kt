package com.vickysegu.slid3

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityOptions
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.palette.graphics.Palette
import com.vickysegu.slid3.audio.Slid3SfxEngine
import com.vickysegu.slid3.data.AppRepository
import com.vickysegu.slid3.data.IconPackManager
import com.vickysegu.slid3.data.LauncherPreferences
import com.vickysegu.slid3.data.MediaControlManager
import com.vickysegu.slid3.data.WeatherRepository
import com.vickysegu.slid3.model.*
import com.vickysegu.slid3.service.Slid3NotificationListenerService
import com.vickysegu.slid3.ui.components.Slid3StripedBackdrop
import com.vickysegu.slid3.ui.screens.AllAppsScreen
import com.vickysegu.slid3.ui.screens.HomeScreen
import com.vickysegu.slid3.ui.screens.NotifHubScreen
import com.vickysegu.slid3.ui.screens.SettingsModal
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import com.vickysegu.slid3.ui.theme.Slid3LauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    private lateinit var sfx: Slid3SfxEngine
    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost.stopListening() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        homePressRef?.invoke()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sfx = Slid3SfxEngine(this)
        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, APPWIDGET_HOST_ID)

        val prefs = LauncherPreferences(this)
        val iconPackManager = IconPackManager(this)
        val appRepo = AppRepository(this, iconPackManager)
        val mediaCtrl = MediaControlManager(this)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                backHandlerRef?.invoke()
            }
        })

        setContent {
            val scope = rememberCoroutineScope()
            val ctx = LocalContext.current
            val state by prefs.stateFlow.collectAsState(initial = LauncherStateData())
            val liveNotifs by Slid3NotificationListenerService.notifications.collectAsState()

            var currentScreen by remember { mutableStateOf(LauncherScreen.HOME) }
            var settingsOpen by remember { mutableStateOf(false) }
            var searchOpen by remember { mutableStateOf(false) }
            var longPressedApp by remember { mutableStateOf<AppEntry?>(null) }
            var allApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
            var installedPacks by remember { mutableStateOf<List<IconPackInfo>>(emptyList()) }
            var wallpaperBmp by remember { mutableStateOf<ImageBitmap?>(null) }
            var weatherInfo by remember { mutableStateOf(WeatherInfo()) }
            var mediaState by remember { mutableStateOf(MediaTrackState()) }
            var notifListenerEnabled by remember { mutableStateOf(isNotifListenerEnabled(ctx)) }
            var customWidgetView by remember { mutableStateOf<AppWidgetHostView?>(null) }
            var pendingWidgetId by remember { mutableIntStateOf(-1) }
            var pkgRefreshTick by remember { mutableIntStateOf(0) }

            // Hoisted Cyber-Timer state (survives switching between Home, All Apps, Notif Hub, and Settings)
            var timerSec by remember { mutableIntStateOf(state.timerDefaultSec) }
            var timerTotal by remember { mutableIntStateOf(state.timerDefaultSec) }
            var timerRunning by remember { mutableStateOf(false) }
            var timerInitialized by remember { mutableStateOf(false) }

            LaunchedEffect(state.timerDefaultSec) {
                if (!timerInitialized) {
                    timerSec = state.timerDefaultSec
                    timerTotal = state.timerDefaultSec
                    timerInitialized = true
                }
            }

            LaunchedEffect(timerRunning) {
                while (timerRunning && timerSec > 0) {
                    delay(1000L)
                    timerSec = (timerSec - 1).coerceAtLeast(0)
                    if (timerSec == 0) {
                        timerRunning = false
                        sfx.confirm(state.soundOn)
                        sfx.haptic(60L)
                        Toast.makeText(ctx, "Cyber-Timer selesai!", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            // Live BroadcastReceiver for app installs / uninstalls / updates
            DisposableEffect(ctx) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        pkgRefreshTick++
                    }
                }
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_PACKAGE_ADDED)
                    addAction(Intent.ACTION_PACKAGE_REMOVED)
                    addAction(Intent.ACTION_PACKAGE_CHANGED)
                    addDataScheme("package")
                }
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ctx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
                    } else {
                        ctx.registerReceiver(receiver, filter)
                    }
                }
                onDispose {
                    runCatching { ctx.unregisterReceiver(receiver) }
                }
            }

            // Auto-pause ambient animations & refresh Notification permission on ON_RESUME
            var animationsActive by remember { mutableStateOf(true) }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, ev ->
                    if (ev == Lifecycle.Event.ON_RESUME) {
                        animationsActive = true
                        notifListenerEnabled = isNotifListenerEnabled(ctx)
                        mediaState = mediaCtrl.readCurrentTrack()
                    } else if (ev == Lifecycle.Event.ON_PAUSE) {
                        animationsActive = false
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            // Rebuild real Android AppWidgetHostView whenever customWidgetId changes
            LaunchedEffect(state.customWidgetId) {
                customWidgetView = if (state.customWidgetId >= 0) {
                    runCatching {
                        val info = appWidgetManager.getAppWidgetInfo(state.customWidgetId)
                        if (info != null) {
                            appWidgetHost.createView(ctx, state.customWidgetId, info).apply {
                                setAppWidget(state.customWidgetId, info)
                                @Suppress("DEPRECATION")
                                updateAppWidgetSize(null, 320, 96, 360, 110)
                            }
                        } else null
                    }.getOrNull()
                } else null
            }

            // Poll active media session every 2s while Home is visible
            LaunchedEffect(animationsActive, currentScreen) {
                while (animationsActive && currentScreen == LauncherScreen.HOME) {
                    mediaState = mediaCtrl.readCurrentTrack()
                    delay(2000L)
                }
            }

            // Wire Back & Hardware Home press handlers
            LaunchedEffect(Unit) {
                backHandlerRef = {
                    when {
                        longPressedApp != null -> longPressedApp = null
                        settingsOpen -> settingsOpen = false
                        searchOpen -> searchOpen = false
                        currentScreen != LauncherScreen.HOME -> currentScreen = LauncherScreen.HOME
                    }
                }
                homePressRef = {
                    longPressedApp = null
                    settingsOpen = false
                    searchOpen = false
                    currentScreen = LauncherScreen.HOME
                }
            }

            // Live Open-Meteo weather fetch whenever city changes
            LaunchedEffect(state.weatherCity) {
                weatherInfo = WeatherRepository.fetchWeatherForCity(state.weatherCity)
            }

            // Reload installed apps & icon packs on change or package install/uninstall
            LaunchedEffect(state.categoryOverrides, state.iconPackPackage, pkgRefreshTick) {
                installedPacks = withContext(Dispatchers.IO) { iconPackManager.discoverInstalledPacks() }
                appRepo.clearIconCacheIfPackChanged(state.iconPackPackage)
                allApps = appRepo.loadInstalledApps(state.categoryOverrides)
            }

            // Downsampled wallpaper loader
            LaunchedEffect(state.wallpaperUri) {
                wallpaperBmp = if (state.wallpaperUri.isBlank()) null else withContext(Dispatchers.IO) {
                    runCatching {
                        val uri = Uri.parse(state.wallpaperUri)
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
                    }.getOrNull()
                }
            }

            // Custom Android Widget Configuration & Picker Launchers
            val configureWidgetLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val wid = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
                if (result.resultCode == Activity.RESULT_OK && wid >= 0) {
                    if (state.customWidgetId >= 0 && state.customWidgetId != wid) {
                        runCatching { appWidgetHost.deleteAppWidgetId(state.customWidgetId) }
                    }
                    scope.launch { prefs.save(state.copy(customWidgetId = wid)) }
                    Toast.makeText(ctx, "Custom Widget berhasil dipasang!", Toast.LENGTH_SHORT).show()
                } else if (wid >= 0) {
                    runCatching { appWidgetHost.deleteAppWidgetId(wid) }
                }
                pendingWidgetId = -1
            }

            val pickWidgetLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val wid = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
                if (result.resultCode == Activity.RESULT_OK && wid >= 0) {
                    val info = appWidgetManager.getAppWidgetInfo(wid)
                    if (info?.configure != null) {
                        val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                            component = info.configure
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid)
                        }
                        runCatching { configureWidgetLauncher.launch(cfgIntent) }.onFailure {
                            scope.launch { prefs.save(state.copy(customWidgetId = wid)) }
                        }
                    } else {
                        if (state.customWidgetId >= 0 && state.customWidgetId != wid) {
                            runCatching { appWidgetHost.deleteAppWidgetId(state.customWidgetId) }
                        }
                        scope.launch { prefs.save(state.copy(customWidgetId = wid)) }
                        Toast.makeText(ctx, "Custom Widget berhasil dipasang!", Toast.LENGTH_SHORT).show()
                        pendingWidgetId = -1
                    }
                } else {
                    if (wid >= 0) runCatching { appWidgetHost.deleteAppWidgetId(wid) }
                    pendingWidgetId = -1
                }
            }

            fun startPickCustomWidget() {
                runCatching {
                    val newId = appWidgetHost.allocateAppWidgetId()
                    pendingWidgetId = newId
                    val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                    }
                    pickWidgetLauncher.launch(pickIntent)
                }.onFailure {
                    Toast.makeText(ctx, "Picker widget tidak tersedia di perangkat ini", Toast.LENGTH_SHORT).show()
                }
            }

            fun removeCustomWidget() {
                if (state.customWidgetId >= 0) {
                    runCatching { appWidgetHost.deleteAppWidgetId(state.customWidgetId) }
                    scope.launch { prefs.save(state.copy(customWidgetId = -1)) }
                }
            }

            val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null) {
                    runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    scope.launch {
                        val extracted = withContext(Dispatchers.IO) {
                            runCatching {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                                bmp?.let { Palette.from(it).generate() }
                            }.getOrNull()
                        }
                        val newCobalt = extracted?.getVibrantColor(state.cobaltHex.toInt())?.toLong()?.and(0xFFFFFFFFL) ?: state.cobaltHex
                        val newOrange = extracted?.getLightVibrantColor(state.orangeHex.toInt())?.toLong()?.and(0xFFFFFFFFL) ?: state.orangeHex
                        val newNavy = extracted?.getDarkMutedColor(state.navyHex.toInt())?.toLong()?.and(0xFFFFFFFFL) ?: state.navyHex
                        prefs.save(state.copy(wallpaperUri = uri.toString(), cobaltHex = newCobalt, orangeHex = newOrange, navyHex = newNavy))
                    }
                }
            }

            val favoriteApps = remember(allApps, state.favorites, state.hiddenApps) {
                val visible = allApps.filter { it.packageName !in state.hiddenApps }
                val pinned = state.favorites.mapNotNull { pkg -> visible.firstOrNull { it.packageName == pkg } }
                if (pinned.isNotEmpty()) pinned.take(6) else visible.take(5)
            }

            fun launchApp(app: AppEntry) {
                sfx.confirm(state.soundOn)
                val launchIntent = ctx.packageManager.getLaunchIntentForPackage(app.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(launchIntent)
                    val updatedRecents = (listOf(app.packageName) + state.recentApps.filterNot { it == app.packageName }).take(8)
                    scope.launch { prefs.save(state.copy(recentApps = updatedRecents)) }
                }
            }

            // Fixed for Android 14/15 (targetSdk = 35) Background Activity Launch + reliable fallback
            fun openNotifItem(item: NotifItem) {
                sfx.confirm(state.soundOn)
                val pi = item.contentIntent
                var opened = false
                if (pi != null) {
                    opened = runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            val opts = ActivityOptions.makeBasic()
                                .setPendingIntentBackgroundActivityStartMode(
                                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                                )
                            pi.send(ctx, 0, null, null, null, null, opts.toBundle())
                        } else {
                            pi.send()
                        }
                        true
                    }.getOrDefault(false)
                }
                if (!opened) {
                    val fallback = ctx.packageManager.getLaunchIntentForPackage(item.packageName)
                    if (fallback != null) {
                        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { ctx.startActivity(fallback) }
                    } else {
                        Toast.makeText(ctx, "Tidak bisa membuka ${item.appName}", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            Slid3LauncherTheme(state = state) {
                val pal = LocalSlid3Palette.current
                val density = LocalDensity.current
                val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }

                var dragDx by remember { mutableFloatStateOf(0f) }
                var dragDy by remember { mutableFloatStateOf(0f) }
                var peekScrubLocked by remember { mutableStateOf(false) }
                var peekScrubIndex by remember { mutableIntStateOf(-1) }
                var pointerY by remember { mutableFloatStateOf(0f) }

                val visibleNotifs = remember(liveNotifs, state.mutedNotifApps, state.pinnedNotifApps) {
                    liveNotifs.filter { it.packageName !in state.mutedNotifApps }
                        .sortedBy { if (it.packageName in state.pinnedNotifApps) 0 else 1 }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentScreen, visibleNotifs) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    dragDx = 0f
                                    dragDy = 0f
                                    peekScrubLocked = false
                                    peekScrubIndex = -1
                                    pointerY = offset.y
                                },
                                onDrag = { change, dragAmount ->
                                    dragDx += dragAmount.x
                                    dragDy += dragAmount.y
                                    pointerY = change.position.y
                                    if (currentScreen == LauncherScreen.HOME && !peekScrubLocked && dragDx in 90f..260f && abs(dragDy) > 36f) {
                                        peekScrubLocked = true
                                    }
                                    if (peekScrubLocked && visibleNotifs.isNotEmpty()) {
                                        val topOffset = with(density) { 104.dp.toPx() }
                                        val rowH = with(density) { 58.dp.toPx() }
                                        val idx = ((pointerY - topOffset) / rowH).toInt()
                                        val clamped = if (idx in visibleNotifs.indices) idx else -1
                                        if (clamped != peekScrubIndex) {
                                            peekScrubIndex = clamped
                                            if (clamped >= 0) {
                                                sfx.tick(state.soundOn)
                                                sfx.haptic(8L)
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    when (currentScreen) {
                                        LauncherScreen.HOME -> {
                                            if (peekScrubLocked && peekScrubIndex in visibleNotifs.indices) {
                                                sfx.haptic(14L)
                                                openNotifItem(visibleNotifs[peekScrubIndex])
                                            } else if (!peekScrubLocked && dragDx > 240f) {
                                                sfx.confirm(state.soundOn)
                                                currentScreen = LauncherScreen.NOTIF_HUB
                                            } else if (dragDx < -120f) {
                                                sfx.confirm(state.soundOn)
                                                currentScreen = LauncherScreen.ALL_APPS
                                            } else if (dragDy > 160f && abs(dragDx) < 90f) {
                                                expandSystemControlCenter(ctx)
                                            }
                                        }
                                        LauncherScreen.ALL_APPS -> {
                                            if (dragDx > 120f) {
                                                sfx.back(state.soundOn)
                                                currentScreen = LauncherScreen.HOME
                                            }
                                        }
                                        LauncherScreen.NOTIF_HUB -> {
                                            if (dragDx < -120f) {
                                                sfx.back(state.soundOn)
                                                currentScreen = LauncherScreen.HOME
                                            } else if (dragDy > 160f && abs(dragDx) < 90f) {
                                                expandSystemControlCenter(ctx)
                                            }
                                        }
                                    }
                                    dragDx = 0f
                                    dragDy = 0f
                                    peekScrubLocked = false
                                    peekScrubIndex = -1
                                },
                                onDragCancel = {
                                    dragDx = 0f
                                    dragDy = 0f
                                    peekScrubLocked = false
                                    peekScrubIndex = -1
                                }
                            )
                        }
                ) {
                    // 1) Persistent Background (Grid + Optional Custom Wallpaper)
                    Slid3StripedBackdrop()
                    if (wallpaperBmp != null) {
                        Image(
                            bitmap = wallpaperBmp!!,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = state.wallpaperDim)))
                    }

                    // 2) Anchored Home Screen
                    val homeScale = when {
                        currentScreen == LauncherScreen.HOME && dragDx < -20f -> (1f - (abs(dragDx) / screenWidthPx).coerceIn(0f, 1f) * 0.045f)
                        currentScreen == LauncherScreen.HOME && (dragDx > 20f || peekScrubLocked) -> 0.965f
                        else -> 1f
                    }
                    if (currentScreen == LauncherScreen.HOME || (currentScreen != LauncherScreen.HOME && abs(dragDx) > 12f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = homeScale
                                    scaleY = homeScale
                                }
                        ) {
                            HomeScreen(
                                state = state,
                                favoriteApps = favoriteApps,
                                notifs = visibleNotifs,
                                weather = weatherInfo,
                                mediaState = mediaState,
                                notifListenerEnabled = notifListenerEnabled,
                                customWidgetView = customWidgetView,
                                iconLoader = { appRepo.loadAppIcon(it) },
                                animationsActive = animationsActive && currentScreen == LauncherScreen.HOME,
                                onCycleStageWidget = { delta ->
                                    val count = state.stageWidgets.size.coerceAtLeast(1)
                                    val next = ((state.stageWidgetIndex + delta) % count + count) % count
                                    sfx.tick(state.soundOn)
                                    scope.launch { prefs.save(state.copy(stageWidgetIndex = next)) }
                                },
                                onOpenHub = { sfx.confirm(state.soundOn); currentScreen = LauncherScreen.NOTIF_HUB },
                                onOpenSearch = { sfx.confirm(state.soundOn); searchOpen = true; currentScreen = LauncherScreen.ALL_APPS },
                                onOpenSettings = { sfx.confirm(state.soundOn); settingsOpen = true },
                                onLaunchApp = ::launchApp,
                                onLongPressApp = { sfx.haptic(12L); longPressedApp = it },
                                onOpenNotif = ::openNotifItem,
                                onOpenNotifListenerSettings = {
                                    runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                                },
                                onRefreshWeather = {
                                    sfx.tick(state.soundOn)
                                    scope.launch {
                                        val fresh = WeatherRepository.fetchWeatherForCity(state.weatherCity)
                                        weatherInfo = fresh
                                        val status = if (fresh.isLive) {
                                            "${fresh.cityName}: ${fresh.icon} ${fresh.tempC}°C · ${fresh.condition} (${fresh.humidity}%)"
                                        } else {
                                            "${fresh.cityName}: Cuaca offline · ${fresh.tempC}°C"
                                        }
                                        Toast.makeText(ctx, status, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onMediaPlayPause = {
                                    sfx.tick(state.soundOn)
                                    mediaCtrl.togglePlayPause()
                                    scope.launch {
                                        delay(280L)
                                        mediaState = mediaCtrl.readCurrentTrack()
                                    }
                                },
                                onMediaNext = {
                                    sfx.tick(state.soundOn)
                                    mediaCtrl.nextTrack()
                                    scope.launch {
                                        delay(320L)
                                        mediaState = mediaCtrl.readCurrentTrack()
                                    }
                                },
                                onMediaPrev = {
                                    sfx.tick(state.soundOn)
                                    mediaCtrl.prevTrack()
                                    scope.launch {
                                        delay(320L)
                                        mediaState = mediaCtrl.readCurrentTrack()
                                    }
                                },
                                onOpenMediaApp = {
                                    if (mediaState.packageName.isNotBlank()) {
                                        ctx.packageManager.getLaunchIntentForPackage(mediaState.packageName)?.let { intent ->
                                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            runCatching { ctx.startActivity(intent) }
                                        }
                                    }
                                },
                                timerSec = timerSec,
                                timerTotal = timerTotal,
                                timerRunning = timerRunning,
                                onTimerToggle = {
                                    sfx.tick(state.soundOn)
                                    if (timerSec <= 0) timerSec = timerTotal
                                    timerRunning = !timerRunning
                                },
                                onTimerAdjust = { deltaSec ->
                                    sfx.tick(state.soundOn)
                                    timerSec = (timerSec + deltaSec).coerceIn(10, 10800)
                                    timerTotal = maxOf(timerTotal, timerSec)
                                },
                                onTimerReset = {
                                    sfx.back(state.soundOn)
                                    timerRunning = false
                                    timerSec = state.timerDefaultSec
                                    timerTotal = state.timerDefaultSec
                                },
                                onTimerSetCustom = { newSec ->
                                    sfx.confirm(state.soundOn)
                                    timerRunning = false
                                    timerSec = newSec
                                    timerTotal = newSec
                                    scope.launch { prefs.save(state.copy(timerDefaultSec = newSec)) }
                                },
                                onUpdateQuickNote = { newNote ->
                                    sfx.confirm(state.soundOn)
                                    scope.launch { prefs.save(state.copy(quickNote = newNote)) }
                                },
                                onPickCustomWidget = ::startPickCustomWidget,
                                onRemoveCustomWidget = ::removeCustomWidget,
                                onScrubTick = { sfx.tick(state.soundOn) }
                            )
                        }
                    }

                    // 3) Blade Kanan - All Apps
                    val showingAllApps = currentScreen == LauncherScreen.ALL_APPS || (currentScreen == LauncherScreen.HOME && dragDx < -24f)
                    if (showingAllApps) {
                        val offsetX = when {
                            currentScreen == LauncherScreen.HOME -> (screenWidthPx + dragDx).coerceAtLeast(0f)
                            dragDx > 0f -> dragDx
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { translationX = offsetX }
                                .background(pal.navyBg)
                                .border(width = if (offsetX > 0f) 3.dp else 0.dp, color = pal.orange)
                        ) {
                            Slid3StripedBackdrop()
                            AllAppsScreen(
                                state = state,
                                allApps = allApps,
                                notifs = visibleNotifs,
                                searchOpen = searchOpen,
                                onSearchOpenChange = { searchOpen = it },
                                iconLoader = { appRepo.loadAppIcon(it) },
                                onToggleMode = {
                                    val next = if (state.allAppsMode == AllAppsMode.LIST) AllAppsMode.GRID else AllAppsMode.LIST
                                    sfx.tick(state.soundOn)
                                    scope.launch { prefs.save(state.copy(allAppsMode = next)) }
                                },
                                onToggleRecentCollapsed = {
                                    sfx.tick(state.soundOn)
                                    scope.launch { prefs.save(state.copy(recentCollapsed = !state.recentCollapsed)) }
                                },
                                onCycleGridCols = {
                                    val next = if (state.gridCols >= 5) 3 else state.gridCols + 1
                                    sfx.tick(state.soundOn)
                                    scope.launch { prefs.save(state.copy(gridCols = next)) }
                                },
                                onLaunchApp = ::launchApp,
                                onLongPressApp = { sfx.haptic(12L); longPressedApp = it }
                            )
                        }
                    }

                    // 4) Full Notif Hub
                    if (currentScreen == LauncherScreen.NOTIF_HUB) {
                        val offsetX = if (dragDx < 0f) dragDx else 0f
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { translationX = offsetX }
                                .background(pal.navyBg)
                        ) {
                            Slid3StripedBackdrop()
                            NotifHubScreen(
                                state = state,
                                notifs = liveNotifs,
                                notifListenerEnabled = notifListenerEnabled,
                                onOpenNotif = ::openNotifItem,
                                onDismissNotif = { Slid3NotificationListenerService.dismiss(it.key); sfx.back(state.soundOn) },
                                onSendQuickReply = { item, msg ->
                                    if (Slid3NotificationListenerService.sendQuickReply(item, msg)) {
                                        sfx.confirm(state.soundOn)
                                        Toast.makeText(ctx, "Balasan terkirim ke ${item.sender}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onTogglePinApp = { pkg ->
                                    sfx.tick(state.soundOn)
                                    val nextPins = if (pkg in state.pinnedNotifApps) state.pinnedNotifApps - pkg else state.pinnedNotifApps + pkg
                                    scope.launch { prefs.save(state.copy(pinnedNotifApps = nextPins)) }
                                },
                                onMuteApp = { pkg ->
                                    sfx.back(state.soundOn)
                                    scope.launch { prefs.save(state.copy(mutedNotifApps = state.mutedNotifApps + pkg)) }
                                    Toast.makeText(ctx, "Notif aplikasi dibisukan (bisa unmute di Pengaturan)", Toast.LENGTH_SHORT).show()
                                },
                                onClearAll = { Slid3NotificationListenerService.clearAll(); sfx.back(state.soundOn) },
                                onOpenNotifListenerSettings = {
                                    runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                                },
                                onOpenSettings = { sfx.confirm(state.soundOn); settingsOpen = true }
                            )
                        }
                    }

                    // 5) Classic Hub Peek + Axis-Locked Vertical Scrub
                    if (currentScreen == LauncherScreen.HOME && (dragDx > 24f || peekScrubLocked)) {
                        val progress = if (peekScrubLocked) 1f else (dragDx / 240f).coerceIn(0f, 1f)
                        val isCommit = !peekScrubLocked && dragDx >= 240f
                        val peekW = with(density) { (screenWidthPx * 0.78f).toDp().coerceAtMost(295.dp) }
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(peekW)
                                .graphicsLayer { translationX = if (peekScrubLocked) 0f else (-size.width + progress * size.width) }
                                .background(pal.navyDeep)
                                .border(3.dp, if (isCommit) pal.orange else pal.cobalt)
                                .statusBarsPadding()
                                .padding(12.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.15f))) {
                                Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().background(if (isCommit) pal.orange else pal.cyan))
                            }
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            ) {
                                Text("HUB PEEK ↘", color = Color.White, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, fontSize = 12.sp)
                                Text(
                                    text = if (isCommit) "[LEPAS ↗ FULL]" else "[${visibleNotifs.size} AKTIF]",
                                    color = if (isCommit) pal.orange else pal.cyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                if (visibleNotifs.isEmpty()) {
                                    Text("ALL CLEAR // NO SIGNAL", color = pal.cyan, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(top = 24.dp))
                                } else {
                                    visibleNotifs.take(7).forEachIndexed { idx, n ->
                                        val sel = peekScrubLocked && idx == peekScrubIndex
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (sel) pal.orange else pal.surfaceCard, RoundedCornerShape(4.dp))
                                                .border(1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text(n.sender, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                Text(if (sel) "BUKA ↗" else n.timeLabel, color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp)
                                            }
                                            Text(n.text, color = Color.White.copy(alpha = 0.88f), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            Text(
                                text = if (peekScrubLocked) "↕ LEPAS DI NOTIF UNTUK BUKA" else "↕ SCRUB PILIH · → FULL HUB",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // 6) Long-Press App Context Modal (Pin Home, Pindah Kategori, Sembunyikan, App Info)
                    longPressedApp?.let { app ->
                        val isFav = app.packageName in state.favorites
                        val isHidden = app.packageName in state.hiddenApps
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.65f))
                                .clickable { longPressedApp = null }
                                .padding(24.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(pal.modalBg, RoundedCornerShape(8.dp))
                                    .border(2.dp, Color.White, RoundedCornerShape(8.dp))
                                    .clickable(enabled = false) {}
                                    .padding(14.dp)
                            ) {
                                Text(app.label.uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, fontSize = 15.sp)
                                ModalActionBtn(if (isFav) "★ LEPAS DARI HOME" else "☆ PIN KE HOME (MAX 6)", pal.orange) {
                                    val nextFavs = if (isFav) state.favorites - app.packageName else (listOf(app.packageName) + state.favorites).take(6)
                                    scope.launch { prefs.save(state.copy(favorites = nextFavs)) }
                                    longPressedApp = null
                                }
                                if (isFav && state.favorites.size > 1) {
                                    val curIdx = state.favorites.indexOf(app.packageName)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "▲ NAIK",
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(pal.cobalt, RoundedCornerShape(4.dp))
                                                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                                .clickable {
                                                    if (curIdx > 0) {
                                                        val list = state.favorites.toMutableList()
                                                        val item = list.removeAt(curIdx)
                                                        list.add(curIdx - 1, item)
                                                        scope.launch { prefs.save(state.copy(favorites = list)) }
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                        Text(
                                            text = "▼ TURUN",
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(pal.cobalt, RoundedCornerShape(4.dp))
                                                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                                .clickable {
                                                    if (curIdx in 0 until state.favorites.lastIndex) {
                                                        val list = state.favorites.toMutableList()
                                                        val item = list.removeAt(curIdx)
                                                        list.add(curIdx + 1, item)
                                                        scope.launch { prefs.save(state.copy(favorites = list)) }
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "PINDAH KATEGORI (SAAT INI: ${app.category}):",
                                    color = pal.accent2,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                ) {
                                    state.customCategories.forEach { cat ->
                                        val isCur = app.category == cat
                                        Text(
                                            text = cat,
                                            color = if (isCur) pal.ink else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp,
                                            modifier = Modifier
                                                .background(if (isCur) pal.accent2 else pal.navyDeep, RoundedCornerShape(4.dp))
                                                .border(1.dp, if (isCur) pal.accent2 else Color.White.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                                .clickable {
                                                    val nextOverrides = state.categoryOverrides.toMutableMap().apply {
                                                        put(app.packageName, cat)
                                                    }
                                                    scope.launch { prefs.save(state.copy(categoryOverrides = nextOverrides)) }
                                                    longPressedApp = null
                                                }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                ModalActionBtn(if (isHidden) "↺ TAMPILKAN APP" else "⊘ SEMBUNYIKAN APP", pal.cobalt) {
                                    val nextHidden = if (isHidden) state.hiddenApps - app.packageName else state.hiddenApps + app.packageName
                                    scope.launch { prefs.save(state.copy(hiddenApps = nextHidden)) }
                                    longPressedApp = null
                                }
                                ModalActionBtn("ⓘ INFO APLIKASI ANDROID", pal.surfaceCard) {
                                    runCatching {
                                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}")))
                                    }
                                    longPressedApp = null
                                }
                            }
                        }
                    }

                    // 7) 4-Tab Functional Settings Studio + VISEGU Watermark
                    if (settingsOpen) {
                        SettingsModal(
                            state = state,
                            allApps = allApps,
                            installedIconPacks = installedPacks,
                            onUpdateState = { next -> scope.launch { prefs.save(next) } },
                            onPickWallpaper = { wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            onClearWallpaper = { scope.launch { prefs.save(state.copy(wallpaperUri = "")) } },
                            onPickCustomWidget = ::startPickCustomWidget,
                            onRemoveCustomWidget = ::removeCustomWidget,
                            onOpenHomeRoleSettings = { runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } },
                            onOpenNotifListenerSettings = { runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } },
                            onOpenControlCenter = { settingsOpen = false; expandSystemControlCenter(ctx) },
                            onExportJson = {
                                val json = prefs.exportToJson(state)
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("SLID3_Theme_JSON", json))
                                Toast.makeText(ctx, "JSON Tema disalin ke Clipboard!", Toast.LENGTH_SHORT).show()
                            },
                            onImportJson = {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val raw = cm.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
                                val imported = prefs.importFromJson(raw, state)
                                if (imported != null) {
                                    sfx.confirm(state.soundOn)
                                    scope.launch { prefs.save(imported) }
                                    Toast.makeText(ctx, "JSON Tema berhasil diimpor!", Toast.LENGTH_SHORT).show()
                                } else {
                                    sfx.back(state.soundOn)
                                    Toast.makeText(ctx, "Clipboard tidak berisi JSON tema SLID3 yang valid", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onResetDefaults = { scope.launch { prefs.save(LauncherStateData()) } },
                            onOpenViseguPortfolio = {
                                runCatching {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vickysegu.github.io")))
                                }
                            },
                            onClose = { settingsOpen = false }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        sfx.release()
    }

    companion object {
        private const val APPWIDGET_HOST_ID = 0x534C4944
        private var backHandlerRef: (() -> Unit)? = null
        private var homePressRef: (() -> Unit)? = null
    }
}

private fun isNotifListenerEnabled(context: Context): Boolean = runCatching {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: ""
    flat.contains(context.packageName)
}.getOrDefault(false)

@Composable
private fun ModalActionBtn(label: String, bg: Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = Color.White,
        fontWeight = FontWeight.Black,
        fontSize = 11.5.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(4.dp))
            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}

@SuppressLint("WrongConstant", "PrivateApi")
private fun expandSystemControlCenter(context: Context) {
    runCatching {
        val sbService = context.getSystemService("statusbar")
        val statusBarManager = Class.forName("android.app.StatusBarManager")
        val expand = runCatching { statusBarManager.getMethod("expandSettingsPanel") }
            .getOrElse { statusBarManager.getMethod("expandNotificationsPanel") }
        expand.invoke(sbService)
    }
}
