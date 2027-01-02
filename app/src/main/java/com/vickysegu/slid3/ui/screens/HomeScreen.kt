package com.vickysegu.slid3.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.AppEntry
import com.vickysegu.slid3.model.LauncherStateData
import com.vickysegu.slid3.model.NotifItem
import com.vickysegu.slid3.ui.components.Slid3AppIcon
import com.vickysegu.slid3.ui.components.Slid3HudCorners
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
    iconLoader: suspend (AppEntry) -> ImageBitmap?,
    animationsActive: Boolean,
    onCycleStageWidget: (Int) -> Unit,
    onOpenHub: () -> Unit,
    onOpenSearch: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onScrubTick: () -> Unit = {}
) {
    val pal = LocalSlid3Palette.current
    val haptic = LocalHapticFeedback.current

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

    // Load active app icon for the 3D Hero Stage Emblem
    var activeAppIcon by remember(activeApp?.packageName, state.iconPackPackage) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(activeApp?.packageName, state.iconPackPackage) {
        activeAppIcon = if (activeApp != null) iconLoader(activeApp) else null
    }

    // Live Cyber-Timer state (Card 1)
    var timerSec by remember { mutableIntStateOf(300) }
    var timerTotal by remember { mutableIntStateOf(300) }
    var timerRunning by remember { mutableStateOf(false) }
    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSec > 0) {
            delay(1000L)
            timerSec = (timerSec - 1).coerceAtLeast(0)
            if (timerSec == 0) timerRunning = false
        }
    }

    // 3D Stage Flip Animation on card switch
    var flipTrigger by remember { mutableIntStateOf(0) }
    val flipAnim = remember { Animatable(0f) }
    LaunchedEffect(state.stageWidgetIndex, flipTrigger) {
        flipAnim.snapTo(-14f)
        flipAnim.animateTo(
            targetValue = 0f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
        )
    }

    // Subtle 3D float animation for active app emblem in Hero Stage
    val emblemFloatY = if (animationsActive) {
        val inf = rememberInfiniteTransition(label = "emblemFloat")
        inf.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "floatY"
        ).value
    } else 0f

    val stageIndex = ((state.stageWidgetIndex % 4) + 4) % 4
    val cardRadius = pal.cornerRadiusDp.coerceIn(8f, 18f).dp
    val shadowOff = pal.hardShadowDp.coerceIn(0f, 6f).dp

    Column(modifier = Modifier.fillMaxSize()) {
        // ===== 1:1 SLID3 FULL-WIDTH HERO STAGE WITH HUD CORNERS & 3D FLIP =====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp)
        ) {
            // Hard-offset ink shadow layer
            if (shadowOff > 0.dp) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = shadowOff, y = shadowOff)
                        .clip(RoundedCornerShape(16.dp))
                        .background(pal.ink)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .graphicsLayer {
                        rotationY = flipAnim.value
                        cameraDistance = 14f * density
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(pal.navyDeep.copy(alpha = 0.94f))
                    .border(1.5.dp, pal.accent2.copy(alpha = 0.58f), RoundedCornerShape(16.dp))
                    .pointerInput(stageIndex) {
                        var totalDx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDx = 0f },
                            onHorizontalDrag = { _, dragAmount -> totalDx += dragAmount },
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
                // Perspective floor grid inside Hero Stage
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = pal.cobalt.copy(alpha = 0.30f)
                    val horizonY = size.height * 0.52f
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

                // 4 Acid Lime HUD Corner Brackets
                Slid3HudCorners(color = pal.accent2)

                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 15.dp, vertical = 11.dp)
                ) {
                    // Top Row: Kicker + Stage Dots
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val kickerText = when (stageIndex) {
                            0 -> (activeApp?.label?.uppercase() ?: "SLID3 DECK")
                            1 -> "LIVE · CYBER TIMER"
                            2 -> "★ LIVE SIGNAL [${notifs.size}]"
                            else -> "WIDGET SLOT · CATATAN"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (stageIndex == 2) pal.orange else pal.accent2)
                            )
                            Text(
                                text = kickerText,
                                color = if (stageIndex == 2) pal.orange else pal.accent2,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // 4 Tappable Stage Dots (matching .brc-stage-dot)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            repeat(4) { dotIdx ->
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
                    when (stageIndex) {
                        0 -> {
                            // 1:1 3D Emblem & Clock Stage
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
                                        fontSize = 36.sp,
                                        letterSpacing = 2.sp,
                                        lineHeight = 36.sp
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
                                            letterSpacing = 1.2.sp
                                        )
                                        Text(
                                            text = "·",
                                            color = Color.White.copy(alpha = 0.35f),
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = "${notifs.size} NOTIF",
                                            color = Color.White.copy(alpha = 0.78f),
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                // 3D Floating Active App Emblem (tap to launch focused app)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .size(66.dp)
                                        .graphicsLayer {
                                            translationY = emblemFloatY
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
                                        .clickable {
                                            if (activeApp != null) onLaunchApp(activeApp)
                                        }
                                ) {
                                    Slid3AppIcon(
                                        bitmap = activeAppIcon,
                                        fallbackLetter = activeApp?.label ?: "S",
                                        iconStyle = state.iconStyle,
                                        size = 46.dp
                                    )
                                }
                            }
                        }

                        1 -> {
                            // 1:1 Live Cyber-Timer Card
                            val mins = timerSec / 60
                            val secs = timerSec % 60
                            val pct = (timerSec.toFloat() / timerTotal.coerceAtLeast(1)).coerceIn(0f, 1f)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "%02d:%02d".format(mins, secs),
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 32.sp,
                                        letterSpacing = 1.6.sp
                                    )
                                    Spacer(Modifier.height(6.dp))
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
                                                .background(
                                                    Brush.horizontalGradient(listOf(pal.accent2, pal.orange))
                                                )
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (timerRunning) pal.orange else pal.accent2)
                                            .clickable { timerRunning = !timerRunning }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = if (timerRunning) "JEDA" else "MULAI",
                                            color = pal.ink,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .clickable {
                                                timerSec += 60
                                                timerTotal = maxOf(timerTotal, timerSec)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 7.dp)
                                    ) {
                                        Text("+1m", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .clickable {
                                                timerRunning = false
                                                timerSec = 300
                                                timerTotal = 300
                                            }
                                            .padding(horizontal = 8.dp, vertical = 7.dp)
                                    ) {
                                        Text("↺", color = pal.accent2, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        2 -> {
                            // 1:1 Live Pinned Signal Ticker
                            val topNotif = notifs.firstOrNull()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = topNotif?.sender ?: "ALL CLEAR · NO SIGNAL",
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = topNotif?.text ?: "Geser dari tepi kiri atau ketuk ◀ untuk buka Notif Hub",
                                        color = Color.White.copy(alpha = 0.80f),
                                        fontSize = 11.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(pal.orange)
                                        .clickable(onClick = onOpenHub)
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "HUB",
                                        color = pal.ink,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        else -> {
                            // 1:1 Quick Note Slot
                            Column(
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.quickNote.ifBlank { "Edit catatan di Pengaturan → Tata Letak" },
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "1-Slot Fixed Widget · Geser panggung untuk ganti kartu",
                                    color = pal.accent2.copy(alpha = 0.78f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // ===== 1:1 NON-STRETCHING 3-SLICE SLID3 S-BAR =====
        Slid3SwooshBar(
            title = "menu",
            onOpenHub = onOpenHub,
            onOpenSearch = onOpenSearch
        )

        // ===== 1:1 SLID3 HOME DIAL LIST + ONE-THUMB DIAL SCRUB =====
        var listHeightPx by remember { mutableIntStateOf(1) }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { listHeightPx = it.height.coerceAtLeast(1) }
        ) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 26.dp),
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

                    val rowShape = RoundedCornerShape(cardRadius)
                    val rowOffsetX by animateDpAsState(
                        targetValue = if (isActive) 4.dp else 0.dp,
                        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
                        label = "rowSlide"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(x = rowOffsetX)
                    ) {
                        // Hard-offset ink shadow
                        if (shadowOff > 0.dp) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(
                                        x = if (isActive) shadowOff else (shadowOff * 0.75f),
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
                                        Brush.horizontalGradient(
                                            listOf(pal.cobalt, pal.surfaceCard)
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(pal.modalBg.copy(alpha = 0.90f), pal.navyDeep.copy(alpha = 0.94f))
                                        )
                                    }
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (isActive) pal.accent2.copy(alpha = 0.85f) else pal.cobalt.copy(alpha = 0.45f),
                                    shape = rowShape
                                )
                                .combinedClickable(
                                    onClick = {
                                        activeFavIdx = idx
                                        onLaunchApp(app)
                                    },
                                    onLongClick = { onLongPressApp(app) }
                                )
                        ) {
                            // 4.5dp Acid Lime left accent bar on active tile
                            Box(
                                modifier = Modifier
                                    .width(if (isActive) 4.5.dp else 0.dp)
                                    .height(58.dp)
                                    .background(pal.accent2)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 13.dp, vertical = 10.dp)
                            ) {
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

                                    // Active right-pointing Acid Lime triangle (matching .tri-right)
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
            }

            // Invisible One-Thumb Dial Scrub Rail on thumb edge (right by default, left if leftHanded)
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
}
