package com.vickysegu.slid3.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.AppEntry
import com.vickysegu.slid3.model.LauncherStateData
import com.vickysegu.slid3.model.NotifItem
import com.vickysegu.slid3.ui.components.Slid3AppIcon
import com.vickysegu.slid3.ui.components.Slid3SwooshBar
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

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
    onLongPressApp: (AppEntry) -> Unit
) {
    val pal = LocalSlid3Palette.current
    var clockTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            clockTick = System.currentTimeMillis()
        }
    }
    val dateLabel = remember(clockTick) { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date(clockTick)).uppercase() }
    val timeLabel = remember(clockTick) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(clockTick)) }
    var activeFavIdx by remember { mutableIntStateOf(0) }

    // Battery-safe disc rotation: automatically stops when Activity hits ON_PAUSE
    val discAngle = if (animationsActive) {
        val inf = rememberInfiniteTransition(label = "disc")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing)),
            label = "angle"
        ).value
    } else 0f

    Column(modifier = Modifier.fillMaxSize()) {
        // FULL-BLEED HERO STAGE (zero corner brackets/ticks, clean perspective floor grid)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(218.dp)
                .background(pal.navyDeep.copy(alpha = 0.84f))
                .statusBarsPadding()
                .pointerInput(state.stageWidgetIndex) {
                    var totalDx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDx = 0f },
                        onHorizontalDrag = { _, dragAmount -> totalDx += dragAmount },
                        onDragEnd = {
                            if (totalDx < -40f) onCycleStageWidget(1)
                            else if (totalDx > 40f) onCycleStageWidget(-1)
                        }
                    )
                }
        ) {
            // Subtle perspective floor grid
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridColor = pal.cobalt.copy(alpha = 0.28f)
                val horizonY = size.height * 0.56f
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

            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Top compact Date + Weather readout
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = dateLabel,
                            color = Color.White,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "☀ 29°",
                            color = pal.cyan,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "[${(state.stageWidgetIndex % 4) + 1}/4]",
                        color = Color.White.copy(alpha = 0.65f),
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }

                // Fixed 1-Slot Swipeable Stage Widget Stack
                when (state.stageWidgetIndex % 4) {
                    0 -> {
                        // MiniDisc Player Widget
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard.copy(alpha = 0.92f), RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .padding(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .graphicsLayer { rotationZ = discAngle }
                                    .clip(CircleShape)
                                    .background(pal.cobalt)
                                    .border(2.dp, Color.White, CircleShape)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(pal.orange)
                                        .border(2.dp, Color.White, CircleShape)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "MINIDISC // READY",
                                    color = pal.cyan,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                                Text(
                                    text = "HIDEKI NAGANUMA  -  FUNK",
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(Color.White.copy(alpha = 0.2f))) {
                                    Box(modifier = Modifier.fillMaxWidth(0.58f).fillMaxHeight().background(pal.orange))
                                }
                            }
                        }
                    }
                    1 -> {
                        // Y2K Cyber-Clock & Emblem Widget
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard.copy(alpha = 0.92f), RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .border(1.5.dp, pal.orange, RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Column {
                                Text(
                                    text = timeLabel,
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 32.sp
                                )
                                Text(
                                    text = "SLID3 DECK // ACTIVE",
                                    color = pal.cyan,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            }
                            Text(
                                text = "◈",
                                color = pal.orange,
                                fontSize = 34.sp
                            )
                        }
                    }
                    2 -> {
                        // Live Pinned Signal Widget
                        val topNotif = notifs.firstOrNull()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard.copy(alpha = 0.92f), RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .border(1.5.dp, pal.cyan, RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "★ SIGNAL LIVE [${notifs.size}]",
                                color = pal.orange,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            Text(
                                text = topNotif?.sender ?: "ALL CLEAR // NO SIGNAL",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topNotif?.text ?: "Geser kanan untuk buka Hub Peek",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    else -> {
                        // Quick Note Widget
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard.copy(alpha = 0.92f), RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "✎ CATATAN CEPAT",
                                color = pal.cyan,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                            Text(
                                text = state.quickNote.ifBlank { "Edit catatan di Pengaturan → Tata Letak" },
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 1:1 NON-STRETCHING 3-SLICE SLID3 S-BAR
        Slid3SwooshBar(
            title = "menu",
            onOpenHub = onOpenHub,
            onOpenSearch = onOpenSearch
        )

        // TOP-GRAVITY HOME FAVORITE LIST (Flush-Right Rounded-Left Flat Y2K Rows)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()
        ) {
            itemsIndexed(favoriteApps, key = { _, app -> app.packageName }) { idx, app ->
                val isActive = idx == activeFavIdx
                val appNotif = notifs.firstOrNull { it.packageName == app.packageName }
                var iconBmp by remember(app.packageName, state.iconPackPackage) { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(app.packageName, state.iconPackPackage) {
                    iconBmp = iconLoader(app)
                }

                val rowShape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 0.dp, bottomEnd = 0.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = if (isActive) 18.dp else 30.dp)
                        .clip(rowShape)
                        .background(if (isActive) pal.orange else pal.cobalt.copy(alpha = 0.92f))
                        .border(
                            width = if (isActive) 2.dp else 1.5.dp,
                            color = if (isActive) Color.White else Color.White.copy(alpha = 0.35f),
                            shape = rowShape
                        )
                        .combinedClickable(
                            onClick = {
                                activeFavIdx = idx
                                onLaunchApp(app)
                            },
                            onLongClick = { onLongPressApp(app) }
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Slid3AppIcon(bitmap = iconBmp, fallbackLetter = app.label, iconStyle = state.iconStyle, size = 34.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label.uppercase(),
                            color = Color.White,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            fontSize = 15.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (appNotif != null) {
                            Text(
                                text = "${appNotif.sender}: ${appNotif.text}",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (appNotif != null) {
                        Box(
                            modifier = Modifier
                                .background(pal.navyDeep, RoundedCornerShape(4.dp))
                                .border(1.dp, Color.White, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${notifs.count { it.packageName == app.packageName }}",
                                color = pal.cyan,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
