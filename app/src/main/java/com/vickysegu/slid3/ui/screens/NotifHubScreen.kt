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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.IconStyleMode
import com.vickysegu.slid3.model.LauncherStateData
import com.vickysegu.slid3.model.NotifItem
import com.vickysegu.slid3.ui.components.Slid3AppIcon
import com.vickysegu.slid3.ui.components.Slid3FlatDeck
import com.vickysegu.slid3.ui.components.Slid3MicroBarcode
import com.vickysegu.slid3.ui.components.Slid3SubHeader
import com.vickysegu.slid3.ui.components.slid3SlantedShape
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import kotlin.math.roundToInt

@Composable
fun NotifHubScreen(
    state: LauncherStateData,
    notifications: List<NotifItem>,
    iconCache: Map<String, ImageBitmap>,
    permissionGranted: Boolean,
    onOpenNotif: (NotifItem) -> Unit,
    onDismissNotif: (NotifItem) -> Unit,
    onClearAll: () -> Unit,
    onQuickReply: (NotifItem, String) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onToggleMuteApp: (String) -> Unit,
    onUnmuteAll: () -> Unit = {},
    onOpenSettings: () -> Unit,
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

    val nonMutedNotifs = remember(notifications, state.mutedNotifApps) {
        notifications.filter { it.packageName !in state.mutedNotifApps }
    }
    val pinnedCount = remember(nonMutedNotifs, state.pinnedNotifApps) {
        nonMutedNotifs.count { it.packageName in state.pinnedNotifApps }
    }

    val distinctApps = remember(nonMutedNotifs) {
        nonMutedNotifs.groupBy { it.packageName }.map { (pkg, list) ->
            Triple(pkg, list.first().appName, list.size)
        }
    }

    LaunchedEffect(distinctApps) {
        if (selectedFilterPkg != null && selectedFilterPkg != "PINNED") {
            if (distinctApps.none { it.first == selectedFilterPkg }) {
                selectedFilterPkg = null
            }
        }
    }

    val visibleNotifs = remember(nonMutedNotifs, state.pinnedNotifApps, selectedFilterPkg) {
        nonMutedNotifs
            .filter { item ->
                when (selectedFilterPkg) {
                    null -> true
                    "PINNED" -> item.packageName in state.pinnedNotifApps
                    else -> item.packageName == selectedFilterPkg
                }
            }
            .sortedWith(
                compareByDescending<NotifItem> { it.packageName in state.pinnedNotifApps }
                    .thenByDescending { it.timestamp }
            )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 1. Clean Sub-Header with Preset Title Ornament (1:1 HTML L4240)
        Slid3SubHeader(
            title = "Notif Hub",
            bracketStatus = "${nonMutedNotifs.size} AKTIF",
            presetId = state.presetId,
            leadingIcon = Icons.Rounded.NotificationsActive,
            onTitleClick = {
                if (selectedFilterPkg != null) selectedFilterPkg = null else onBackHome()
            }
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

        // 3. Flush-Right Slanted Two-Tone Cards (.brc-msg-wrap + .brc-msg-shell)
        if (visibleNotifs.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .background(pal.cobalt)
                            .border(2.dp, Color.White)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = "ALL CLEAR // NO SIGNAL",
                        color = pal.accent2,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 15.sp,
                        letterSpacing = 1.4.sp
                    )
                    Slid3MicroBarcode(color = pal.accent2.copy(alpha = 0.85f))
                    Text(
                        text = "Semua kanal notifikasi bersih.",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.5.sp
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 18.dp, end = 0.dp, top = 10.dp, bottom = 14.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(visibleNotifs, key = { it.key }) { item ->
                    val isPinned = item.packageName in state.pinnedNotifApps
                    val isMuted = item.packageName in state.mutedNotifApps
                    val isReplying = replyingKey == item.key
                    var dragOffsetPx by remember(item.key) { mutableFloatStateOf(0f) }
                    val swipeThresholdPx = with(density) { 78.dp.toPx() }
                    val cardShape = slid3SlantedShape(skewPx = 14f, flushRight = true)

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Swipe action underlay
                            if (dragOffsetPx != 0f) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = if (dragOffsetPx < 0f) Arrangement.End else Arrangement.Start,
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(cardShape)
                                        .background(
                                            if (dragOffsetPx < 0f) Color(0xFFDC2626).copy(alpha = 0.88f)
                                            else pal.cobalt.copy(alpha = 0.90f)
                                        )
                                        .padding(horizontal = 20.dp)
                                ) {
                                    Text(
                                        text = if (dragOffsetPx < 0f) "HAPUS" else if (item.replyIntent != null) "BALAS" else "BUKA",
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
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
                                    .background(if (isPinned) pal.cobalt.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.96f))
                                    .border(1.5.dp, if (isPinned) pal.orange else pal.cobalt.copy(alpha = 0.85f), cardShape)
                                    .clickable { onOpenNotif(item) }
                            ) {
                                // Left Avatar Box (.brc-msg-avatar-box) with Real App Icon
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(58.dp)
                                        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                                ) {
                                    Slid3AppIcon(
                                        bitmap = iconCache[item.packageName],
                                        fallbackLetter = item.appName,
                                        iconStyle = state.iconStyle,
                                        size = 38.dp
                                    )
                                }

                                // Right Two-Tone Body (.brc-msg-top + .brc-msg-bottom)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isPinned) Color.White else pal.cobalt)
                                            .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = item.sender.uppercase(),
                                                color = if (isPinned) pal.navyDeep else Color.White,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontStyle = FontStyle.Italic,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Text(
                                                text = item.timeLabel,
                                                color = if (isPinned) pal.orange else pal.accent2,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            modifier = Modifier.padding(start = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                contentDescription = "Sematkan",
                                                tint = if (isPinned) pal.orange else Color.White,
                                                modifier = Modifier.size(15.dp).clickable { onTogglePinApp(item.packageName) }
                                            )
                                            Icon(
                                                imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                                contentDescription = "Bisukan",
                                                tint = if (isPinned) pal.navyDeep else Color.White,
                                                modifier = Modifier.size(15.dp).clickable { onToggleMuteApp(item.packageName) }
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Hapus",
                                                tint = if (isPinned) pal.orange else pal.accent2,
                                                modifier = Modifier.size(15.dp).clickable { onDismissNotif(item) }
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 8.dp)
                                    ) {
                                        Text(
                                            text = item.text,
                                            color = if (isPinned) Color.White else pal.navyDeep,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (item.replyIntent != null && item.remoteInput != null && !isReplying) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(pal.orange)
                                                    .clickable {
                                                        replyingKey = item.key
                                                        replyText = ""
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text("BALAS", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Quick Reply Drawer with Preset Chips + IME Send (1:1 HTML L4266-4281)
                        if (isReplying) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 10.dp, top = 6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.navyDeep)
                                    .border(1.dp, pal.accent2.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Siap, segera", "Sebentar ya", "Terima kasih").forEach { quick ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(pal.cobalt)
                                                .clickable {
                                                    onQuickReply(item, quick)
                                                    replyingKey = null
                                                    replyText = ""
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(quick, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(pal.navyBg)
                                            .border(1.dp, pal.accent2, RoundedCornerShape(5.dp))
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        if (replyText.isEmpty()) {
                                            Text(
                                                text = "Ketik balasan cepat ke ${item.sender}...",
                                                color = Color.White.copy(alpha = 0.45f),
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = replyText,
                                            onValueChange = { replyText = it },
                                            singleLine = true,
                                            cursorBrush = SolidColor(pal.accent2),
                                            textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                            keyboardActions = KeyboardActions(
                                                onSend = {
                                                    if (replyText.isNotBlank()) onQuickReply(item, replyText.trim())
                                                    replyingKey = null
                                                    replyText = ""
                                                }
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(pal.orange)
                                            .clickable {
                                                if (replyText.isNotBlank()) onQuickReply(item, replyText.trim())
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

        // Contextual Action Strip (Unmute All + App Pin/Mute when filtered)
        if (state.mutedNotifApps.isNotEmpty() || (selectedFilterPkg != null && selectedFilterPkg != "PINNED")) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.navyDeep.copy(alpha = 0.90f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                if (selectedFilterPkg != null && selectedFilterPkg != "PINNED") {
                    val pkg = selectedFilterPkg!!
                    val isPinned = pkg in state.pinnedNotifApps
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isPinned) pal.orange else pal.cobalt)
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                            .clickable { onTogglePinApp(pkg) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isPinned) "★ PRIORITAS AKTIF" else "☆ JADIKAN PRIORITAS",
                            color = Color.White,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(pal.navyBg)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(5.dp))
                            .clickable {
                                onToggleMuteApp(pkg)
                                selectedFilterPkg = null
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "BISUKAN",
                            color = Color.White,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        )
                    }
                }
                if (state.mutedNotifApps.isNotEmpty()) {
                    Spacer(modifier = Modifier.weight(1f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(pal.orange.copy(alpha = 0.88f))
                            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                            .clickable(onClick = onUnmuteAll)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeOff, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Text(
                            text = "PULIHKAN (${state.mutedNotifApps.size})",
                            color = Color.White,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        )
                    }
                }
            }
        }

        // 4. 1:1 HTML Bottom Thumb Deck (.brc-thumb-deck: Filter Tabs + Clear + Settings)
        Slid3FlatDeck {
            val filterList: @Composable RowScope.() -> Unit = {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        HubFilterPill(
                            label = "SEMUA (${nonMutedNotifs.size})",
                            selected = selectedFilterPkg == null,
                            onClick = { selectedFilterPkg = null }
                        )
                    }
                    item {
                        HubFilterPill(
                            label = "★ ($pinnedCount)",
                            selected = selectedFilterPkg == "PINNED",
                            onClick = { selectedFilterPkg = "PINNED" }
                        )
                    }
                    items(distinctApps, key = { it.first }) { (pkg, appName, count) ->
                        HubFilterPill(
                            label = "${appName.uppercase()} ($count)",
                            selected = selectedFilterPkg == pkg,
                            iconBitmap = iconCache[pkg],
                            iconFallback = appName,
                            iconStyle = state.iconStyle,
                            onClick = { selectedFilterPkg = pkg }
                        )
                    }
                }
            }
            val clearBtn: @Composable () -> Unit = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(pal.navyBg)
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                        .clickable(onClick = onClearAll)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Bersihkan", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            val settingsBtn: @Composable () -> Unit = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(pal.orange)
                        .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                        .clickable(onClick = onOpenSettings)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.leftHanded) {
                    settingsBtn()
                    clearBtn()
                    filterList()
                } else {
                    filterList()
                    clearBtn()
                    settingsBtn()
                }
            }
        }
    }
}

@Composable
private fun HubFilterPill(
    label: String,
    selected: Boolean,
    iconBitmap: ImageBitmap? = null,
    iconFallback: String? = null,
    iconStyle: IconStyleMode = IconStyleMode.ORIGINAL,
    onClick: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) pal.orange else pal.cobalt.copy(alpha = 0.65f))
            .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        if (iconFallback != null) {
            Slid3AppIcon(
                bitmap = iconBitmap,
                fallbackLetter = iconFallback,
                iconStyle = iconStyle,
                size = 15.dp
            )
        }
        Text(
            text = label,
            color = Color.White,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontSize = 10.sp
        )
    }
}
