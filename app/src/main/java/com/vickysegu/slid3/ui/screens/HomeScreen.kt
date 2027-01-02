package com.vickysegu.slid3.ui.screens

import android.appwidget.AppWidgetHostView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: LauncherStateData,
    favoriteApps: List<AppEntry>,
    iconCache: Map<String, androidx.compose.ui.graphics.ImageBitmap>,
    notifCounts: Map<String, Int>,
    notifications: List<NotifItem>,
    notifPermissionGranted: Boolean,
    mediaState: MediaTrackState,
    weather: WeatherInfo,
    batteryPct: Int,
    customWidgetView: AppWidgetHostView?,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenNotifHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifPermission: () -> Unit,
    onStageIndexChange: (Int) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onOpenMusicApp: () -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onSaveWeatherCity: (String) -> Unit,
    onSaveTimerDefault: (Int) -> Unit,
    onPickCustomWidget: () -> Unit,
    onPullControlCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    // Live clock ticking every second
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val timeText = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs)) }
    val secText = remember(nowMs) { SimpleDateFormat("ss", Locale.getDefault()).format(Date(nowMs)) }
    val dateText = remember(nowMs) {
        SimpleDateFormat("EEE, dd MMM", Locale("id", "ID")).format(Date(nowMs)).uppercase()
    }

    // Active timer runtime state
    var timerRemainingSec by remember(state.timerDefaultSec) { mutableIntStateOf(state.timerDefaultSec) }
    var timerRunning by remember { mutableStateOf(false) }
    LaunchedEffect(timerRunning) {
        while (timerRunning && timerRemainingSec > 0) {
            delay(1000L)
            timerRemainingSec = (timerRemainingSec - 1).coerceAtLeast(0)
            if (timerRemainingSec == 0) {
                timerRunning = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    // Active dialogs
    var showTimerDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showCityDialog by remember { mutableStateOf(false) }
    var showNowPlayingDialog by remember { mutableStateOf(false) }

    // Home Dial active focus index & one-thumb scrub state
    var activeDialIdx by remember { mutableIntStateOf(0) }
    var isScrubbingDial by remember { mutableStateOf(false) }
    var dialContainerHeightPx by remember { mutableIntStateOf(1) }

    val activeStageCards = remember(state.stageWidgets) {
        state.stageWidgets.ifEmpty { listOf("music", "clock", "timer", "notif", "note", "widget") }
    }
    val safeStageIdx = state.stageWidgetIndex.coerceIn(0, (activeStageCards.size - 1).coerceAtLeast(0))
    val currentCardId = activeStageCards[safeStageIdx]

    Column(modifier = modifier.fillMaxSize()) {
        // ============================================================
        // 1. FULL-BLEED HERO STAGE (Clock/Weather + Active Stage Card)
        // ============================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(238.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            pal.navyDeep.copy(alpha = 0.86f),
                            pal.cobalt.copy(alpha = 0.42f),
                            pal.navyDeep.copy(alpha = 0.92f)
                        )
                    )
                )
                .statusBarsPadding()
                .pointerInput(activeStageCards, safeStageIdx) {
                    val horizThresholdPx = with(density) { 42.dp.toPx() }
                    var accumX = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { accumX = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            accumX += dragAmount
                        },
                        onDragEnd = {
                            if (accumX < -horizThresholdPx) {
                                val next = (safeStageIdx + 1) % activeStageCards.size
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStageIndexChange(next)
                            } else if (accumX > horizThresholdPx) {
                                val prev = if (safeStageIdx - 1 < 0) activeStageCards.lastIndex else safeStageIdx - 1
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStageIndexChange(prev)
                            }
                            accumX = 0f
                        }
                    )
                }
                .pointerInput(Unit) {
                    val downThresholdPx = with(density) { 72.dp.toPx() }
                    var accumY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { accumY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            accumY += dragAmount
                        },
                        onDragEnd = {
                            if (accumY > downThresholdPx) {
                                onPullControlCenter()
                            }
                            accumY = 0f
                        }
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 26.dp)
            ) {
                // Top Telemetry Row: Date + Weather Pill + Battery
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = dateText,
                            color = Color.White.copy(alpha = 0.86f),
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                        // Interactive Weather Pill (ZERO emojis)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(pal.navyDeep.copy(alpha = 0.72f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                .clickable { showCityDialog = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Slid3WeatherIcon(weatherCode = weather.weatherCode, size = 14.dp)
                            Text(
                                text = "${weather.tempC}°C ${weather.cityName.uppercase()}",
                                color = Color.White,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Battery & Stage Card Dots
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryStd,
                                contentDescription = null,
                                tint = pal.accent2,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$batteryPct%",
                                color = pal.accent2,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Active Hero Stage Card Content
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    when (currentCardId) {
                        "clock" -> Stage3DSpinningEmblemCard(
                            timeText = timeText,
                            secText = secText,
                            weather = weather,
                            onWeatherClick = { showCityDialog = true }
                        )
                        "music" -> StageMusicCard(
                            mediaState = mediaState,
                            onPrev = onMediaPrev,
                            onPlayPause = onMediaPlayPause,
                            onNext = onMediaNext,
                            onOpenModal = { showNowPlayingDialog = true }
                        )
                        "timer" -> StageTimerCard(
                            remainingSec = timerRemainingSec,
                            defaultSec = state.timerDefaultSec,
                            isRunning = timerRunning,
                            onDigitsClick = { showTimerDialog = true },
                            onToggleRun = {
                                if (timerRemainingSec == 0) timerRemainingSec = state.timerDefaultSec
                                timerRunning = !timerRunning
                            },
                            onAddMinute = {
                                timerRemainingSec = (timerRemainingSec + 60).coerceAtMost(10800)
                            },
                            onReset = {
                                timerRunning = false
                                timerRemainingSec = state.timerDefaultSec
                            }
                        )
                        "notif" -> StageNotifCard(
                            notifications = notifications,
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
                        else -> Stage3DSpinningEmblemCard(
                            timeText = timeText,
                            secText = secText,
                            weather = weather,
                            onWeatherClick = { showCityDialog = true }
                        )
                    }
                }

                // Stage Card Indicator Dots (tappable)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    activeStageCards.forEachIndexed { idx, _ ->
                        val selected = idx == safeStageIdx
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(if (selected) 18.dp else 6.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (selected) pal.orange else Color.White.copy(alpha = 0.35f))
                                .clickable { onStageIndexChange(idx) }
                        )
                    }
                }
            }
        }

        // ============================================================
        // 2. OVERLAPPING -22dp 3-SLICE S-BAR ("menu") + PRESET ORNAMENT
        // ============================================================
        Slid3SwooshBar(
            title = "menu",
            presetId = state.presetId,
            onOpenHub = onOpenNotifHub,
            onOpenSearch = onOpenSearch,
            onOpenSettings = onOpenSettings,
            modifier = Modifier.offset(y = (-22).dp)
        )

        // ============================================================
        // 3. ONE-THUMB HOME DIAL LIST (Flush-Right Rounded-Left Rows)
        // ============================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .offset(y = (-14).dp)
                .onSizeChanged { dialContainerHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(favoriteApps) {
                    if (favoriteApps.isEmpty()) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isScrubbingDial = true
                            val idx = ((offset.y / dialContainerHeightPx.toFloat()) * favoriteApps.size)
                                .toInt()
                                .coerceIn(0, favoriteApps.lastIndex)
                            if (idx != activeDialIdx) {
                                activeDialIdx = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onVerticalDrag = { change, _ ->
                            val idx = ((change.position.y / dialContainerHeightPx.toFloat()) * favoriteApps.size)
                                .toInt()
                                .coerceIn(0, favoriteApps.lastIndex)
                            if (idx != activeDialIdx) {
                                activeDialIdx = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            if (isScrubbingDial && activeDialIdx in favoriteApps.indices) {
                                onLaunchApp(favoriteApps[activeDialIdx])
                            }
                            isScrubbingDial = false
                        },
                        onDragCancel = { isScrubbingDial = false }
                    )
                }
        ) {
            if (favoriteApps.isEmpty()) {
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
                            text = "BUKA SEMUA APLIKASI",
                            color = Color.White,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(favoriteApps, key = { _, app -> app.packageName }) { idx, app ->
                        val isActive = idx == activeDialIdx
                        val dist = kotlin.math.abs(idx - activeDialIdx)
                        val waveShiftDp by animateDpAsState(
                            targetValue = when {
                                isActive -> 0.dp
                                dist == 1 -> 12.dp
                                else -> 22.dp
                            },
                            animationSpec = spring(stiffness = 460f, dampingRatio = 0.82f),
                            label = "waveShift"
                        )
                        val unread = notifCounts[app.packageName] ?: 0
                        val rowShape = if (state.leftHanded) {
                            RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
                        } else {
                            RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                        }
                        val rowBg = if (isActive) pal.orange else pal.cobalt.copy(alpha = 0.92f)
                        val borderColor = if (isActive) Color.White else Color.White.copy(alpha = 0.34f)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (state.leftHanded) 0.dp else waveShiftDp,
                                    end = if (state.leftHanded) waveShiftDp else 0.dp
                                )
                                .height(50.dp)
                                .clip(rowShape)
                                .background(rowBg)
                                .border(if (isActive) 2.dp else 1.2.dp, borderColor, rowShape)
                                .combinedClickable(
                                    onClick = {
                                        activeDialIdx = idx
                                        onLaunchApp(app)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAppLongPress(app)
                                    }
                                )
                                .padding(horizontal = 14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Slid3AppIcon(
                                    bitmap = iconCache[app.packageName],
                                    fallbackLetter = app.label,
                                    iconStyle = state.iconStyle,
                                    size = 32.dp
                                )
                                Column {
                                    Text(
                                        text = app.label.uppercase(),
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = if (isActive) 15.sp else 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isActive) {
                                        Text(
                                            text = app.category,
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (unread > 0) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isActive) Color.White else pal.accent2)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = unread.toString(),
                                            color = pal.navyDeep,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = if (isActive) 1f else 0.55f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // 4. BOTTOM FLAT Y2K CONSOLE DECK
        // ============================================================
        Slid3FlatDeck {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                DeckActionChip(
                    icon = Icons.Rounded.Notifications,
                    label = "NOTIF",
                    badgeCount = notifications.size,
                    accent = pal.orange,
                    onClick = onOpenNotifHub
                )
                DeckActionChip(
                    icon = Icons.Rounded.Apps,
                    label = "ALL APPS",
                    badgeCount = 0,
                    accent = pal.cobalt,
                    onClick = onOpenAllApps
                )
                DeckActionChip(
                    icon = Icons.Rounded.Tune,
                    label = "STUDIO",
                    badgeCount = 0,
                    accent = pal.navyBg,
                    onClick = onOpenSettings
                )
            }
        }
    }

    // ============================================================
    // DIALOGS (ZERO PRESETS FOR TIMER, ZERO EMOJIS)
    // ============================================================
    if (showTimerDialog) {
        CustomTimerDialog(
            initialTotalSec = state.timerDefaultSec,
            onDismiss = { showTimerDialog = false },
            onConfirm = { newSec ->
                onSaveTimerDefault(newSec)
                timerRunning = false
                timerRemainingSec = newSec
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
            onDismiss = { showCityDialog = false },
            onSave = { city ->
                onSaveWeatherCity(city)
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
            onOpenMusicApp = {
                showNowPlayingDialog = false
                onOpenMusicApp()
            },
            onDismiss = { showNowPlayingDialog = false }
        )
    }
}

/**
 * 1:1 Continuous 3D Spinning Emblem Card (.brc-spin-emblem: 0 -> 360deg Y-axis, 5200ms linear infinite)
 * with 3 cel-shaded depth layers + glowing floor reflection.
 */
@Composable
private fun Stage3DSpinningEmblemCard(
    timeText: String,
    secText: String,
    weather: WeatherInfo,
    onWeatherClick: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    val infinite = rememberInfiniteTransition(label = "spin3d")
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
    ) {
        // Left: Large Y2K Digital Clock + Weather Condition
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeText,
                    color = Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 46.sp,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = ":$secText",
                    color = pal.accent2,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(bottom = 7.dp, start = 2.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable(onClick = onWeatherClick)
            ) {
                Text(
                    text = weather.condition.uppercase(),
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "RH ${weather.humidity}%",
                    color = pal.orange,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }

        // Right: Continuous 3D Y-Axis Spinning SLID3 Emblem + Floor Reflection
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(104.dp)
        ) {
            // Glowing oval floor reflection
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(74.dp)
                    .height(18.dp)
            ) {
                drawOval(
                    brush = Brush.radialGradient(
                        listOf(pal.orange.copy(alpha = 0.55f), Color.Transparent)
                    ),
                    size = size
                )
            }

            // 3 cel-shaded depth layers rotating together on Y-axis
            for (layer in 2 downTo 0) {
                val offsetX = (layer * 2.2f).dp
                val offsetY = (layer * 1.4f).dp
                val layerColor = when (layer) {
                    2 -> pal.navyDeep
                    1 -> pal.orange
                    else -> pal.accent2
                }
                Canvas(
                    modifier = Modifier
                        .size(78.dp)
                        .offset(x = offsetX, y = offsetY)
                        .graphicsLayer {
                            rotationY = spinAngle
                            cameraDistance = 12f * density
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.44f

                    // Outer chamfered octagon/hexagon ring
                    val hex = Path().apply {
                        for (i in 0 until 6) {
                            val rad = Math.toRadians((i * 60 - 30).toDouble())
                            val px = cx + (r * kotlin.math.cos(rad)).toFloat()
                            val py = cy + (r * kotlin.math.sin(rad)).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(hex, color = layerColor, style = Stroke(width = 3.2.dp.toPx()))

                    // Inner Kinetic SLID3 Lightning / Bolt Mark
                    val bolt = Path().apply {
                        moveTo(cx + r * 0.14f, cy - r * 0.58f)
                        lineTo(cx - r * 0.34f, cy + r * 0.06f)
                        lineTo(cx + r * 0.04f, cy + r * 0.06f)
                        lineTo(cx - r * 0.14f, cy + r * 0.58f)
                        lineTo(cx + r * 0.34f, cy - r * 0.06f)
                        lineTo(cx - r * 0.04f, cy - r * 0.06f)
                        close()
                    }
                    drawPath(bolt, color = if (layer == 0) Color.White else layerColor)
                }
            }
        }
    }
}

@Composable
private fun StageMusicCard(
    mediaState: MediaTrackState,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenModal: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    val infinite = rememberInfiniteTransition(label = "discSpin")
    val discAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "discRot"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(pal.navyDeep.copy(alpha = 0.78f))
            .border(1.5.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenModal)
            .padding(10.dp)
    ) {
        // Spinning MiniDisc
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(pal.cobalt)
                .border(2.dp, pal.accent2, CircleShape)
                .rotate(if (mediaState.isPlaying) discAngle else 0f)
        ) {
            if (mediaState.albumArt != null) {
                Image(
                    bitmap = mediaState.albumArt,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Album,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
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
            Text(
                text = "MINIDISC AUDIO",
                color = pal.accent2,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 1.sp
            )
            Text(
                text = mediaState.title,
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mediaState.artist,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(mediaState.progressFraction.coerceIn(0f, 1f))
                        .background(pal.orange)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            // Transport Pill (Material Vector Icons only)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportIconBtn(icon = Icons.Rounded.SkipPrevious, desc = "Sebelumnya", onClick = onPrev)
                TransportIconBtn(
                    icon = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    desc = if (mediaState.isPlaying) "Jeda" else "Putar",
                    highlighted = true,
                    onClick = onPlayPause
                )
                TransportIconBtn(icon = Icons.Rounded.SkipNext, desc = "Berikutnya", onClick = onNext)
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

/**
 * Direct Custom Timer Card: NO preset buttons, NO redundant ATUR button.
 * Tap the MM:SS digits directly to open the numeric custom duration dialog!
 */
@Composable
private fun StageTimerCard(
    remainingSec: Int,
    defaultSec: Int,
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
    val frac = if (defaultSec > 0) (remainingSec.toFloat() / defaultSec.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(pal.navyDeep.copy(alpha = 0.80f))
            .border(1.5.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = "KETUK ANGKA UNTUK ATUR TIMER",
            color = pal.accent2,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 1.sp
        )
        Text(
            text = formatted,
            color = if (isRunning) pal.accent2 else Color.White,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontSize = 40.sp,
            letterSpacing = 2.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onDigitsClick)
                .padding(horizontal = 12.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(frac)
                    .background(pal.orange)
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (isRunning) pal.orange else pal.cobalt)
                    .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                    .clickable(onClick = onToggleRun)
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isRunning) "JEDA" else "MULAI",
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(pal.navyBg)
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                    .clickable(onClick = onAddMinute)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "+1M",
                    color = Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(pal.navyBg)
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                    .clickable(onClick = onReset)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = Color.White, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun StageNotifCard(
    notifications: List<NotifItem>,
    permissionGranted: Boolean,
    onOpenHub: () -> Unit,
    onRequestPermission: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(pal.navyDeep.copy(alpha = 0.80f))
            .border(1.5.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
            .clickable { if (permissionGranted) onOpenHub() else onRequestPermission() }
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = pal.accent2, modifier = Modifier.size(15.dp))
                Text(
                    text = "PUSAT NOTIFIKASI",
                    color = pal.accent2,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            }
            Text(
                text = "${notifications.size} AKTIF",
                color = pal.orange,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (!permissionGranted) {
            Text(
                text = "Ketuk untuk mengaktifkan izin Akses Notifikasi agar pesan masuk tampil langsung di sini.",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 11.5.sp,
                maxLines = 2
            )
        } else if (notifications.isEmpty()) {
            Text(
                text = "KOTAK MASUK BERSIH",
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 14.sp
            )
            Text(
                text = "Geser ke kanan atau ketuk untuk membuka Hub Notifikasi.",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp
            )
        } else {
            val latest = notifications.first()
            Text(
                text = "${latest.appName.uppercase()} / ${latest.sender}",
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
                fontSize = 11.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StageNoteCard(
    note: String,
    onEdit: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(pal.navyDeep.copy(alpha = 0.80f))
            .border(1.5.dp, pal.accent2.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .clickable(onClick = onEdit)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = pal.accent2, modifier = Modifier.size(16.dp))
                Text(
                    text = "CATATAN CEPAT",
                    color = pal.accent2,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            }
            Text(
                text = "KETUK UBAH",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = note.ifBlank { "Ketuk untuk menulis catatan cepat..." },
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean 4x1 Custom Widget Slot:
 * When mounted (customWidgetId >= 0 && customWidgetView != null), renders ONLY the widget cleanly
 * with ZERO "GANTI WIDGET" or "HAPUS" buttons on the Stage!
 * Replacement/removal lives in Settings -> TATA LETAK.
 */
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
                .height(106.dp)
                .clip(RoundedCornerShape(10.dp))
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
                .height(106.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(pal.navyDeep.copy(alpha = 0.78f))
                .border(1.5.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                .clickable(onClick = onPickWidget)
                .padding(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = null,
                tint = pal.accent2,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "+ PILIH WIDGET 4x1",
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
            Text(
                text = "Khusus widget 1 baris (4x1). Ganti atau hapus via Pengaturan.",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DeckActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    badgeCount: Int,
    accent: Color,
    onClick: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent)
            .border(1.2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            color = Color.White,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontSize = 11.sp,
            letterSpacing = 0.8.sp
        )
        if (badgeCount > 0) {
            Text(
                text = badgeCount.toString(),
                color = pal.navyDeep,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                modifier = Modifier
                    .background(pal.accent2, RoundedCornerShape(3.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

/**
 * Direct Custom Timer Dialog (ZERO presets, direct Menit & Detik input + steppers)
 */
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
                // Menit Column
                TimerNumberStepper(
                    label = "MENIT",
                    valueText = minsStr,
                    onValueChange = { minsStr = it.filter(Char::isDigit).take(3) },
                    onMinus = { minsStr = (parsedMins() - 1).coerceAtLeast(0).toString() },
                    onPlus = { minsStr = (parsedMins() + 1).coerceAtMost(180).toString() },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ":",
                    color = Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp
                )
                // Detik Column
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth()
            ) {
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
                        .clickable {
                            val total = (parsedMins() * 60 + parsedSecs()).coerceIn(10, 10800)
                            onConfirm(total)
                        }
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
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.72f),
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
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
            Text(
                text = "CATATAN CEPAT",
                color = pal.accent2,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 15.sp
            )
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
    onDismiss: () -> Unit,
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
            Text(
                text = "ATUR KOTA CUACA",
                color = pal.accent2,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 15.sp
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
                        .clickable { onSave(city.trim().ifBlank { "Padang" }) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("SIMPAN", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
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
    onOpenMusicApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalSlid3Palette.current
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
            Text(
                text = "SEDANG DIPUTAR",
                color = pal.accent2,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 13.sp,
                letterSpacing = 1.4.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(pal.cobalt)
                    .border(2.5.dp, pal.orange, CircleShape)
            ) {
                if (mediaState.albumArt != null) {
                    Image(
                        bitmap = mediaState.albumArt,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Album, contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = mediaState.title,
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mediaState.artist,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TransportIconBtn(icon = Icons.Rounded.SkipPrevious, desc = "Sebelumnya", onClick = onPrev)
                TransportIconBtn(
                    icon = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    desc = if (mediaState.isPlaying) "Jeda" else "Putar",
                    highlighted = true,
                    onClick = onPlayPause
                )
                TransportIconBtn(icon = Icons.Rounded.SkipNext, desc = "Berikutnya", onClick = onNext)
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
