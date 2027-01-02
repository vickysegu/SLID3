package com.vickysegu.slid3.ui.screens

import android.appwidget.AppWidgetHostView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.vickysegu.slid3.model.*
import com.vickysegu.slid3.ui.components.*
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: LauncherStateData,
    favoriteApps: List<AppEntry>,
    iconCache: Map<String, ImageBitmap>,
    notifCounts: Map<String, Int>,
    notifications: List<NotifItem>,
    notifPermissionGranted: Boolean,
    isDefaultLauncher: Boolean = true,
    mediaState: MediaTrackState,
    weather: WeatherInfo,
    batteryPct: Int,
    customWidgetView: AppWidgetHostView?,
    activeDialIdx: Int = 0,
    onActiveDialIdxChange: (Int) -> Unit = {},
    timerRemainingSec: Int = state.timerDefaultSec,
    timerTotalSec: Int = state.timerDefaultSec,
    timerRunning: Boolean = false,
    onTimerToggle: () -> Unit = {},
    onTimerAddMinute: () -> Unit = {},
    onTimerReset: () -> Unit = {},
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenNotifHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifPermission: () -> Unit,
    onOpenHomeRoleSettings: () -> Unit = {},
    onStageIndexChange: (Int) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaSeek: (Long) -> Unit = {},
    onOpenMusicApp: () -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onSaveWeatherCity: (String) -> Unit,
    onRefreshWeather: () -> Unit = {},
    onSaveTimerDefault: (Int) -> Unit,
    onPickCustomWidget: () -> Unit,
    onPullControlCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val timeText = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs)) }
    val dateText = remember(nowMs) {
        SimpleDateFormat("EEE, dd MMM", Locale.forLanguageTag("id-ID")).format(Date(nowMs)).uppercase()
    }

    var showTimerDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showCityDialog by remember { mutableStateOf(false) }
    var showNowPlayingDialog by remember { mutableStateOf(false) }

    val safeDialIdx = if (favoriteApps.isEmpty()) 0 else activeDialIdx.coerceIn(0, favoriteApps.lastIndex)
    val activeApp = favoriteApps.getOrNull(safeDialIdx)

    val activeStageCards = remember(state.stageWidgets) {
        state.stageWidgets.ifEmpty { listOf("music", "clock", "timer", "notif", "note", "widget") }
    }
    val safeStageIdx = state.stageWidgetIndex.coerceIn(0, (activeStageCards.size - 1).coerceAtLeast(0))
    val currentCardId = activeStageCards[safeStageIdx]

    val ledInfinite = rememberInfiniteTransition(label = "homePulse")
    val ledScale by ledInfinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "ledScale"
    )
    val edgeGlowAlpha by ledInfinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "edgeGlowAlpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ============================================================
            // 1. FULL-BLEED RADAR STAGE + INNER HERO CARD (1:1 HTML .brc-radar-stage)
            // ============================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.navyDeep.copy(alpha = 0.65f))
                    .statusBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 10.dp)
                        .height(142.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(pal.navyDeep.copy(alpha = 0.88f))
                        .border(1.2.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                        .pointerInput(activeStageCards, safeStageIdx) {
                            val horizThresholdPx = with(density) { 34.dp.toPx() }
                            val downThresholdPx = with(density) { 56.dp.toPx() }
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var totalX = 0f
                                var totalY = 0f
                                var prevPos = down.position
                                var lockedAxis = 0 // 1 = horiz, 2 = vert
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    val dx = change.position.x - prevPos.x
                                    val dy = change.position.y - prevPos.y
                                    prevPos = change.position
                                    totalX += dx
                                    totalY += dy
                                    if (lockedAxis == 0 && (abs(totalX) > 12f || abs(totalY) > 12f)) {
                                        lockedAxis = if (abs(totalX) >= abs(totalY)) 1 else 2
                                    }
                                    if (lockedAxis == 1 || (lockedAxis == 2 && totalY > 0f)) {
                                        change.consume()
                                    }
                                }
                                if (lockedAxis == 1) {
                                    if (totalX < -horizThresholdPx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStageIndexChange((safeStageIdx + 1) % activeStageCards.size)
                                    } else if (totalX > horizThresholdPx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStageIndexChange(if (safeStageIdx - 1 < 0) activeStageCards.lastIndex else safeStageIdx - 1)
                                    }
                                } else if (lockedAxis == 2 && totalY > downThresholdPx) {
                                    onPullControlCenter()
                                }
                            }
                        }
                ) {
                    // Subtle Y2K Grid (no corner brackets per prototype v6.9)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawStageGridAndCorners(
                            accent = pal.accent2.copy(alpha = 0.55f),
                            gridColor = Color.White.copy(alpha = 0.055f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 13.dp, vertical = 9.dp)
                    ) {
                        // Stage Card Top Bar: Time/Date/Weather (or Kicker) + Stage Dots inside top-right
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (currentCardId == "clock") (activeApp?.category ?: "SLID3-OS") else timeText,
                                    color = pal.accent2,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 10.5.sp,
                                    letterSpacing = 1.sp,
                                    maxLines = 1
                                )
                                if (currentCardId != "clock") {
                                    Text(
                                        text = dateText,
                                        color = Color.White.copy(alpha = 0.75f),
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        maxLines = 1
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.clickable { showCityDialog = true }
                                    ) {
                                        Slid3WeatherIcon(weatherCode = weather.weatherCode, size = 13.dp)
                                        Text(
                                            text = "${weather.tempC}°",
                                            color = Color(0xFFFDE68A),
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        )
                                    }
                                }
                            }

                            // Stage Dots inside top-right of the Hero Stage card (accent2 active)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                activeStageCards.forEachIndexed { idx, _ ->
                                    val sel = idx == safeStageIdx
                                    Box(
                                        modifier = Modifier
                                            .height(5.dp)
                                            .width(if (sel) 16.dp else 5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (sel) pal.accent2 else pal.accent2.copy(alpha = 0.28f))
                                            .clickable { onStageIndexChange(idx) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Active Stage Card Body with smooth morph animation
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        ) {
                            AnimatedContent(
                                targetState = currentCardId,
                                transitionSpec = {
                                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240)))
                                        .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.96f, animationSpec = tween(140)))
                                },
                                label = "stageFlip"
                            ) { cardId ->
                                when (cardId) {
                                    "clock" -> Stage3DSpinningAppEmblem(
                                        timeText = timeText,
                                        dateText = dateText,
                                        weather = weather,
                                        batteryPct = batteryPct,
                                        activeApp = activeApp,
                                        activeIcon = activeApp?.let { iconCache[it.packageName] },
                                        iconStyle = state.iconStyle,
                                        onWeatherClick = { showCityDialog = true },
                                        onEmblemClick = { activeApp?.let(onLaunchApp) }
                                    )
                                    "music" -> StageMusicCard(
                                        mediaState = mediaState,
                                        onPrev = onMediaPrev,
                                        onPlayPause = onMediaPlayPause,
                                        onNext = onMediaNext,
                                        onSeekTo = onMediaSeek,
                                        onOpenModal = { showNowPlayingDialog = true }
                                    )
                                    "timer" -> StageTimerCard(
                                        remainingSec = timerRemainingSec,
                                        totalSec = timerTotalSec,
                                        isRunning = timerRunning,
                                        onDigitsClick = { showTimerDialog = true },
                                        onToggleRun = onTimerToggle,
                                        onAddMinute = onTimerAddMinute,
                                        onReset = onTimerReset
                                    )
                                    "notif" -> StageNotifCard(
                                        notifications = notifications,
                                        pinnedApps = state.pinnedNotifApps,
                                        iconCache = iconCache,
                                        iconStyle = state.iconStyle,
                                        permissionGranted = notifPermissionGranted,
                                        onOpenHub = onOpenNotifHub,
                                        onRequestPermission = onOpenNotifPermission
                                    )
                                    "note" -> StageNoteCard(
                                        note = state.quickNote,
                                        onEdit = { showNoteDialog = true }
                                    )
                                    "widget" -> StageCustomWidgetCard(
                                        customWidgetId = state.customWidgetId,
                                        customWidgetView = customWidgetView,
                                        onPickWidget = onPickCustomWidget
                                    )
                                    else -> Stage3DSpinningAppEmblem(
                                        timeText = timeText,
                                        dateText = dateText,
                                        weather = weather,
                                        batteryPct = batteryPct,
                                        activeApp = activeApp,
                                        activeIcon = activeApp?.let { iconCache[it.packageName] },
                                        iconStyle = state.iconStyle,
                                        onWeatherClick = { showCityDialog = true },
                                        onEmblemClick = { activeApp?.let(onLaunchApp) }
                                    )
                                }
                            }
                        }
                    }
                }

                // ============================================================
                // 2. FLUSH 64dp 3-SLICE S-BAR ("menu") SEAMLESSLY BELOW STAGE
                // ============================================================
                Slid3SwooshBar(
                    title = "menu",
                    presetId = state.presetId,
                    onOpenHub = onOpenNotifHub,
                    onOpenSearch = onOpenSearch,
                    onOpenSettings = onOpenSettings
                )
            }

            // Compact 1-tap Setup Banner (Default Home Launcher or Notif Permission)
            if (!isDefaultLauncher || !notifPermissionGranted) {
                val bannerText = if (!isDefaultLauncher) {
                    "SLID3 belum jadi Home Launcher utama"
                } else {
                    "Akses Notifikasi belum aktif"
                }
                val bannerAction = if (!isDefaultLauncher) onOpenHomeRoleSettings else onOpenNotifPermission
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pal.orange.copy(alpha = 0.95f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .clickable(onClick = bannerAction)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = bannerText,
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "ATUR",
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(pal.navyDeep.copy(alpha = 0.78f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // ============================================================
            // 3. FULL-HEIGHT HOME DIAL LIST WITH LIVE VERTICAL SCRUB (1:1 HTML)
            // ============================================================
            val dialApps = remember(favoriteApps) { favoriteApps.take(7) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding()
                    .pointerInput(dialApps) {
                        // Conflict-free Home Dial Vertical Scrub (rows) vs Empty-Space Pull Down (Control Center)
                        val rowHeightPx = with(density) { 57.dp.toPx() }
                        val topPadPx = with(density) { 8.dp.toPx() }
                        val downThresholdPx = with(density) { 56.dp.toPx() }
                        val dialBottomPx = topPadPx + dialApps.size * rowHeightPx

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startedInDial = dialApps.isNotEmpty() && down.position.y >= topPadPx && down.position.y <= dialBottomPx
                            var totalX = 0f
                            var totalY = 0f
                            var prevPos = down.position
                            var scrubbed = false
                            var lastIdx = safeDialIdx

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val dx = change.position.x - prevPos.x
                                val dy = change.position.y - prevPos.y
                                prevPos = change.position
                                totalX += dx
                                totalY += dy

                                // Let horizontal gestures pass to MainActivity for All Apps / Hub Peek
                                if (!scrubbed && abs(totalX) > 16f && abs(totalX) > abs(totalY) * 1.15f) {
                                    break
                                }
                                if (startedInDial && abs(totalY) > 12f) {
                                    scrubbed = true
                                    change.consume()
                                    val idx = ((change.position.y - topPadPx) / rowHeightPx)
                                        .toInt()
                                        .coerceIn(0, dialApps.lastIndex)
                                    if (idx != lastIdx) {
                                        lastIdx = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onActiveDialIdxChange(idx)
                                    }
                                } else if (!startedInDial && totalY > 12f && abs(totalY) > abs(totalX)) {
                                    change.consume()
                                }
                            }
                            if (!startedInDial && totalY > downThresholdPx && abs(totalY) > abs(totalX)) {
                                onPullControlCenter()
                            }
                        }
                    }
            ) {
                if (dialApps.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize().padding(24.dp)
                    ) {
                        Text(
                            text = "BELUM ADA FAVORIT",
                            color = Color.White,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.orange)
                                .clickable(onClick = onOpenAllApps)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "BUKA ALL APPS",
                                color = Color.White,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 14.dp)
                    ) {
                        dialApps.forEachIndexed { idx, app ->
                            val isActive = idx == safeDialIdx
                            val dist = abs(idx - safeDialIdx)
                            val waveShiftDp by animateDpAsState(
                                targetValue = when {
                                    isActive -> 12.dp
                                    dist == 1 -> 22.dp
                                    else -> 18.dp
                                },
                                animationSpec = spring(stiffness = 460f, dampingRatio = 0.82f),
                                label = "waveShift"
                            )
                            val unread = notifCounts[app.packageName] ?: 0
                            val latestNotif = remember(notifications, app.packageName) {
                                notifications.firstOrNull { it.packageName == app.packageName }
                            }
                            // 1:1 HTML .brc-navi-row pill shape flush to right (or left in left-handed mode)
                            val rowShape = if (state.leftHanded) {
                                RoundedCornerShape(topEnd = 999.dp, bottomEnd = 999.dp)
                            } else {
                                RoundedCornerShape(topStart = 999.dp, bottomStart = 999.dp)
                            }
                            val activeBrush = Brush.horizontalGradient(
                                colors = listOf(pal.cobalt.copy(alpha = 0.94f), pal.surfaceCard.copy(alpha = 0.94f))
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = if (state.leftHanded) 0.dp else waveShiftDp,
                                        end = if (state.leftHanded) waveShiftDp else 0.dp
                                    )
                                    .height(50.dp)
                                    .clip(rowShape)
                                    .then(
                                        if (isActive) {
                                            Modifier
                                                .background(activeBrush)
                                                .border(1.dp, Color.White.copy(alpha = 0.28f), rowShape)
                                        } else {
                                            Modifier.background(Color.Transparent)
                                        }
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (idx != safeDialIdx) {
                                                onActiveDialIdxChange(idx)
                                            }
                                            onLaunchApp(app)
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onActiveDialIdxChange(idx)
                                            onAppLongPress(app)
                                        }
                                    )
                            ) {
                                // Aqua top-half sheen on active pill (1:1 HTML)
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(0.48f)
                                            .align(Alignment.TopCenter)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.02f))
                                                )
                                            )
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 16.dp, end = 14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box {
                                            Slid3AppIcon(
                                                bitmap = iconCache[app.packageName],
                                                fallbackLetter = app.label,
                                                iconStyle = state.iconStyle,
                                                size = 32.dp
                                            )
                                            if (unread > 0) {
                                                // Pulsing red LED dot (.brc-notif-dot)
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 2.dp, y = (-2).dp)
                                                        .scale(ledScale)
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.radialGradient(
                                                                listOf(Color(0xFFFF8A80), Color(0xFFFF3B30), Color(0xFFC81E1E))
                                                            )
                                                        )
                                                        .border(1.6.dp, Color.White, CircleShape)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.label.lowercase(),
                                                color = Color.White,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp,
                                                letterSpacing = 0.6.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (latestNotif != null) {
                                                Text(
                                                    text = "${latestNotif.sender}: ${latestNotif.text}",
                                                    color = if (isActive) Color(0xFFDBEAFE) else Color(0xFFFDE68A),
                                                    fontSize = 10.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (unread > 0) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (isActive) Color.White.copy(alpha = 0.25f) else pal.orange.copy(alpha = 0.92f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = unread.toString(),
                                                    color = Color.White,
                                                    fontFamily = pal.displayFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        if (isActive) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = pal.orange,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.width(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Left-Edge 3dp Glowing Notif Peek Indicator (#home-notif-edge-glow)
        if (notifications.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(3.dp)
                    .fillMaxHeight(0.36f)
                    .alpha(edgeGlowAlpha)
                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xFFFBBF24), pal.orange, Color(0xFFFBBF24), Color.Transparent)
                        )
                    )
            )
        }
    }

    // DIALOGS (ZERO PRESETS FOR TIMER, ZERO EMOJIS)
    if (showTimerDialog) {
        CustomTimerDialog(
            initialTotalSec = state.timerDefaultSec,
            onDismiss = { showTimerDialog = false },
            onConfirm = { newSec ->
                onSaveTimerDefault(newSec)
                showTimerDialog = false
            }
        )
    }

    if (showNoteDialog) {
        QuickNoteDialog(
            initialNote = state.quickNote,
            onDismiss = { showNoteDialog = false },
            onSave = { text ->
                onSaveQuickNote(text)
                showNoteDialog = false
            }
        )
    }

    if (showCityDialog) {
        WeatherCityDialog(
            initialCity = state.weatherCity,
            weather = weather,
            onDismiss = { showCityDialog = false },
            onRefresh = {
                onRefreshWeather()
                showCityDialog = false
            },
            onSave = { newCity ->
                onSaveWeatherCity(newCity)
                showCityDialog = false
            }
        )
    }

    if (showNowPlayingDialog) {
        NowPlayingModal(
            mediaState = mediaState,
            onPrev = onMediaPrev,
            onPlayPause = onMediaPlayPause,
            onNext = onMediaNext,
            onSeekTo = onMediaSeek,
            onOpenMusicApp = {
                showNowPlayingDialog = false
                onOpenMusicApp()
            },
            onDismiss = { showNowPlayingDialog = false }
        )
    }
}

