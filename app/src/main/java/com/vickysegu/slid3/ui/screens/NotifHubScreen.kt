package com.vickysegu.slid3.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.LauncherStateData
import com.vickysegu.slid3.model.NotifItem
import com.vickysegu.slid3.ui.components.Slid3FlatDeck
import com.vickysegu.slid3.ui.components.Slid3SubHeader
import com.vickysegu.slid3.ui.components.slid3SlantedShape
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import kotlin.math.roundToInt

@Composable
fun NotifHubScreen(
    state: LauncherStateData,
    notifications: List<NotifItem>,
    permissionGranted: Boolean,
    onOpenNotif: (NotifItem) -> Unit,
    onDismissNotif: (NotifItem) -> Unit,
    onClearAll: () -> Unit,
    onQuickReply: (NotifItem, String) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onToggleMuteApp: (String) -> Unit,
    onRequestPermission: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var selectedFilterPkg by remember { mutableStateOf<String?>(null) }
    var replyingKey by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }

    // Filter out muted apps unless explicitly selected, then sort pinned apps first
    val visibleNotifs = remember(notifications, state.mutedNotifApps, state.pinnedNotifApps, selectedFilterPkg) {
        notifications
            .filter { item ->
                when (selectedFilterPkg) {
                    null -> item.packageName !in state.mutedNotifApps
                    "PINNED" -> item.packageName in state.pinnedNotifApps
                    else -> item.packageName == selectedFilterPkg
                }
            }
            .sortedWith(
                compareByDescending<NotifItem> { it.packageName in state.pinnedNotifApps }
                    .thenByDescending { it.timestamp }
            )
    }

    val distinctApps = remember(notifications) {
        notifications.distinctBy { it.packageName }.map { it.packageName to it.appName }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 1. Sub-Header with Preset Title Ornament
        Slid3SubHeader(
            title = "NOTIF HUB",
            bracketStatus = "${visibleNotifs.size} PESAN",
            presetId = state.presetId,
            onTitleClick = onBackHome
        )

        // 2. Permission Banner (1-tap enable)
        if (!permissionGranted) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(pal.orange)
                    .border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                    .clickable(onClick = onRequestPermission)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = "IZINKAN AKSES NOTIFIKASI",
                            color = Color.White,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Aktifkan SLID3 di pengaturan sistem agar notifikasi tampil real-time.",
                            color = Color.White.copy(alpha = 0.90f),
                            fontSize = 10.5.sp
                        )
                    }
                }
                Icon(Icons.Rounded.Settings, contentDescription = "Buka Pengaturan", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        // 3. Filter Chips Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            item {
                FilterChipPill(
                    label = "SEMUA",
                    selected = selectedFilterPkg == null,
                    onClick = { selectedFilterPkg = null }
                )
            }
            item {
                FilterChipPill(
                    label = "DISEMATKAN",
                    selected = selectedFilterPkg == "PINNED",
                    onClick = { selectedFilterPkg = "PINNED" }
                )
            }
            items(distinctApps, key = { it.first }) { (pkg, appName) ->
                FilterChipPill(
                    label = appName.uppercase(),
                    selected = selectedFilterPkg == pkg,
                    onClick = { selectedFilterPkg = pkg }
                )
            }
        }

        // 4. Flush-Left Slanted Two-Tone Notification Cards
        if (visibleNotifs.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = pal.accent2,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "KOTAK MASUK BERSIH",
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Geser kiri kartu untuk hapus, geser kanan untuk balas cepat.",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(start = 0.dp, end = 14.dp, top = 4.dp, bottom = 14.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(visibleNotifs, key = { it.key }) { item ->
                    val isPinned = item.packageName in state.pinnedNotifApps
                    val isMuted = item.packageName in state.mutedNotifApps
                    val isReplying = replyingKey == item.key
                    var dragOffsetPx by remember(item.key) { mutableFloatStateOf(0f) }
                    val swipeThresholdPx = with(density) { 78.dp.toPx() }
                    val cardShape = slid3SlantedShape(skewPx = 14f, flushLeft = true)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                            .pointerInput(item.key) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-220f, 160f)
                                    },
                                    onDragEnd = {
                                        if (dragOffsetPx < -swipeThresholdPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onDismissNotif(item)
                                        } else if (dragOffsetPx > swipeThresholdPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (item.replyIntent != null && item.remoteInput != null) {
                                                replyingKey = item.key
                                                replyText = ""
                                            } else {
                                                onOpenNotif(item)
                                            }
                                        }
                                        dragOffsetPx = 0f
                                    },
                                    onDragCancel = { dragOffsetPx = 0f }
                                )
                            }
                            .clip(cardShape)
                            .background(pal.navyDeep.copy(alpha = 0.94f))
                            .border(1.5.dp, if (isPinned) pal.orange else Color.White.copy(alpha = 0.40f), cardShape)
                            .clickable { onOpenNotif(item) }
                    ) {
                        // Top Inverted Two-Tone Strip (White / Cobalt)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isPinned) pal.orange else Color.White)
                                .padding(start = 12.dp, end = 22.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = item.appName.uppercase(),
                                    color = if (isPinned) Color.White else pal.navyDeep,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.timeLabel,
                                    color = if (isPinned) Color.White.copy(alpha = 0.85f) else pal.cobalt,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Sematkan",
                                    tint = if (isPinned) Color.White else pal.navyDeep,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onTogglePinApp(item.packageName) }
                                )
                                Icon(
                                    imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = "Bisukan",
                                    tint = if (isPinned) Color.White else pal.navyDeep,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onToggleMuteApp(item.packageName) }
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hapus",
                                    tint = if (isPinned) Color.White else pal.orange,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDismissNotif(item) }
                                )
                            }
                        }

                        // Lower Dark Body
                        Column(modifier = Modifier.padding(start = 12.dp, end = 22.dp, top = 8.dp, bottom = 10.dp)) {
                            Text(
                                text = item.sender,
                                color = pal.accent2,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.text,
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 12.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (item.replyIntent != null && item.remoteInput != null && !isReplying) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pal.cobalt.copy(alpha = 0.72f))
                                        .clickable {
                                            replyingKey = item.key
                                            replyText = ""
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.Reply, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "BALAS CEPAT",
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp
                                    )
                                }
                            }

                            if (isReplying) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    BasicTextField(
                                        value = replyText,
                                        onValueChange = { replyText = it },
                                        singleLine = true,
                                        cursorBrush = SolidColor(pal.accent2),
                                        textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(pal.navyBg)
                                            .border(1.dp, pal.accent2, RoundedCornerShape(5.dp))
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(pal.orange)
                                            .clickable {
                                                if (replyText.isNotBlank()) {
                                                    onQuickReply(item, replyText.trim())
                                                }
                                                replyingKey = null
                                                replyText = ""
                                            }
                                    ) {
                                        Icon(Icons.Rounded.Send, contentDescription = "Kirim", tint = Color.White, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Bottom Deck
        Slid3FlatDeck {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.navyBg)
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Rounded.ClearAll, contentDescription = null, tint = pal.orange, modifier = Modifier.size(15.dp))
                    Text(
                        text = "BERSIHKAN",
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.cobalt)
                        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onBackHome)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "HOME",
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 11.sp
                    )
                    Icon(Icons.Rounded.ArrowForward, contentDescription = "Home", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) pal.orange else pal.navyDeep.copy(alpha = 0.85f))
            .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}
