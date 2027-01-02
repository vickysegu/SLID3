package com.vickysegu.slid3.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.LauncherStateData
import com.vickysegu.slid3.model.NotifItem
import com.vickysegu.slid3.ui.components.Slid3FlatDeck
import com.vickysegu.slid3.ui.components.Slid3MicroBarcode
import com.vickysegu.slid3.ui.components.Slid3SubHeader
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette

@Composable
fun NotifHubScreen(
    state: LauncherStateData,
    notifs: List<NotifItem>,
    notifListenerEnabled: Boolean,
    onOpenNotif: (NotifItem) -> Unit,
    onDismissNotif: (NotifItem) -> Unit,
    onSendQuickReply: (NotifItem, String) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onMuteApp: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenNotifListenerSettings: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    var activeFilter by remember { mutableStateOf("ALL") }
    var activeIdx by remember { mutableIntStateOf(0) }
    var replyingKey by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }

    val visibleNotifs = remember(notifs, state.mutedNotifApps, state.pinnedNotifApps) {
        notifs.filter { it.packageName !in state.mutedNotifApps }
            .sortedBy { if (it.packageName in state.pinnedNotifApps) 0 else 1 }
    }
    val filtered = remember(visibleNotifs, activeFilter, state.pinnedNotifApps) {
        when (activeFilter) {
            "ALL" -> visibleNotifs
            "PINNED" -> visibleNotifs.filter { it.packageName in state.pinnedNotifApps }
            else -> visibleNotifs.filter { it.packageName == activeFilter }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Slid3SubHeader(
            title = "Notif Hub",
            bracketStatus = "${visibleNotifs.size} AKTIF",
            onTitleClick = { activeFilter = "ALL" }
        )

        if (!notifListenerEnabled) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.orange.copy(alpha = 0.22f))
                    .border(1.dp, pal.orange)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AKSES NOTIFIKASI BELUM AKTIF",
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Izinkan SLID3 membaca notifikasi & kontrol media",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 10.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "IZINKAN ↗",
                    color = Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.orange)
                        .clickable(onClick = onOpenNotifListenerSettings)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .background(pal.navyDeep, RoundedCornerShape(8.dp))
                        .border(1.5.dp, pal.accent2.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(24.dp)
                ) {
                    Text(
                        text = "ALL CLEAR // NO SIGNAL",
                        color = pal.accent2,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.sp,
                        letterSpacing = 1.6.sp
                    )
                    Slid3MicroBarcode(color = pal.accent2.copy(alpha = 0.8f))
                    Text(
                        text = if (notifListenerEnabled) {
                            "Semua kanal notifikasi bersih. Notifikasi baru akan muncul otomatis di sini."
                        } else {
                            "Aktifkan Akses Notifikasi agar semua pesan masuk, balas cepat, dan judul lagu tampil otomatis."
                        },
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )
                    if (!notifListenerEnabled) {
                        Text(
                            text = "BUKA PENGATURAN AKSES NOTIFIKASI ↗",
                            color = pal.ink,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.accent2)
                                .clickable(onClick = onOpenNotifListenerSettings)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        } else {
            // FLUSH-LEFT TWO-TONE SLID3 CARDS
            LazyColumn(
                contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                itemsIndexed(filtered, key = { _, n -> n.key }) { idx, item ->
                    val isActive = idx == activeIdx
                    val cardShape = RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 10.dp, bottomEnd = 10.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = if (isActive) 12.dp else 22.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(if (isActive) pal.orange else pal.cobalt)
                                .border(1.5.dp, if (isActive) pal.accent2 else Color.White.copy(alpha = 0.35f), cardShape)
                                .clickable {
                                    activeIdx = idx
                                    onOpenNotif(item)
                                }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${item.appName.uppercase()} · ${item.sender}",
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val isPinned = item.packageName in state.pinnedNotifApps
                                    Text(
                                        text = if (isPinned) "★" else "☆",
                                        color = if (isPinned) pal.accent2 else Color.White.copy(alpha = 0.72f),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp,
                                        modifier = Modifier.clickable { onTogglePinApp(item.packageName) }.padding(horizontal = 2.dp)
                                    )
                                    Text(
                                        text = "MUTE",
                                        color = Color.White.copy(alpha = 0.80f),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.5.sp,
                                        modifier = Modifier
                                            .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                                            .clickable { onMuteApp(item.packageName) }
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                    Text(
                                        text = item.timeLabel,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 5.dp, bottom = 5.dp)
                                    .background(Color.White, RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = item.text,
                                    color = pal.navyDeep,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.replyIntent != null) {
                                    Text(
                                        text = "BALAS",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        modifier = Modifier
                                            .background(pal.cobalt, RoundedCornerShape(4.dp))
                                            .clickable {
                                                replyingKey = if (replyingKey == item.key) null else item.key
                                                replyText = ""
                                            }
                                            .padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(Color.Black.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                                        .clickable { onDismissNotif(item) }
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Tutup", tint = pal.navyDeep, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        if (replyingKey == item.key) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, start = 10.dp)
                                    .background(pal.navyDeep, RoundedCornerShape(6.dp))
                                    .border(1.dp, pal.accent2, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                BasicTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                    cursorBrush = SolidColor(pal.orange),
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { inner ->
                                        if (replyText.isEmpty()) Text("Balas cepat ke ${item.sender}...", color = Color.White.copy(alpha = 0.5f), fontSize = 11.5.sp)
                                        inner()
                                    }
                                )
                                Text(
                                    text = "KIRIM ►",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .background(pal.orange, RoundedCornerShape(4.dp))
                                        .clickable {
                                            if (replyText.isNotBlank()) {
                                                onSendQuickReply(item, replyText.trim())
                                                replyingKey = null
                                                replyText = ""
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // BOTTOM FILTER DECK + SETTINGS TRIGGER
        Slid3FlatDeck {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
                ) {
                    val appGroups = visibleNotifs.groupBy { it.packageName }
                    val tabs = buildList {
                        add("ALL" to "SEMUA (${visibleNotifs.size})")
                        appGroups.forEach { (pkg, list) ->
                            add(pkg to "${list.first().appName} (${list.size})")
                        }
                    }
                    tabs.forEach { (k, label) ->
                        val sel = activeFilter == k
                        Text(
                            text = label,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .background(if (sel) pal.orange else pal.cobalt.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                .border(1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                .clickable { activeFilter = k }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .background(pal.cobalt, RoundedCornerShape(4.dp))
                        .border(1.5.dp, Color.White, RoundedCornerShape(4.dp))
                        .clickable(onClick = onClearAll)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Bersihkan", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .background(pal.orange, RoundedCornerShape(4.dp))
                        .border(1.5.dp, Color.White, RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenSettings)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = Color.White, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}
