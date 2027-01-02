package com.vickysegu.slid3.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.AllAppsMode
import com.vickysegu.slid3.model.AppEntry
import com.vickysegu.slid3.model.LauncherStateData
import com.vickysegu.slid3.model.NotifItem
import com.vickysegu.slid3.ui.components.Slid3AppIcon
import com.vickysegu.slid3.ui.components.Slid3FlatDeck
import com.vickysegu.slid3.ui.components.Slid3SubHeader
import com.vickysegu.slid3.ui.components.slid3ChamferShape
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllAppsScreen(
    state: LauncherStateData,
    allApps: List<AppEntry>,
    notifs: List<NotifItem>,
    searchOpen: Boolean,
    onSearchOpenChange: (Boolean) -> Unit,
    iconLoader: suspend (AppEntry) -> ImageBitmap?,
    onToggleMode: () -> Unit,
    onToggleRecentCollapsed: () -> Unit,
    onCycleGridCols: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit
) {
    val pal = LocalSlid3Palette.current
    var query by remember { mutableStateOf("") }
    var activeCat by remember { mutableStateOf("SEMUA") }
    var activeAlphaBubble by remember { mutableStateOf<Char?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val q = query.trim().lowercase()
    val calcResult = remember(q) { evalSimpleCalc(q) }

    // Hidden apps stay hidden EXCEPT when actively searched in [🔍]
    val visibleApps = remember(allApps, state.hiddenApps, q, activeCat) {
        allApps.filter { app ->
            val hidden = app.packageName in state.hiddenApps
            val passesHidden = !hidden || q.isNotEmpty()
            val passesQuery = q.isEmpty() || app.label.lowercase().contains(q) || app.category.lowercase().contains(q)
            val passesCategory = activeCat == "SEMUA" || q.isNotEmpty() || app.category == activeCat
            passesHidden && passesQuery && passesCategory
        }
    }

    val recentList = remember(allApps, state.recentApps, state.hiddenApps) {
        state.recentApps.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg && pkg !in state.hiddenApps } }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Slid3SubHeader(
            title = "All Apps",
            bracketStatus = if (state.allAppsMode == AllAppsMode.LIST) "LIST A-Z" else "FILE GRID"
        )

        // FLUSH COLLAPSIBLE TERAKHIR DIBUKA STRIP
        if (recentList.isNotEmpty() && q.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.navyDeep.copy(alpha = 0.94f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleRecentCollapsed)
                ) {
                    Text(
                        text = "TERAKHIR DIBUKA (${recentList.size})",
                        color = pal.cyan,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    )
                    Text(
                        text = if (state.recentCollapsed) "[+]" else "[−]",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                if (!state.recentCollapsed) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp)
                    ) {
                        recentList.take(6).forEach { app ->
                            var bmp by remember(app.packageName, state.iconPackPackage) { mutableStateOf<ImageBitmap?>(null) }
                            LaunchedEffect(app.packageName, state.iconPackPackage) { bmp = iconLoader(app) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .background(pal.surfaceCard, RoundedCornerShape(4.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                    .clickable { onLaunchApp(app) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Slid3AppIcon(bmp, app.label, state.iconStyle, 20.dp)
                                Text(app.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.2f)))
        }

        // Instant Calculator banner when typing math in [🔍]
        if (calcResult != null) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.orange)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("KALKULATOR INSTAN", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text("= $calcResult", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
        }

        // MAIN BODY: LIST A-Z or FILE MANAGER GRID
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (state.allAppsMode == AllAppsMode.LIST) {
                val listApps = remember(visibleApps, activeCat, q) {
                    if (activeCat == "SEMUA" || q.isNotEmpty()) visibleApps
                    else visibleApps.filter { it.category == activeCat }
                }
                val letters = remember(listApps) {
                    listApps.map { it.label.firstOrNull()?.uppercaseChar() ?: '#' }.distinct().sorted()
                }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(listApps, key = { it.packageName }) { app ->
                        val isHidden = app.packageName in state.hiddenApps
                        var bmp by remember(app.packageName, state.iconPackPackage) { mutableStateOf<ImageBitmap?>(null) }
                        LaunchedEffect(app.packageName, state.iconPackPackage) { bmp = iconLoader(app) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard.copy(alpha = 0.9f), RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(pal.cornerRadiusDp.dp))
                                .combinedClickable(
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) }
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Slid3AppIcon(bmp, app.label, state.iconStyle, 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isHidden) "${app.category} · [TERSEMBUNYI]" else app.category,
                                    color = if (isHidden) pal.orange else pal.cyan.copy(alpha = 0.8f),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }

                // Hidden Niagara A-Z Thumb Rail in lower 60% with 3dp micro-affordance handle
                if (letters.size > 1) {
                    Box(
                        modifier = Modifier
                            .align(if (state.leftHanded) Alignment.BottomStart else Alignment.BottomEnd)
                            .fillMaxHeight(0.6f)
                            .width(26.dp)
                            .pointerInput(letters, listApps) {
                                detectVerticalDragGestures(
                                    onDragEnd = { activeAlphaBubble = null },
                                    onDragCancel = { activeAlphaBubble = null }
                                ) { change, _ ->
                                    change.consume()
                                    val ratio = (change.position.y / size.height).coerceIn(0f, 0.999f)
                                    val idx = (ratio * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                    val targetChar = letters[idx]
                                    activeAlphaBubble = targetChar
                                    val appIdx = listApps.indexOfFirst { (it.label.firstOrNull()?.uppercaseChar() ?: '#') == targetChar }
                                    if (appIdx >= 0) {
                                        scope.launch { listState.scrollToItem(appIdx) }
                                    }
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .align(if (state.leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                                .width(3.dp)
                                .height(64.dp)
                                .background(pal.orange.copy(alpha = 0.78f))
                        )
                    }
                }

                // Floating A-Z Bubble Indicator (matching #alpha-bubble in prototype)
                activeAlphaBubble?.let { ch ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(72.dp)
                            .background(pal.navyDeep.copy(alpha = 0.94f), RoundedCornerShape(14.dp))
                            .border(2.5.dp, pal.accent2, RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = ch.toString(),
                            color = pal.accent2,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            fontSize = 36.sp
                        )
                    }
                }
            } else {
                // FILE MANAGER GRID (Breadcrumb + 12dp Chamfered Folders + Top-Left Unread Badge)
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (activeCat == "SEMUA") "ALL APPS ↘ ROOT" else "ALL APPS ↘ $activeCat",
                            color = pal.cyan,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.clickable { activeCat = "SEMUA" }
                        )
                        Text(
                            text = "${state.gridCols}× GRID",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .background(pal.cobalt, RoundedCornerShape(3.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                                .clickable(onClick = onCycleGridCols)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    if (activeCat == "SEMUA" && q.isEmpty()) {
                        val cats = state.customCategories
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(cats, key = { it }) { catName ->
                                val catApps = visibleApps.filter { it.category == catName }
                                val unreadCount = notifs.count { n -> catApps.any { it.packageName == n.packageName } }
                                val chamfer = slid3ChamferShape(12.dp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(94.dp)
                                        .clip(chamfer)
                                        .background(pal.surfaceCard)
                                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), chamfer)
                                        .clickable { activeCat = catName }
                                ) {
                                    // 3dp accent top bar
                                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(pal.orange))
                                    // Unread badge safely at TOP-LEFT (clear of top-right chamfer!)
                                    if (unreadCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(start = 8.dp, top = 8.dp)
                                                .background(pal.orange, RoundedCornerShape(3.dp))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text("$unreadCount", color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.sp)
                                        }
                                    }
                                    Column(
                                        verticalArrangement = Arrangement.Bottom,
                                        modifier = Modifier.fillMaxSize().padding(10.dp)
                                    ) {
                                        Text(
                                            text = catName,
                                            color = Color.White,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Black,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${catApps.size} APPS",
                                            color = pal.cyan,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val gridApps = if (q.isNotEmpty()) visibleApps else visibleApps.filter { it.category == activeCat }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(state.gridCols),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(gridApps, key = { it.packageName }) { app ->
                                var bmp by remember(app.packageName, state.iconPackPackage) { mutableStateOf<ImageBitmap?>(null) }
                                LaunchedEffect(app.packageName, state.iconPackPackage) { bmp = iconLoader(app) }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pal.surfaceCard.copy(alpha = 0.7f))
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app) }
                                        )
                                        .padding(6.dp)
                                ) {
                                    Slid3AppIcon(bmp, app.label, state.iconStyle, 38.dp)
                                    Text(
                                        text = app.label,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // CLEAN FLAT BOTTOM CONSOLE DECK
        Slid3FlatDeck {
            if (searchOpen) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.surfaceCard, RoundedCornerShape(4.dp))
                        .border(1.5.dp, pal.orange, RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = pal.cyan, modifier = Modifier.size(16.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        cursorBrush = SolidColor(pal.orange),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Cari app / hitung (mis. 45*12)...", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                            inner()
                        }
                    )
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp).clickable {
                            query = ""
                            onSearchOpenChange(false)
                        }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val chipsRow: @Composable RowScope.() -> Unit = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
                    ) {
                        val allCats = listOf("SEMUA") + state.customCategories
                        allCats.forEach { c ->
                            val sel = activeCat == c
                            Text(
                                text = c,
                                color = Color.White,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .background(if (sel) pal.orange else pal.cobalt.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                    .border(1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                    .clickable { activeCat = c }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                val controlsRow: @Composable () -> Unit = {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .background(if (searchOpen) pal.orange else pal.cobalt, RoundedCornerShape(4.dp))
                                .border(1.5.dp, Color.White, RoundedCornerShape(4.dp))
                                .clickable { onSearchOpenChange(!searchOpen) }
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Cari", tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .background(pal.orange, RoundedCornerShape(4.dp))
                                .border(1.5.dp, Color.White, RoundedCornerShape(4.dp))
                                .clickable(onClick = onToggleMode)
                        ) {
                            Icon(
                                if (state.allAppsMode == AllAppsMode.LIST) Icons.Default.GridView else Icons.Default.ViewList,
                                contentDescription = "Mode",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
                if (state.leftHanded) {
                    controlsRow()
                    chipsRow()
                } else {
                    chipsRow()
                    controlsRow()
                }
            }
        }
    }
}

private fun evalSimpleCalc(expr: String): String? {
    if (expr.length < 3 || !expr.matches(Regex("""^[0-9.+\-*/()\s]+$"""))) return null
    val m = Regex("""^\s*(-?[0-9.]+)\s*([+\-*/])\s*(-?[0-9.]+)\s*$""").matchEntire(expr) ?: return null
    val a = m.groupValues[1].toDoubleOrNull() ?: return null
    val b = m.groupValues[3].toDoubleOrNull() ?: return null
    val res = when (m.groupValues[2]) {
        "+" -> a + b
        "-" -> a - b
        "*" -> a * b
        "/" -> if (b != 0.0) a / b else return null
        else -> return null
    }
    return if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.2f", res)
}
