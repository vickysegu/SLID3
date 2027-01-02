package com.vickysegu.slid3

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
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
import androidx.compose.foundation.layout.*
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
import com.vickysegu.slid3.model.*
import com.vickysegu.slid3.service.Slid3NotificationListenerService
import com.vickysegu.slid3.ui.components.Slid3StripedBackdrop
import com.vickysegu.slid3.ui.screens.AllAppsScreen
import com.vickysegu.slid3.ui.screens.HomeScreen
import com.vickysegu.slid3.ui.screens.NotifHubScreen
import com.vickysegu.slid3.ui.screens.SettingsModal
import com.vickysegu.slid3.ui.theme.Slid3LauncherTheme
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    private lateinit var sfx: Slid3SfxEngine
    private var backHandlerRef: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sfx = Slid3SfxEngine(this)
        val prefs = LauncherPreferences(this)
        val iconPackManager = IconPackManager(this)
        val appRepo = AppRepository(this, iconPackManager)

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

            // Auto-pause ambient animations on ON_PAUSE for battery efficiency
            var animationsActive by remember { mutableStateOf(true) }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, ev ->
                    if (ev == Lifecycle.Event.ON_RESUME) animationsActive = true
                    else if (ev == Lifecycle.Event.ON_PAUSE) animationsActive = false
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            LaunchedEffect(Unit) {
                backHandlerRef = {
                    when {
                        longPressedApp != null -> longPressedApp = null
                        settingsOpen -> settingsOpen = false
                        currentScreen != LauncherScreen.HOME -> currentScreen = LauncherScreen.HOME
                    }
                }
                installedPacks = withContext(Dispatchers.IO) { iconPackManager.discoverInstalledPacks() }
            }

            LaunchedEffect(state.categoryOverrides, state.iconPackPackage) {
                appRepo.clearIconCacheIfPackChanged(state.iconPackPackage)
                allApps = appRepo.loadInstalledApps(state.categoryOverrides)
            }

            // Downsampled wallpaper loader (memory-safe inSampleSize)
            LaunchedEffect(state.wallpaperUri) {
                wallpaperBmp = if (state.wallpaperUri.isBlank()) null else withContext(Dispatchers.IO) {
                    runCatching {
                        val uri = Uri.parse(state.wallpaperUri)
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
                    }.getOrNull()
                }
            }

            val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null) {
                    runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    scope.launch {
                        // Extract Auto-Palette using androidx.palette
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
                    ctx.startActivity(launchIntent)
                    val updatedRecents = (listOf(app.packageName) + state.recentApps.filterNot { it == app.packageName }).take(8)
                    scope.launch { prefs.save(state.copy(recentApps = updatedRecents)) }
                }
            }

            fun openNotifItem(item: NotifItem) {
                sfx.confirm(state.soundOn)
                val sent = item.contentIntent?.let {
                    runCatching {
                        it.send()
                        true
                    }.getOrDefault(false)
                } ?: false
                if (!sent) {
                    ctx.packageManager.getLaunchIntentForPackage(item.packageName)?.let { ctx.startActivity(it) }
                }
            }

            Slid3LauncherTheme(state = state) {
                val pal = LocalSlid3Palette.current
                val density = LocalDensity.current
                val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }

                // Gesture state for Anchored Home + Blade Kanan + Classic Hub Peek & Axis-Locked Vertical Scrub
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
                    // 1) Persistent Background (Stripes + Optional Custom Wallpaper)
                    Slid3StripedBackdrop()
                    wallpaperBmp?.let { bitmap ->
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = state.wallpaperDim)))
                    }

                    // 2) Anchored Home Screen (never slides away like paper!)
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
                                iconLoader = { appRepo.loadAppIcon(it) },
                                animationsActive = animationsActive && currentScreen == LauncherScreen.HOME,
                                onCycleStageWidget = { delta ->
                                    val next = (state.stageWidgetIndex + delta + 4) % 4
                                    sfx.tick(state.soundOn)
                                    scope.launch { prefs.save(state.copy(stageWidgetIndex = next)) }
                                },
                                onOpenHub = { sfx.confirm(state.soundOn); currentScreen = LauncherScreen.NOTIF_HUB },
                                onOpenSearch = { sfx.confirm(state.soundOn); searchOpen = true; currentScreen = LauncherScreen.ALL_APPS },
                                onLaunchApp = ::launchApp,
                                onLongPressApp = { sfx.haptic(12L); longPressedApp = it }
                            )
                        }
                    }

                    // 3) Blade Kanan  -  All Apps (opaque solid surface over anchored Home!)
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
                                onOpenNotif = ::openNotifItem,
                                onDismissNotif = { Slid3NotificationListenerService.dismiss(it.key); sfx.back(state.soundOn) },
                                onSendQuickReply = { item, msg ->
                                    if (Slid3NotificationListenerService.sendQuickReply(item, msg)) {
                                        sfx.confirm(state.soundOn)
                                        Toast.makeText(ctx, "Balasan terkirim ke ${item.sender}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onClearAll = { Slid3NotificationListenerService.clearAll(); sfx.back(state.soundOn) },
                                onOpenSettings = { sfx.confirm(state.soundOn); settingsOpen = true }
                            )
                        }
                    }

                    // 5) Classic Strip-Free Hub Peek + Axis-Locked Vertical Scrub (Home -> Drag Right)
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

                    // 6) Long-Press App Context Modal (Pin Home 1-6, Hide App, Change Category, App Info)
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
                            onOpenHomeRoleSettings = { runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } },
                            onOpenNotifListenerSettings = { runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } },
                            onOpenControlCenter = { settingsOpen = false; expandSystemControlCenter(ctx) },
                            onExportJson = {
                                val json = prefs.exportToJson(state)
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("SLID3_Theme_JSON", json))
                                Toast.makeText(ctx, "JSON Tema disalin ke Clipboard!", Toast.LENGTH_SHORT).show()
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

}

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

private fun expandSystemControlCenter(context: Context) {
    runCatching {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            context.startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } else {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }
}
