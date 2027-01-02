package com.vickysegu.slid3.ui.screens

import android.appwidget.AppWidgetHostView
import android.view.ViewGroup
import androidx.compose.animation.core.*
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
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.vickysegu.slid3.model.AppEntry
import com.vickysegu.slid3.model.LauncherStateData
import com.vickysegu.slid3.model.MediaTrackState
import com.vickysegu.slid3.model.NotifItem
import com.vickysegu.slid3.model.WeatherInfo
import com.vickysegu.slid3.ui.components.Slid3AppIcon
import com.vickysegu.slid3.ui.components.Slid3SwooshBar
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
    notifs: List<NotifItem>,
    weather: WeatherInfo,
    mediaState: MediaTrackState,
    notifListenerEnabled: Boolean,
    customWidgetView: AppWidgetHostView?,
    iconLoader: suspend (AppEntry) -> ImageBitmap?,
    animationsActive: Boolean,
    onCycleStageWidget: (Int) -> Unit,
    onOpenHub: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenNotif: (NotifItem) -> Unit,
    onOpenNotifListenerSettings: () -> Unit,
    onRefreshWeather: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onOpenMediaApp: () -> Unit,
    timerSec: Int,
    timerTotal: Int,
    timerRunning: Boolean,
    onTimerToggle: () -> Unit,
    onTimerAdjust: (Int) -> Unit,
    onTimerReset: () -> Unit,
    onTimerSetCustom: (Int) -> Unit,
    onUpdateQuickNote: (String) -> Unit,
    onPickCustomWidget: () -> Unit,
    onRemoveCustomWidget: () -> Unit,
    onScrubTick: () -> Unit = {}
) {
    val pal = LocalSlid3Palette.current
    val haptic = LocalHapticFeedback.current

    // Active Stage Widget list (respects Settings toggles, always at least 1 card)
    val enabledWidgets = remember(state.stageWidgets) {
        state.stageWidgets.ifEmpty { listOf("music", "clock", "timer", "notif", "note", "widget") }
    }
    val stageCount = enabledWidgets.size
    val stageIndex = ((state.stageWidgetIndex % stageCount) + stageCount) % stageCount
    val currentCardId = enabledWidgets[stageIndex]

    // Live auto-updating clock & date
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(animationsActive) {
        while (animationsActive) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val dateLabel = remember(nowMillis) {
        SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date(nowMillis)).uppercase()
    }
    val timeLabel = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }

    var activeFavIdx by remember { mutableIntStateOf(0) }
    val safeFavIdx = if (favoriteApps.isEmpty()) 0 else activeFavIdx.coerceIn(0, favoriteApps.lastIndex)
    val activeApp = favoriteApps.getOrNull(safeFavIdx)

    var activeAppIcon by remember(activeApp?.packageName, state.iconPackPackage) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(activeApp?.packageName, state.iconPackPackage) {
        activeAppIcon = if (activeApp != null) iconLoader(activeApp) else null
    }

    // Dialog states for Cyber-Timer & Quick Note (timer countdown itself is hoisted in MainActivity)
    var showTimerDialog by remember { mutableStateOf(false) }
    var editTimerMin by remember { mutableIntStateOf(state.timerDefaultSec / 60) }
    var editTimerSec by remember { mutableIntStateOf(state.timerDefaultSec % 60) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showNowPlayingDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf(state.quickNote) }

    // 3D Stage Flip Animation on card switch
    var flipTrigger by remember { mutableIntStateOf(0) }
    val flipAnim = remember { Animatable(0f) }
    LaunchedEffect(state.stageWidgetIndex, flipTrigger) {
        flipAnim.snapTo(-12f)
        flipAnim.animateTo(
            targetValue = 0f,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)
        )
    }

    // Ambient animations (auto-paused on ON_PAUSE)
    val inf = rememberInfiniteTransition(label = "stageAmbient")
    val discAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "discSpin"
    )
    val emblemFloatY by inf.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatY"
    )
    val eqPulse by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eqPulse"
    )

    val shadowOff = pal.hardShadowDp.coerceIn(0f, 6f).dp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ===== 1:1 FULL-BLEED HERO STAGE + OVERLAPPING 3-SLICE S-BAR =====
            Box(modifier = Modifier.fillMaxWidth()) {
                // Full-bleed Hero Stage (zero side margin, zero border-radius, zero corner brackets)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(pal.navyDeep, pal.navyBg.copy(alpha = 0.96f))
                            )
                        )
                        .statusBarsPadding()
                        .height(176.dp)
                        .graphicsLayer {
                            rotationY = flipAnim.value
                            cameraDistance = 16f * density
                        }
                        .pointerInput(stageIndex, stageCount) {
                            var totalDx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { totalDx = 0f },
                                onHorizontalDrag = { change, dragAmount -> change.consume(); totalDx += dragAmount },
                                onDragEnd = {
                                    if (totalDx < -36f) {
                                        flipTrigger++
                                        onCycleStageWidget(1)
                                    } else if (totalDx > 36f) {
                                        flipTrigger++
                                        onCycleStageWidget(-1)
                                    }
                                }
                            )
                        }
                ) {
                    // Subtle perspective floor grid inside Hero Stage
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridColor = pal.cobalt.copy(alpha = 0.30f)
                        val horizonY = size.height * 0.48f
                        for (i in 0..4) {
                            val y = horizonY + (size.height - horizonY) * (i / 4f)
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                        val cols = 6
                        for (i in 0..cols) {
                            val topX = size.width * (i / cols.toFloat())
                            val botX = (topX - size.width * 0.5f) * 1.65f + size.width * 0.5f
                            drawLine(gridColor, Offset(topX, horizonY), Offset(botX, size.height), 1.dp.toPx())
                        }
                    }

                    // Stage Content (bottom padding 34dp so overlapping S-Bar never covers controls!)
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 36.dp)
                    ) {
                        // Top Row: Kicker + Live Weather Chip + Stage Dots
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val kickerText = when (currentCardId) {
                                "music" -> if (mediaState.isPlaying) "NOW PLAYING · MINIDISC" else "MINIDISC · MEDIA"
                                "clock" -> (activeApp?.label?.uppercase() ?: "SLID3 DECK")
                                "timer" -> "LIVE · CYBER TIMER"
                                "notif" -> "★ LIVE SIGNAL [${notifs.size}]"
                                "note" -> "WIDGET SLOT · CATATAN"
                                else -> "CUSTOM WIDGET"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (currentCardId == "notif") pal.orange else pal.accent2)
                                )
                                Text(
                                    text = kickerText,
                                    color = if (currentCardId == "notif") pal.orange else pal.accent2,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.2.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Live Weather Chip (tappable to refresh live Open-Meteo data)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, pal.accent2.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                    .clickable(onClick = onRefreshWeather)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(text = weather.icon, fontSize = 10.sp)
                                Text(
                                    text = "${weather.tempC}°C",
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }

                            // Tappable Stage Dots
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                repeat(stageCount) { dotIdx ->
                                    val isSel = dotIdx == stageIndex
                                    Box(
                                        modifier = Modifier
                                            .size(width = if (isSel) 14.dp else 6.dp, height = 6.dp)
                                            .clip(CircleShape)
                                            .background(if (isSel) pal.accent2 else pal.accent2.copy(alpha = 0.28f))
                                            .clickable {
                                                val delta = dotIdx - stageIndex
                                                if (delta != 0) {
                                                    flipTrigger++
                                                    onCycleStageWidget(delta)
                                                }
                                            }
                                    )
                                }
                            }
                        }

                        // Stage Card Body
                        when (currentCardId) {
                            "music" -> {
                                // 1:1 Spinning MiniDisc Music Player
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // Spinning MiniDisc Vinyl / Album Art
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(66.dp)
                                            .graphicsLayer {
                                                rotationZ = if (animationsActive && mediaState.isPlaying) discAngle else 0f
                                            }
                                            .clip(CircleShape)
                                            .background(
                                                Brush.sweepGradient(
                                                    listOf(pal.cobalt, pal.navyDeep, pal.accent2.copy(alpha = 0.6f), pal.cobalt)
                                                )
                                            )
                                            .border(2.dp, pal.accent2, CircleShape)
                                            .clickable(onClick = onMediaPlayPause)
                                    ) {
                                        if (mediaState.albumArt != null) {
                                            Image(
                                                bitmap = mediaState.albumArt,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                        }
                                        // MiniDisc spindle hole
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(pal.navyDeep)
                                                .border(1.5.dp, Color.White, CircleShape)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f).clickable { showNowPlayingDialog = true }) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = mediaState.title,
                                                color = Color.White,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontStyle = FontStyle.Italic,
                                                fontSize = 15.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            // Mini animated EQ bars
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.Bottom,
                                                modifier = Modifier.height(12.dp)
                                            ) {
                                                val h1 = if (mediaState.isPlaying) (4 + 8 * eqPulse).dp else 3.dp
                                                val h2 = if (mediaState.isPlaying) (12 - 7 * eqPulse).dp else 5.dp
                                                val h3 = if (mediaState.isPlaying) (6 + 6 * eqPulse).dp else 3.dp
                                                Box(Modifier.width(3.dp).height(h1).background(pal.accent2))
                                                Box(Modifier.width(3.dp).height(h2).background(pal.orange))
                                                Box(Modifier.width(3.dp).height(h3).background(pal.accent2))
                                            }
                                        }
                                        Text(
                                            text = mediaState.artist,
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        // Progress hairline
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.16f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(mediaState.progressFraction.coerceIn(0.06f, 1f))
                                                    .fillMaxHeight()
                                                    .background(Brush.horizontalGradient(listOf(pal.accent2, pal.orange)))
                                            )
                                        }
                                        Spacer(Modifier.height(7.dp))
                                        // Transport Controls: PREV / PLAY-PAUSE / NEXT
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StageMiniBtn("⏮", Color.White.copy(alpha = 0.15f), Color.White, onMediaPrev)
                                            StageMiniBtn(
                                                label = if (mediaState.isPlaying) "⏸ JEDA" else "▶ PUTAR",
                                                bg = if (mediaState.isPlaying) pal.orange else pal.accent2,
                                                fg = pal.ink,
                                                onClick = onMediaPlayPause
                                            )
                                            StageMiniBtn("⏭", Color.White.copy(alpha = 0.15f), Color.White, onMediaNext)
                                        }
                                    }
                                }
                            }

                            "clock" -> {
                                // 1:1 3D Emblem & Clock Stage + Live Weather Condition
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = timeLabel,
                                            color = Color.White,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 38.sp,
                                            letterSpacing = 2.sp,
                                            lineHeight = 38.sp
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = dateLabel,
                                                color = pal.accent2,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                letterSpacing = 1.sp
                                            )
                                            Text("·", color = Color.White.copy(alpha = 0.35f), fontSize = 11.sp)
                                            Text(
                                                text = "${weather.cityName} · ${weather.condition}",
                                                color = Color.White.copy(alpha = 0.80f),
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.clickable(onClick = onRefreshWeather)
                                            )
                                        }
                                    }

                                    // 3D Floating Active App Emblem
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .graphicsLayer {
                                                translationY = if (animationsActive) emblemFloatY else 0f
                                                rotationY = -10f
                                                cameraDistance = 12f * density
                                            }
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(pal.cobalt.copy(alpha = 0.65f), pal.modalBg)
                                                )
                                            )
                                            .border(1.5.dp, pal.accent2.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                                            .clickable { if (activeApp != null) onLaunchApp(activeApp) }
                                    ) {
                                        Slid3AppIcon(
                                            bitmap = activeAppIcon,
                                            fallbackLetter = activeApp?.label ?: "S",
                                            iconStyle = state.iconStyle,
                                            size = 44.dp
                                        )
                                    }
                                }
                            }

                            "timer" -> {
                                // 1:1 Configurable Live Cyber-Timer Card
                                val mins = timerSec / 60
                                val secs = timerSec % 60
                                val pct = (timerSec.toFloat() / timerTotal.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    editTimerMin = timerSec / 60
                                                    editTimerSec = timerSec % 60
                                                    showTimerDialog = true
                                                }
                                        ) {
                                            Text(
                                                text = String.format(Locale.US, "%02d:%02d", mins, secs),
                                                color = Color.White,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontStyle = FontStyle.Italic,
                                                fontSize = 34.sp,
                                                letterSpacing = 1.8.sp
                                            )
                                            Text(
                                                text = "Ketuk angka untuk atur durasi",
                                                color = pal.accent2.copy(alpha = 0.75f),
                                                fontSize = 9.5.sp
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            StageMiniBtn(
                                                label = if (timerRunning) "⏸ JEDA" else "▶ MULAI",
                                                bg = if (timerRunning) pal.orange else pal.accent2,
                                                fg = pal.ink,
                                                onClick = onTimerToggle
                                            )
                                            StageMiniBtn("ATUR", pal.cobalt, Color.White) {
                                                editTimerMin = timerSec / 60
                                                editTimerSec = timerSec % 60
                                                showTimerDialog = true
                                            }
                                            StageMiniBtn("-1m", Color.White.copy(alpha = 0.14f), Color.White) {
                                                onTimerAdjust(-60)
                                            }
                                            StageMiniBtn("+1m", Color.White.copy(alpha = 0.14f), Color.White) {
                                                onTimerAdjust(60)
                                            }
                                            StageMiniBtn("↺", Color.White.copy(alpha = 0.14f), pal.accent2, onTimerReset)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.16f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct)
                                                .fillMaxHeight()
                                                .background(Brush.horizontalGradient(listOf(pal.accent2, pal.orange)))
                                        )
                                    }
                                }
                            }

                            "notif" -> {
                                // 1:1 Live Pinned Signal Ticker (direct open + 1-tap permission CTA)
                                val topNotif = notifs.firstOrNull()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            when {
                                                topNotif != null -> onOpenNotif(topNotif)
                                                !notifListenerEnabled -> onOpenNotifListenerSettings()
                                                else -> onOpenHub()
                                            }
                                        }
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when {
                                                topNotif != null -> "${topNotif.appName.uppercase()} · ${topNotif.sender}"
                                                !notifListenerEnabled -> "AKSES NOTIFIKASI BELUM AKTIF"
                                                else -> "ALL CLEAR · NO SIGNAL"
                                            },
                                            color = Color.White,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = when {
                                                topNotif != null -> topNotif.text
                                                !notifListenerEnabled -> "Ketuk IZINKAN agar notifikasi & judul musik tampil otomatis"
                                                else -> "Geser ke kanan atau ketuk ◀ untuk buka Notif Hub"
                                            },
                                            color = Color.White.copy(alpha = 0.80f),
                                            fontSize = 11.5.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!notifListenerEnabled) {
                                        StageMiniBtn("IZINKAN", pal.orange, Color.White, onOpenNotifListenerSettings)
                                    } else if (topNotif != null) {
                                        StageMiniBtn("BUKA ↗", pal.accent2, pal.ink) { onOpenNotif(topNotif) }
                                    } else {
                                        StageMiniBtn("HUB", pal.orange, Color.White, onOpenHub)
                                    }
                                }
                            }

                            "note" -> {
                                // 1:1 Editable Quick Note Slot
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            noteDraft = state.quickNote
                                            showNoteDialog = true
                                        }
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.quickNote.ifBlank { "Ketuk untuk menulis catatan cepat..." },
                                            color = Color.White,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Ketuk kartu atau EDIT untuk mengubah catatan",
                                            color = pal.accent2.copy(alpha = 0.78f),
                                            fontSize = 10.sp
                                        )
                                    }
                                    StageMiniBtn("EDIT ✎", pal.accent2, pal.ink) {
                                        noteDraft = state.quickNote
                                        showNoteDialog = true
                                    }
                                }
                            }

                            else -> {
                                // Real Custom Android AppWidgetHost Slot
                                if (state.customWidgetId >= 0 && customWidgetView != null) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                                        ) {
                                            StageMiniBtn("GANTI WIDGET", pal.cobalt, Color.White, onPickCustomWidget)
                                            StageMiniBtn("HAPUS ✕", Color(0xFF991B1B), Color.White, onRemoveCustomWidget)
                                        }
                                        AndroidView(
                                            factory = {
                                                (customWidgetView.parent as? ViewGroup)?.removeView(customWidgetView)
                                                customWidgetView
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "SLOT WIDGET ANDROID",
                                                color = Color.White,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontStyle = FontStyle.Italic,
                                                fontSize = 14.sp
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = "Pasang widget aplikasi Android favoritmu langsung di panggung SLID3",
                                                color = Color.White.copy(alpha = 0.76f),
                                                fontSize = 11.sp,
                                                maxLines = 2
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        StageMiniBtn("+ PILIH", pal.accent2, pal.ink, onPickCustomWidget)
                                    }
                                }
                            }
                        }
                    }
                }

                // 1:1 Overlapping 3-Slice SLID3 S-Bar sitting at bottom of Hero Stage (-22dp overlap!)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 22.dp)
                ) {
                    Slid3SwooshBar(
                        title = "menu",
                        onOpenHub = onOpenHub,
                        onOpenSearch = onOpenSearch,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            // Spacer compensating for the 22dp S-Bar downward protrusion
            Spacer(Modifier.height(22.dp))

            // ===== 1:1 FLUSH-RIGHT ROUNDED-LEFT HOME DIAL LIST (.brc-navi-row) =====
            var listHeightPx by remember { mutableIntStateOf(1) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { listHeightPx = it.height.coerceAtLeast(1) }
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 26.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                ) {
                    itemsIndexed(favoriteApps, key = { _, app -> app.packageName }) { idx, app ->
                        val isActive = idx == safeFavIdx
                        val appNotifs = notifs.filter { it.packageName == app.packageName }
                        val topNotif = appNotifs.firstOrNull()
                        var iconBmp by remember(app.packageName, state.iconPackPackage) { mutableStateOf<ImageBitmap?>(null) }
                        LaunchedEffect(app.packageName, state.iconPackPackage) {
                            iconBmp = iconLoader(app)
                        }

                        // Flush-right rounded-left pill (mirrors if leftHanded!)
                        val rowShape = if (state.leftHanded) {
                            RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 50.dp, bottomEnd = 50.dp)
                        } else {
                            RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 0.dp, bottomEnd = 0.dp)
                        }

                        val rowInset by animateDpAsState(
                            targetValue = if (isActive) 10.dp else 20.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                            label = "rowInset"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (state.leftHanded) 0.dp else rowInset,
                                    end = if (state.leftHanded) rowInset else 0.dp
                                )
                        ) {
                            // Hard-offset ink shadow
                            if (shadowOff > 0.dp) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(
                                            x = if (state.leftHanded) shadowOff else (-shadowOff * 0.5f),
                                            y = if (isActive) shadowOff else (shadowOff * 0.75f)
                                        )
                                        .clip(rowShape)
                                        .background(pal.ink)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(
                                        if (isActive) {
                                            Brush.horizontalGradient(listOf(pal.cobalt, pal.surfaceCard))
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(pal.modalBg.copy(alpha = 0.92f), pal.navyDeep.copy(alpha = 0.96f))
                                            )
                                        }
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isActive) pal.accent2.copy(alpha = 0.90f) else pal.cobalt.copy(alpha = 0.45f),
                                        shape = rowShape
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            activeFavIdx = idx
                                            onLaunchApp(app)
                                        },
                                        onLongClick = { onLongPressApp(app) }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                // Left Acid Lime accent pip on active row
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 10.dp)
                                            .width(4.dp)
                                            .height(30.dp)
                                            .clip(CircleShape)
                                            .background(pal.accent2)
                                    )
                                }

                                Box {
                                    Slid3AppIcon(
                                        bitmap = iconBmp,
                                        fallbackLetter = app.label,
                                        iconStyle = state.iconStyle,
                                        size = 34.dp
                                    )
                                    if (topNotif != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 2.dp, y = (-2).dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(pal.accent2)
                                                .border(1.5.dp, pal.navyDeep, CircleShape)
                                        )
                                    }
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label.lowercase(),
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        letterSpacing = 0.6.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (topNotif != null) {
                                        Text(
                                            text = "${topNotif.sender}: ${topNotif.text}",
                                            color = if (isActive) Color.White.copy(alpha = 0.90f) else pal.accent2.copy(alpha = 0.85f),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (appNotifs.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isActive) Color.White.copy(alpha = 0.22f) else pal.orange)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "${appNotifs.size}",
                                                color = if (isActive) Color.White else pal.ink,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    if (isActive) {
                                        Canvas(modifier = Modifier.size(width = 10.dp, height = 12.dp)) {
                                            val p = Path().apply {
                                                moveTo(0f, 0f)
                                                lineTo(size.width, size.height * 0.5f)
                                                lineTo(0f, size.height)
                                                close()
                                            }
                                            drawPath(p, color = pal.accent2)
                                        }
                                    } else {
                                        Spacer(Modifier.width(10.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Invisible One-Thumb Dial Scrub Rail on thumb edge
                if (favoriteApps.size > 1) {
                    Box(
                        modifier = Modifier
                            .align(if (state.leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(30.dp)
                            .pointerInput(favoriteApps.size, listHeightPx) {
                                detectVerticalDragGestures { change, _ ->
                                    change.consume()
                                    val frac = (change.position.y / listHeightPx.toFloat()).coerceIn(0f, 0.999f)
                                    val target = (frac * favoriteApps.size).toInt().coerceIn(0, favoriteApps.lastIndex)
                                    if (target != activeFavIdx) {
                                        activeFavIdx = target
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onScrubTick()
                                    }
                                }
                            }
                    )
                }
            }
        }

        // ===== IN-APP MODAL: ATUR DURASI CYBER TIMER =====
        if (showTimerDialog) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable { showTimerDialog = false }
                    .padding(24.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.modalBg, RoundedCornerShape(12.dp))
                        .border(2.dp, pal.accent2, RoundedCornerShape(12.dp))
                        .clickable(enabled = false) {}
                        .padding(16.dp)
                ) {
                    Text(
                        text = "ATUR CYBER TIMER",
                        color = pal.accent2,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", editTimerMin, editTimerSec),
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 36.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        StageMiniBtn("-5m", pal.surfaceCard, Color.White) { editTimerMin = (editTimerMin - 5).coerceAtLeast(0) }
                        StageMiniBtn("-1m", pal.surfaceCard, Color.White) { editTimerMin = (editTimerMin - 1).coerceAtLeast(0) }
                        StageMiniBtn("+1m", pal.cobalt, Color.White) { editTimerMin = (editTimerMin + 1).coerceAtMost(180) }
                        StageMiniBtn("+5m", pal.cobalt, Color.White) { editTimerMin = (editTimerMin + 5).coerceAtMost(180) }
                        StageMiniBtn("+15s", pal.surfaceCard, pal.accent2) {
                            val total = editTimerMin * 60 + editTimerSec + 15
                            editTimerMin = (total / 60).coerceAtMost(180)
                            editTimerSec = total % 60
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(1, 5, 10, 15, 25).forEach { m ->
                            StageMiniBtn("${m}m", pal.navyDeep, pal.accent2) {
                                editTimerMin = m
                                editTimerSec = 0
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        StageMiniBtn("BATAL", pal.surfaceCard, Color.White) { showTimerDialog = false }
                        Spacer(Modifier.width(8.dp))
                        StageMiniBtn("TERAPKAN", pal.accent2, pal.ink) {
                            val sec = (editTimerMin * 60 + editTimerSec).coerceAtLeast(10)
                            onTimerSetCustom(sec)
                            showTimerDialog = false
                        }
                    }
                }
            }
        }

        // ===== IN-APP MODAL: EDIT CATATAN CEPAT =====
        if (showNoteDialog) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable { showNoteDialog = false }
                    .padding(24.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.modalBg, RoundedCornerShape(12.dp))
                        .border(2.dp, pal.accent2, RoundedCornerShape(12.dp))
                        .clickable(enabled = false) {}
                        .padding(16.dp)
                ) {
                    Text(
                        text = "EDIT CATATAN STAGE",
                        color = pal.accent2,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 78.dp)
                            .background(pal.navyDeep, RoundedCornerShape(8.dp))
                            .border(1.5.dp, pal.cobalt, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        BasicTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(pal.accent2),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (noteDraft.isEmpty()) {
                                    Text("Tulis catatan singkat di sini...", color = Color.White.copy(alpha = 0.45f), fontSize = 13.sp)
                                }
                                inner()
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        StageMiniBtn("BATAL", pal.surfaceCard, Color.White) { showNoteDialog = false }
                        Spacer(Modifier.width(8.dp))
                        StageMiniBtn("SIMPAN", pal.accent2, pal.ink) {
                            onUpdateQuickNote(noteDraft.trim())
                            showNoteDialog = false
                        }
                    }
                }
            }
        }

        // ===== IN-APP MODAL: FULL NOW PLAYING MINIDISC =====
        if (showNowPlayingDialog) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .clickable { showNowPlayingDialog = false }
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.modalBg, RoundedCornerShape(14.dp))
                        .border(2.dp, pal.accent2, RoundedCornerShape(14.dp))
                        .clickable(enabled = false) {}
                        .padding(18.dp)
                ) {
                    Text(
                        text = if (mediaState.isPlaying) "NOW PLAYING · MINIDISC" else "MINIDISC PLAYER",
                        color = pal.accent2,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = 13.sp,
                        letterSpacing = 1.4.sp
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(116.dp)
                            .graphicsLayer {
                                rotationZ = if (animationsActive && mediaState.isPlaying) discAngle else 0f
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(pal.cobalt, pal.navyDeep, pal.accent2.copy(alpha = 0.65f), pal.cobalt)
                                )
                            )
                            .border(2.5.dp, pal.accent2, CircleShape)
                    ) {
                        if (mediaState.albumArt != null) {
                            Image(
                                bitmap = mediaState.albumArt,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(pal.navyDeep)
                                .border(2.dp, Color.White, CircleShape)
                        )
                    }
                    Text(
                        text = mediaState.title,
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = mediaState.artist,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(mediaState.progressFraction.coerceIn(0.06f, 1f))
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(pal.accent2, pal.orange)))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StageMiniBtn("⏮ PREV", pal.surfaceCard, Color.White, onMediaPrev)
                        StageMiniBtn(
                            label = if (mediaState.isPlaying) "⏸ JEDA" else "▶ PUTAR",
                            bg = if (mediaState.isPlaying) pal.orange else pal.accent2,
                            fg = pal.ink,
                            onClick = onMediaPlayPause
                        )
                        StageMiniBtn("NEXT ⏭", pal.surfaceCard, Color.White, onMediaNext)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (mediaState.packageName.isNotBlank()) {
                            StageMiniBtn("BUKA APP MUSIK ↗", pal.cobalt, Color.White) {
                                showNowPlayingDialog = false
                                onOpenMediaApp()
                            }
                        }
                        StageMiniBtn("TUTUP", pal.navyDeep, Color.White) { showNowPlayingDialog = false }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageMiniBtn(
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontSize = 10.5.sp
        )
    }
}