/**
 * 1:1 HTML .brc-spin-emblem:
 * Continuously spins the ACTIVE FOCUSED APP'S REAL ICON in 3D Y-axis (0 -> 360deg, 5200ms)
 * with 3 cel-shaded depth layers + upside-down mirror reflection + glowing oval floor shadow.
 */
@Composable
private fun Stage3DSpinningAppEmblem(
    timeText: String,
    dateText: String,
    weather: WeatherInfo,
    batteryPct: Int,
    activeApp: AppEntry?,
    activeIcon: ImageBitmap?,
    iconStyle: IconStyleMode,
    onWeatherClick: () -> Unit,
    onEmblemClick: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    val infinite = rememberInfiniteTransition(label = "spin3dApp")
    val spinAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "emblemRotY"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = timeText,
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 38.sp,
                letterSpacing = 1.5.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable(onClick = onWeatherClick)
            ) {
                Text(
                    text = dateText,
                    color = pal.accent2,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp
                )
                Slid3WeatherIcon(weatherCode = weather.weatherCode, size = 14.dp)
                Text(
                    text = "${weather.tempC}°C",
                    color = Color(0xFFFDE68A),
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                )
                Text(
                    text = "$batteryPct%",
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }

        // Right: Continuous 3D Y-Axis Spinning Active App Icon + Mirror Reflection + Floor Glow
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(92.dp)
                .clickable(onClick = onEmblemClick)
        ) {
            // Glowing oval floor shadow
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(64.dp)
                    .height(14.dp)
            ) {
                drawOval(
                    brush = Brush.radialGradient(listOf(pal.orange.copy(alpha = 0.58f), Color.Transparent)),
                    size = size
                )
            }

            // Mirror floor reflection
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-2).dp)
                    .alpha(0.24f)
                    .graphicsLayer {
                        scaleY = -0.45f
                        rotationY = spinAngle
                        cameraDistance = 12f * density
                    }
            ) {
                Slid3AppIcon(
                    bitmap = activeIcon,
                    fallbackLetter = activeApp?.label ?: "S",
                    iconStyle = iconStyle,
                    size = 44.dp
                )
            }

            // 3 cel-shaded depth layers behind front spinning app icon
            for (layer in 3 downTo 1) {
                Box(
                    modifier = Modifier
                        .offset(x = (layer * 1.8f).dp, y = (layer * 1.2f - 6f).dp)
                        .graphicsLayer {
                            rotationY = spinAngle
                            cameraDistance = 12f * density
                        }
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when (layer) {
                                3 -> pal.navyDeep
                                2 -> pal.cobalt
                                else -> pal.orange
                            }.copy(alpha = 0.85f)
                        )
                )
            }

            // Front Spinning Active App Icon
            Box(
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .graphicsLayer {
                        rotationY = spinAngle
                        cameraDistance = 12f * density
                    }
            ) {
                Slid3AppIcon(
                    bitmap = activeIcon,
                    fallbackLetter = activeApp?.label ?: "S",
                    iconStyle = iconStyle,
                    size = 54.dp
                )
            }
        }
    }
}

private fun formatMediaMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", m, s)
}

@Composable
private fun StageMusicCard(
    mediaState: MediaTrackState,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenModal: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    val discAngle = remember { Animatable(0f) }
    LaunchedEffect(mediaState.isPlaying) {
        while (mediaState.isPlaying) {
            val next = (discAngle.value + 360f)
            discAngle.animateTo(next, tween(4200, easing = LinearEasing))
            discAngle.snapTo(discAngle.value % 360f)
        }
    }
    val eqInfinite = rememberInfiniteTransition(label = "eqAnim")
    val eqPhase by eqInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "eqPhase"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenModal)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(pal.cobalt)
                .border(2.dp, pal.accent2, CircleShape)
                .rotate(discAngle.value)
        ) {
            if (mediaState.albumArt != null) {
                Image(
                    bitmap = mediaState.albumArt,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.Album, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(pal.navyDeep)
                    .border(1.5.dp, Color.White, CircleShape)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = mediaState.title,
                    color = Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                // 6-bar inline EQ (.music-inline-eq)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.height(12.dp).padding(start = 6.dp)
                ) {
                    for (b in 0 until 6) {
                        val hFrac = if (mediaState.isPlaying) {
                            (0.28f + 0.72f * abs(kotlin.math.sin((eqPhase + b * 0.85f).toDouble())).toFloat())
                        } else {
                            0.22f
                        }
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .fillMaxHeight(hFrac)
                                .clip(RoundedCornerShape(1.dp))
                                .background(if (mediaState.isPlaying) pal.accent2 else Color.White.copy(alpha = 0.35f))
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = mediaState.artist,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (mediaState.durationMs > 0L) {
                    Text(
                        text = "${formatMediaMs(mediaState.positionMs)} / ${formatMediaMs(mediaState.durationMs)}",
                        color = pal.accent2.copy(alpha = 0.85f),
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .pointerInput(mediaState.durationMs) {
                        detectTapGestures { offset ->
                            if (mediaState.durationMs > 0L && size.width > 0) {
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                onSeekTo((mediaState.durationMs * frac).toLong())
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(mediaState.progressFraction.coerceIn(0f, 1f))
                        .background(Brush.horizontalGradient(listOf(pal.accent2, pal.orange)))
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportIconBtn(Icons.Rounded.SkipPrevious, "Sebelumnya", onClick = onPrev)
                TransportIconBtn(
                    icon = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    desc = if (mediaState.isPlaying) "Jeda" else "Putar",
                    highlighted = true,
                    onClick = onPlayPause
                )
                TransportIconBtn(Icons.Rounded.SkipNext, "Berikutnya", onClick = onNext)
            }
        }
    }
}

@Composable
private fun TransportIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 34.dp, height = 26.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (highlighted) pal.orange else pal.cobalt)
            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
    ) {
        Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

/** Direct Custom Timer Card: NO presets, tap digits directly to customize duration */
@Composable
private fun StageTimerCard(
    remainingSec: Int,
    totalSec: Int,
    isRunning: Boolean,
    onDigitsClick: () -> Unit,
    onToggleRun: () -> Unit,
    onAddMinute: () -> Unit,
    onReset: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    val mins = remainingSec / 60
    val secs = remainingSec % 60
    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
    val denom = totalSec.coerceAtLeast(remainingSec).coerceAtLeast(1)
    val frac = (remainingSec.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
    val pulse by rememberInfiniteTransition(label = "timerPulse").animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "timerDotAlpha"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background((if (isRunning) Color(0xFF4ADE80) else pal.orange).copy(alpha = if (isRunning) pulse else 0.85f))
                )
                Text(
                    text = formatted,
                    color = if (isRunning) pal.accent2 else Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 34.sp,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onDigitsClick)
                        .padding(end = 6.dp)
                )
            }
            Text(
                text = if (isRunning) "TIMER AKTIF · Ketuk angka ubah" else "Ketuk angka untuk ubah",
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 9.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac)
                        .background(Brush.horizontalGradient(listOf(pal.accent2, pal.orange)))
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isRunning) pal.orange else pal.cobalt)
                    .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleRun)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(pal.navyBg)
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onAddMinute)
                    .padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Text("+1M", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(pal.navyBg)
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onReset)
                    .padding(horizontal = 7.dp, vertical = 7.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = Color.White, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun StageNotifCard(
    notifications: List<NotifItem>,
    pinnedApps: Set<String>,
    iconCache: Map<String, ImageBitmap>,
    iconStyle: IconStyleMode,
    permissionGranted: Boolean,
    onOpenHub: () -> Unit,
    onRequestPermission: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    val pulse by rememberInfiniteTransition(label = "notifLive").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "notifLiveDot"
    )
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (permissionGranted) onOpenHub() else onRequestPermission() }
    ) {
        if (!permissionGranted) {
            Text(
                text = "IZINKAN AKSES NOTIFIKASI",
                color = pal.orange,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 13.sp
            )
            Text(
                text = "Ketuk untuk mengaktifkan Hub Notifikasi real-time.",
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 11.sp
            )
        } else if (notifications.isEmpty()) {
            Text(
                text = "ALL CLEAR // NO SIGNAL",
                color = pal.accent2,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 14.sp
            )
            Text(
                text = "Geser kanan dari Home untuk Hub Peek atau Notif Hub.",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp
            )
        } else {
            val latest = remember(notifications, pinnedApps) {
                notifications.firstOrNull { it.packageName in pinnedApps } ?: notifications.first()
            }
            val isPinned = latest.packageName in pinnedApps
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Slid3AppIcon(
                    bitmap = iconCache[latest.packageName],
                    fallbackLetter = latest.appName,
                    iconStyle = iconStyle,
                    size = 42.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(pal.accent2.copy(alpha = pulse))
                        )
                        Text(
                            text = if (isPinned) "★ LIVE · ${latest.appName.uppercase()}" else "LIVE · ${latest.appName.uppercase()}",
                            color = pal.accent2,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = latest.timeLabel,
                            color = Color.White.copy(alpha = 0.6f),
                            fontFamily = pal.displayFont,
                            fontSize = 9.sp
                        )
                    }
                    Text(
                        text = latest.sender,
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = latest.text,
                        color = Color.White.copy(alpha = 0.84f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (latest.replyIntent != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(pal.orange)
                            .clickable(onClick = onOpenHub)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("BALAS", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StageNoteCard(
    note: String,
    onEdit: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(pal.cobalt.copy(alpha = 0.72f))
                .border(1.dp, pal.accent2.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
        ) {
            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = pal.accent2, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF34D399)))
                Text(
                    text = "CATATAN CEPAT",
                    color = pal.accent2,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = note.ifBlank { "Ketuk untuk menulis catatan cepat..." },
                color = Color.White,
                fontSize = 12.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(pal.cobalt)
                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("EDIT", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        }
    }
}

/** Clean 4x1 Custom Widget Slot: zero buttons on Stage once mounted */
@Composable
private fun StageCustomWidgetCard(
    customWidgetId: Int,
    customWidgetView: AppWidgetHostView?,
    onPickWidget: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    if (customWidgetId >= 0 && customWidgetView != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
        ) {
            AndroidView(
                factory = { customWidgetView },
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clickable(onClick = onPickWidget)
        ) {
            Icon(Icons.Rounded.Widgets, contentDescription = null, tint = pal.accent2, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "+ PILIH WIDGET 4x1",
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 12.sp
            )
            Text(
                text = "Khusus 1 baris (4x1). Ubah atau hapus via Pengaturan.",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 9.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CustomTimerDialog(
    initialTotalSec: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val pal = LocalSlid3Palette.current
    var minsStr by remember { mutableStateOf((initialTotalSec / 60).toString()) }
    var secsStr by remember { mutableStateOf((initialTotalSec % 60).toString().padStart(2, '0')) }

    fun parsedMins(): Int = (minsStr.toIntOrNull() ?: 0).coerceIn(0, 180)
    fun parsedSecs(): Int = (secsStr.toIntOrNull() ?: 0).coerceIn(0, 59)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(pal.navyDeep)
                .border(2.dp, pal.accent2, RoundedCornerShape(10.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "ATUR TIMER",
                color = pal.accent2,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 15.sp,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TimerNumberStepper(
                    label = "MENIT",
                    valueText = minsStr,
                    onValueChange = { minsStr = it.filter(Char::isDigit).take(3) },
                    onMinus = { minsStr = (parsedMins() - 1).coerceAtLeast(0).toString() },
                    onPlus = { minsStr = (parsedMins() + 1).coerceAtMost(180).toString() },
                    modifier = Modifier.weight(1f)
                )
                Text(":", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 26.sp)
                TimerNumberStepper(
                    label = "DETIK",
                    valueText = secsStr,
                    onValueChange = { secsStr = it.filter(Char::isDigit).take(2) },
                    onMinus = { secsStr = (parsedSecs() - 5).coerceAtLeast(0).toString().padStart(2, '0') },
                    onPlus = { secsStr = (parsedSecs() + 5).coerceAtMost(59).toString().padStart(2, '0') },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.navyBg)
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("BATAL", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.orange)
                        .clickable { onConfirm((parsedMins() * 60 + parsedSecs()).coerceIn(10, 10800)) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("SIMPAN", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun TimerNumberStepper(
    label: String,
    valueText: String,
    onValueChange: (String) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(label, color = Color.White.copy(alpha = 0.72f), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        Spacer(modifier = Modifier.height(4.dp))
        BasicTextField(
            value = valueText,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(pal.accent2),
            textStyle = TextStyle(
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(pal.cobalt.copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                .padding(vertical = 8.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(pal.navyBg)
                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onMinus)
                    .padding(vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Kurang", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(pal.navyBg)
                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onPlus)
                    .padding(vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun QuickNoteDialog(
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val pal = LocalSlid3Palette.current
    var text by remember { mutableStateOf(initialNote) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(pal.navyDeep)
                .border(2.dp, pal.accent2, RoundedCornerShape(10.dp))
                .padding(16.dp)
        ) {
            Text("CATATAN CEPAT", color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(10.dp))
            BasicTextField(
                value = text,
                onValueChange = { text = it.take(240) },
                cursorBrush = SolidColor(pal.accent2),
                textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(pal.navyBg)
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(10.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.navyBg)
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("BATAL", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.orange)
                        .clickable { onSave(text.trim()) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("SIMPAN", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun WeatherCityDialog(
    initialCity: String,
    weather: WeatherInfo,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onSave: (String) -> Unit
) {
    val pal = LocalSlid3Palette.current
    var city by remember { mutableStateOf(initialCity) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(pal.navyDeep)
                .border(2.dp, pal.accent2, RoundedCornerShape(10.dp))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("ATUR KOTA CUACA", color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 15.sp)
                Text(
                    text = if (weather.isLive) "LIVE" else "CACHE",
                    color = if (weather.isLive) pal.ink else Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (weather.isLive) pal.accent2 else pal.cobalt)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${weather.cityName} · ${weather.tempC}°C · ${weather.condition} · Lembap ${weather.humidity}%",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            BasicTextField(
                value = city,
                onValueChange = { city = it.take(48) },
                singleLine = true,
                cursorBrush = SolidColor(pal.accent2),
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(pal.navyBg)
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(10.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.cobalt)
                        .border(1.dp, pal.accent2.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onRefresh)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text("SEGAR", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.navyBg)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("BATAL", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.orange)
                            .clickable { onSave(city.trim().ifBlank { "Padang" }) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("SIMPAN", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingModal(
    mediaState: MediaTrackState,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenMusicApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    val discAngle = remember { Animatable(0f) }
    LaunchedEffect(mediaState.isPlaying) {
        while (mediaState.isPlaying) {
            discAngle.animateTo(discAngle.value + 360f, tween(4200, easing = LinearEasing))
            discAngle.snapTo(discAngle.value % 360f)
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(pal.navyDeep)
                .border(2.dp, pal.accent2, RoundedCornerShape(12.dp))
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("SEDANG DIPUTAR", color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 13.sp, letterSpacing = 1.4.sp)
                Text(
                    text = if (mediaState.isPlaying) "PLAYING" else "PAUSED",
                    color = if (mediaState.isPlaying) pal.ink else Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (mediaState.isPlaying) pal.accent2 else pal.cobalt)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(pal.cobalt)
                    .border(2.5.dp, pal.orange, CircleShape)
                    .rotate(discAngle.value)
            ) {
                if (mediaState.albumArt != null) {
                    Image(bitmap = mediaState.albumArt, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.Album, contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(pal.navyDeep)
                        .border(2.dp, Color.White, CircleShape)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(mediaState.title, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(mediaState.artist, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .pointerInput(mediaState.durationMs) {
                        detectTapGestures { offset ->
                            if (mediaState.durationMs > 0L && size.width > 0) {
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                onSeekTo((mediaState.durationMs * frac).toLong())
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(mediaState.progressFraction.coerceIn(0f, 1f))
                        .background(Brush.horizontalGradient(listOf(pal.accent2, pal.orange)))
                )
            }
            if (mediaState.durationMs > 0L) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Text(formatMediaMs(mediaState.positionMs), color = pal.accent2, fontFamily = pal.displayFont, fontSize = 10.sp)
                    Text(formatMediaMs(mediaState.durationMs), color = Color.White.copy(alpha = 0.65f), fontFamily = pal.displayFont, fontSize = 10.sp)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TransportIconBtn(Icons.Rounded.SkipPrevious, "Sebelumnya", onClick = onPrev)
                TransportIconBtn(if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Putar/Jeda", highlighted = true, onClick = onPlayPause)
                TransportIconBtn(Icons.Rounded.SkipNext, "Berikutnya", onClick = onNext)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.cobalt)
                        .clickable(onClick = onOpenMusicApp)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("BUKA PEMUTAR", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.navyBg)
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("TUTUP", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                }
            }
        }
    }
}
