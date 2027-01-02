package com.vickysegu.slid3.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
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
import com.vickysegu.slid3.ui.components.*
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private sealed interface AlphaRowItem {
    data class Header(val letter: String, val count: Int) : AlphaRowItem
    data class App(val entry: AppEntry) : AlphaRowItem
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllAppsScreen(
    state: LauncherStateData,
    allApps: List<AppEntry>,
    iconCache: Map<String, ImageBitmap>,
    notifCounts: Map<String, Int>,
    notifications: List<NotifItem> = emptyList(),
    initialFocusSearch: Boolean,
    onSearchFocusConsumed: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onModeChange: (AllAppsMode) -> Unit,
    onCycleGridCols: () -> Unit = {},
    onOpenManageCategories: () -> Unit = {},
    onScrubTick: () -> Unit = {},
    onToggleRecentCollapsed: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val searchFocusRequester = remember { FocusRequester() }

    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var openedFolder by remember { mutableStateOf<String?>(null) }
    var activeCat by remember { mutableStateOf("SEMUA") }
    var showHiddenApps by remember { mutableStateOf(false) }

    BackHandler(enabled = searchExpanded || openedFolder != null) {
        if (searchExpanded) {
            searchQuery = ""
            searchExpanded = false
        } else if (openedFolder != null) {
            openedFolder = null
        }
    }

    LaunchedEffect(initialFocusSearch) {
        if (initialFocusSearch) {
            searchExpanded = true
            onSearchFocusConsumed()
        }
    }

    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(state.hiddenApps) {
        if (state.hiddenApps.isEmpty()) showHiddenApps = false
    }

    val allAppsResolved = remember(allApps, state.categoryOverrides) {
        allApps.map { app ->
            val overridden = state.categoryOverrides[app.packageName]
            if (!overridden.isNullOrBlank()) app.copy(category = overridden) else app
        }.sortedBy { it.label.lowercase() }
    }

    val visibleApps = remember(allAppsResolved, state.hiddenApps, showHiddenApps, searchQuery) {
        val q = searchQuery.trim()
        allAppsResolved.filter { q.isNotEmpty() || showHiddenApps || it.packageName !in state.hiddenApps }
    }

    val categories = remember(visibleApps, state.customCategories) {
        val base = state.customCategories
        val extra = visibleApps.map { it.category }.distinct().filter { it !in base }
        base + extra
    }
    val listCategories = remember(categories) { listOf("SEMUA") + categories }

    LaunchedEffect(categories) {
        if (openedFolder != null && openedFolder !in categories) openedFolder = null
        if (activeCat != "SEMUA" && activeCat !in categories) activeCat = "SEMUA"
    }

    val filteredApps = remember(visibleApps, searchQuery, activeCat) {
        val q = searchQuery.trim().lowercase()
        visibleApps.filter { app ->
            val passesCategory = activeCat == "SEMUA" || q.isNotEmpty() || app.category == activeCat
            val passesQuery = q.isEmpty() || app.label.lowercase().contains(q) || app.category.lowercase().contains(q)
            passesCategory && passesQuery
        }
    }

    val latestNotifByPkg = remember(notifications) {
        notifications.groupBy { it.packageName }.mapValues { it.value.first() }
    }

    // Instant Calculator (supports parentheses, unary minus, id-ID formatting)
    val calcResult = remember(searchQuery) { evaluateSimpleMath(searchQuery) }

    val recentEntries = remember(visibleApps, state.recentApps) {
        val byPkg = visibleApps.associateBy { it.packageName }
        state.recentApps.mapNotNull { byPkg[it] }.take(4)
    }

    // Alphabet-grouped rows + letter-to-index lookup for the Alphabet Glider
    val (alphaItems, letterToIndex, availableLetters) = remember(filteredApps) {
        val grouped = filteredApps.groupBy { app ->
            val ch = app.label.firstOrNull()?.uppercaseChar() ?: '#'
            if (ch in 'A'..'Z') ch.toString() else "#"
        }.toSortedMap(compareBy<String> { if (it == "#") "ZZ" else it })

        val rows = ArrayList<AlphaRowItem>(filteredApps.size + grouped.size)
        val idxMap = LinkedHashMap<String, Int>()
        grouped.forEach { (letter, appsInGroup) ->
            idxMap[letter] = rows.size
            rows.add(AlphaRowItem.Header(letter, appsInGroup.size))
            appsInGroup.forEach { rows.add(AlphaRowItem.App(it)) }
        }
        Triple(rows, idxMap, idxMap.keys.toList())
    }

    var gliderActive by remember { mutableStateOf(false) }
    var activeLetter by remember { mutableStateOf<String?>(null) }
    var gliderHeightPx by remember { mutableIntStateOf(1) }

    fun jumpToLetterAtY(y: Float) {
        if (availableLetters.isEmpty()) return
        val idx = ((y / gliderHeightPx.toFloat()) * availableLetters.size)
            .toInt()
            .coerceIn(0, availableLetters.lastIndex)
        val letter = availableLetters[idx]
        if (letter != activeLetter) {
            activeLetter = letter
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onScrubTick()
            val targetIdx = letterToIndex[letter]
            if (targetIdx != null) {
                scope.launch { listState.scrollToItem(targetIdx) }
            }
        }
    }

    val isListMode = state.allAppsMode == AllAppsMode.LIST

    Column(modifier = modifier.fillMaxSize()) {
        // 1. Clean Sub-Header with Grid Icon + Preset Title Ornament + Optional Hidden Toggle
        Slid3SubHeader(
            title = "All Apps",
            bracketStatus = if (isListMode) "LIST A-Z" else "FILE GRID",
            presetId = state.presetId,
            leadingIcon = Icons.Rounded.GridView,
            rightContent = if (state.hiddenApps.isNotEmpty()) {
                {
                    Text(
                        text = if (showHiddenApps) "SEMBUNYI" else "HIDDEN ${state.hiddenApps.size}",
                        color = if (showHiddenApps) pal.ink else Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (showHiddenApps) pal.accent2 else pal.orange.copy(alpha = 0.88f))
                            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .clickable { showHiddenApps = !showHiddenApps }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            } else null,
            onTitleClick = {
                if (openedFolder != null) {
                    openedFolder = null
                } else if (isListMode) {
                    scope.launch { listState.animateScrollToItem(0) }
                } else {
                    onBackHome()
                }
            }
        )

        // 2. Main Scrollable Area (Recents + Instant Calc + List/Grid + Visible Alphabet Glider)
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Collapsible 4-Column Recent Apps Strip
                if (searchQuery.isEmpty() && recentEntries.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(pal.navyDeep.copy(alpha = 0.52f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onToggleRecentCollapsed)
                                .padding(bottom = if (state.recentCollapsed) 0.dp else 6.dp)
                        ) {
                            Text(
                                text = if (state.recentCollapsed) "TERAKHIR DIBUKA (${recentEntries.size}) ▸" else "TERAKHIR DIBUKA ↘",
                                color = pal.accent2,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = if (state.recentCollapsed) "[+]" else "[-]",
                                color = Color.White.copy(alpha = 0.78f),
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp
                            )
                        }
                        if (!state.recentCollapsed) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                for (slotIdx in 0 until 4) {
                                    val app = recentEntries.getOrNull(slotIdx)
                                    if (app != null) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(pal.cobalt.copy(alpha = 0.78f))
                                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                                .combinedClickable(
                                                    onClick = { onLaunchApp(app) },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onAppLongPress(app)
                                                    }
                                                )
                                                .padding(vertical = 6.dp, horizontal = 4.dp)
                                        ) {
                                            Slid3AppIcon(
                                                bitmap = iconCache[app.packageName],
                                                fallbackLetter = app.label,
                                                iconStyle = state.iconStyle,
                                                size = 26.dp
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = app.label,
                                                color = Color.White,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontStyle = FontStyle.Italic,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Instant Calculator Card when typing math in Search
                if (calcResult != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.cobalt)
                            .border(1.5.dp, pal.accent2, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("KALKULATOR INSTAN", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("= $calcResult", color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 16.sp)
                    }
                }

                if (isListMode) {
                    // Category Filter Chips in List Mode (1:1 HTML)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(listCategories, key = { "list_category_$it" }) { cat ->
                            val sel = activeCat == cat
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (sel) pal.orange else pal.cobalt.copy(alpha = 0.65f))
                                    .border(
                                        1.dp,
                                        if (sel) Color.White else Color.White.copy(alpha = 0.22f),
                                        RoundedCornerShape(5.dp)
                                    )
                                    .clickable { activeCat = cat }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIconVector(cat, state.categoryIcons[cat]),
                                    contentDescription = cat,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = cat,
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
                            }
                        }
                    }

                    if (filteredApps.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp)
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "Aplikasi \"$searchQuery\" tidak ditemukan."
                                } else {
                                    "Belum ada aplikasi di kategori $activeCat."
                                },
                                color = Color.White.copy(alpha = 0.72f),
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        // LIST A-Z MODE
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            contentPadding = PaddingValues(
                                start = if (state.leftHanded) 32.dp else 12.dp,
                                end = if (state.leftHanded) 12.dp else 32.dp,
                                top = 4.dp,
                                bottom = 14.dp
                            ),
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        ) {
                            items(
                                items = alphaItems,
                                key = { item ->
                                    when (item) {
                                        is AlphaRowItem.Header -> "hdr_${item.letter}"
                                        is AlphaRowItem.App -> "app_${item.entry.packageName}"
                                    }
                                }
                            ) { item ->
                                when (item) {
                                    is AlphaRowItem.Header -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(pal.navyDeep.copy(alpha = 0.80f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(Modifier.width(4.dp).height(15.dp).background(pal.orange))
                                                Text(
                                                    text = item.letter,
                                                    color = pal.accent2,
                                                    fontFamily = pal.displayFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontStyle = FontStyle.Italic,
                                                    fontSize = 14.sp,
                                                    letterSpacing = 1.2.sp
                                                )
                                            }
                                            Text(
                                                text = "${item.count}",
                                                color = Color.White.copy(alpha = 0.58f),
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    is AlphaRowItem.App -> {
                                        val app = item.entry
                                        val isFav = app.packageName in state.favorites
                                        val isHidden = app.packageName in state.hiddenApps
                                        val unread = notifCounts[app.packageName] ?: 0
                                        val latestNotif = latestNotifByPkg[app.packageName]
                                        val shape = slid3SlantedShape(skewPx = 10f, flushLeft = false)

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .clip(shape)
                                                .background(
                                                    if (isHidden) pal.navyDeep.copy(alpha = 0.55f)
                                                    else pal.surfaceCard.copy(alpha = 0.88f)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isHidden) pal.orange.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.24f),
                                                    shape
                                                )
                                                .combinedClickable(
                                                    onClick = { onLaunchApp(app) },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onAppLongPress(app)
                                                    }
                                                )
                                                .padding(horizontal = 12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(4.dp)
                                                        .height(26.dp)
                                                        .background(if (isFav) pal.orange else Color(0xFF38BDF8))
                                                )
                                                Box {
                                                    Slid3AppIcon(
                                                        bitmap = iconCache[app.packageName],
                                                        fallbackLetter = app.label,
                                                        iconStyle = state.iconStyle,
                                                        size = 34.dp
                                                    )
                                                    if (unread > 0) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(0xFFFF3B30))
                                                                .border(1.2.dp, Color.White, CircleShape)
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (isHidden) "${app.label} [HIDDEN]" else app.label,
                                                        color = Color.White,
                                                        fontFamily = pal.displayFont,
                                                        fontWeight = FontWeight.Bold,
                                                        fontStyle = FontStyle.Italic,
                                                        fontSize = 13.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (latestNotif != null && unread > 0) {
                                                        Text(
                                                            text = "${latestNotif.sender}: ${latestNotif.text}",
                                                            color = Color(0xFFFDE68A),
                                                            fontSize = 9.5.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    } else {
                                                        Text(
                                                            text = app.category,
                                                            color = Color.White.copy(alpha = 0.56f),
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold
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
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(pal.orange)
                                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                                    ) {
                                                        Text(unread.toString(), color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                                                    }
                                                }
                                                Icon(
                                                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = "Favorit",
                                                    tint = if (isFav) pal.orange else Color.White.copy(alpha = 0.45f),
                                                    modifier = Modifier
                                                        .size(19.dp)
                                                        .clickable { onToggleFavorite(app.packageName) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // FILE GRID MODE (Breadcrumb + Chamfered Folder Tiles -> App Grid)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable { openedFolder = null }
                        ) {
                            Text(
                                text = "ALL APPS",
                                color = if (openedFolder != null) pal.accent2 else Color.White,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 11.5.sp
                            )
                            Text("/", color = pal.accent2, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(
                                text = if (searchQuery.isNotBlank()) "CARI (${filteredApps.size})" else (openedFolder ?: "${categories.size} FOLDER"),
                                color = if (openedFolder != null || searchQuery.isNotBlank()) pal.orange else Color.White.copy(alpha = 0.72f),
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "${state.gridCols}x",
                            color = pal.accent2,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(pal.navyDeep.copy(alpha = 0.85f))
                                .border(1.dp, pal.accent2.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                .clickable(onClick = onCycleGridCols)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (openedFolder == null && searchQuery.isBlank()) {
                        val folderCols = (state.gridCols - 1).coerceIn(2, 4)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(folderCols),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        ) {
                            items(categories, key = { "folder_$it" }) { catName ->
                                val appsInCat = visibleApps.filter { it.category == catName }
                                val catUnread = appsInCat.sumOf { notifCounts[it.packageName] ?: 0 }
                                val chamfer = slid3ChamferShape(12.dp)

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openedFolder = catName }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(chamfer)
                                            .background(pal.cobalt.copy(alpha = 0.84f))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.42f), chamfer)
                                    ) {
                                        // 3dp Orange Top Accent Bar (1:1 HTML .brc-fm-thumb.is-folder::before)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .align(Alignment.TopCenter)
                                                .background(pal.orange)
                                        )
                                        // Density-exact dog-ear fold matching 12dp chamfer
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val c = 12.dp.toPx()
                                            drawPath(
                                                Path().apply {
                                                    moveTo(size.width - c, 0f)
                                                    lineTo(size.width, c)
                                                    lineTo(size.width - c, c)
                                                    close()
                                                },
                                                color = Color.White.copy(alpha = 0.28f)
                                            )
                                        }

                                        if (catUnread > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(7.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(pal.orange)
                                                    .border(1.dp, Color.White, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text("$catUnread", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                            }
                                        }

                                        Icon(
                                            imageVector = categoryIconVector(catName, state.categoryIcons[catName]),
                                            contentDescription = catName,
                                            tint = Color.White,
                                            modifier = Modifier.align(Alignment.Center).size(30.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = catName,
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "${appsInCat.size} aplikasi",
                                        color = pal.accent2.copy(alpha = 0.80f),
                                        fontSize = 9.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        val gridApps = remember(visibleApps, filteredApps, openedFolder, searchQuery) {
                            if (searchQuery.isNotBlank()) filteredApps
                            else visibleApps.filter { it.category == openedFolder }
                        }
                        if (gridApps.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp)
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        "Aplikasi \"$searchQuery\" tidak ditemukan."
                                    } else {
                                        "Folder kosong. Tahan aplikasi lain untuk memindahkannya ke sini."
                                    },
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            val iconSizeDp = when (state.gridCols) {
                                3 -> 46.dp
                                5 -> 30.dp
                                else -> 38.dp
                            }
                            val labelSizeSp = when (state.gridCols) {
                                3 -> 11.5.sp
                                5 -> 9.sp
                                else -> 10.sp
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(state.gridCols),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f)
                            ) {
                                items(gridApps, key = { "grid_${it.packageName}" }) { app ->
                                    val unread = notifCounts[app.packageName] ?: 0
                                    val isFav = app.packageName in state.favorites
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(pal.navyDeep.copy(alpha = 0.72f))
                                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                                            .combinedClickable(
                                                onClick = { onLaunchApp(app) },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onAppLongPress(app)
                                                }
                                            )
                                            .padding(vertical = 10.dp, horizontal = 6.dp)
                                    ) {
                                        Box {
                                            Slid3AppIcon(
                                                bitmap = iconCache[app.packageName],
                                                fallbackLetter = app.label,
                                                iconStyle = state.iconStyle,
                                                size = iconSizeDp
                                            )
                                            if (isFav) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Star,
                                                    contentDescription = "Favorit",
                                                    tint = Color(0xFFFBBF24),
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .offset(x = (-3).dp, y = (-3).dp)
                                                        .size(12.dp)
                                                )
                                            }
                                            if (unread > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(pal.orange)
                                                        .border(1.dp, Color.White, CircleShape)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = app.label,
                                            color = Color.White,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = labelSizeSp,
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

            // ============================================================
            // REAL VISIBLE ALPHABET GLIDER (#alpha-rail + #alpha-bubble)
            // Single unified awaitEachGesture pointerInput (no tap/drag conflict)
            // ============================================================
            if (isListMode && availableLetters.isNotEmpty()) {
                val railAlign = if (state.leftHanded) Alignment.CenterStart else Alignment.CenterEnd
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(railAlign)
                        .fillMaxHeight(0.95f)
                        .width(28.dp)
                        .padding(vertical = 4.dp)
                        .onSizeChanged { gliderHeightPx = it.height.coerceAtLeast(1) }
                        .pointerInput(availableLetters, letterToIndex) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                gliderActive = true
                                jumpToLetterAtY(down.position.y)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    change.consume()
                                    jumpToLetterAtY(change.position.y)
                                }
                                gliderActive = false
                                activeLetter = null
                            }
                        }
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(20.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.navyDeep.copy(alpha = if (gliderActive) 0.94f else 0.56f))
                            .border(
                                width = 1.dp,
                                color = if (gliderActive) pal.orange else Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(vertical = 2.dp)
                    ) {
                        availableLetters.forEach { letter ->
                            val isCur = letter == activeLetter
                            Text(
                                text = letter,
                                color = if (isCur) pal.orange else Color.White.copy(alpha = if (gliderActive) 0.95f else 0.72f),
                                fontFamily = pal.displayFont,
                                fontWeight = if (isCur) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = if (isCur) 10.sp else 8.sp,
                                lineHeight = 9.sp
                            )
                        }
                    }
                }

                // Floating #alpha-bubble beside the Alphabet Glider (54dp RoundedCornerShape(16.dp))
                androidx.compose.animation.AnimatedVisibility(
                    visible = gliderActive && activeLetter != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.85f),
                    modifier = Modifier
                        .align(if (state.leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(
                            start = if (state.leftHanded) 46.dp else 0.dp,
                            end = if (state.leftHanded) 0.dp else 46.dp
                        )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(pal.orange)
                            .border(2.5.dp, Color.White, RoundedCornerShape(16.dp))
                    ) {
                        Text(
                            text = activeLetter.orEmpty(),
                            color = Color.White,
                            fontFamily = pal.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = 26.sp
                        )
                    }
                }
            }
        }

        // ============================================================
        // 3. 1:1 HTML BOTTOM THUMB DECK (.brc-thumb-deck) with Left-Handed Support
        // ============================================================
        Slid3FlatDeck {
            if (searchExpanded) {
                val closeBtn: @Composable () -> Unit = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.orange)
                            .clickable {
                                searchQuery = ""
                                searchExpanded = false
                            }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                val searchInput: @Composable RowScope.() -> Unit = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.navyBg)
                            .border(1.5.dp, pal.accent2, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = pal.accent2, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("Cari app, kategori, atau hitung (12+8)*2...", color = Color.White.copy(alpha = 0.50f), fontSize = 11.5.sp)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                cursorBrush = SolidColor(pal.accent2),
                                textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.leftHanded) {
                        closeBtn()
                        searchInput()
                    } else {
                        searchInput()
                        closeBtn()
                    }
                }
            } else {
                val deckMainSlot: @Composable RowScope.() -> Unit = {
                    if (!isListMode) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            item {
                                val sel = openedFolder == null
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (sel) pal.orange else pal.cobalt.copy(alpha = 0.65f))
                                        .border(1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.22f), RoundedCornerShape(5.dp))
                                        .clickable { openedFolder = null }
                                        .padding(horizontal = 9.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Rounded.GridView, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    if (sel) {
                                        Text("SEMUA", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    }
                                }
                            }
                            items(categories, key = { "chip_$it" }) { cat ->
                                val sel = openedFolder == cat
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (sel) pal.orange else pal.cobalt.copy(alpha = 0.65f))
                                        .border(1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.22f), RoundedCornerShape(5.dp))
                                        .clickable { openedFolder = cat }
                                        .padding(horizontal = 9.dp, vertical = 7.dp)
                                ) {
                                    Icon(categoryIconVector(cat, state.categoryIcons[cat]), contentDescription = cat, tint = Color.White, modifier = Modifier.size(14.dp))
                                    if (sel) {
                                        Text(cat, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "[${filteredApps.size}]",
                                color = pal.accent2,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "SLIDE TEPI A-Z · TAHAN GRID = KATEGORI",
                                color = Color.White.copy(alpha = 0.80f),
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val searchBtn: @Composable () -> Unit = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 36.dp, height = 34.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(pal.cobalt)
                            .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                            .clickable { searchExpanded = true }
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Cari", tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                }

                val modeToggleBtn: @Composable () -> Unit = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 40.dp, height = 34.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(pal.orange)
                            .border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(7.dp))
                            .combinedClickable(
                                onClick = {
                                    openedFolder = null
                                    onModeChange(if (state.allAppsMode == AllAppsMode.LIST) AllAppsMode.GRID else AllAppsMode.LIST)
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenManageCategories()
                                }
                            )
                    ) {
                        Icon(
                            imageVector = if (state.allAppsMode == AllAppsMode.LIST) Icons.Rounded.GridView else Icons.Rounded.FormatListBulleted,
                            contentDescription = "Ganti Mode / Tahan Atur Kategori",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.leftHanded) {
                        modeToggleBtn()
                        searchBtn()
                        deckMainSlot()
                    } else {
                        deckMainSlot()
                        searchBtn()
                        modeToggleBtn()
                    }
                }
            }
        }
    }
}

private class Slid3MathParser(private val expr: String) {
    var pos: Int = 0
    private fun peek(): Char? = expr.getOrNull(pos)

    fun parseExpr(): Double {
        var v = parseTerm()
        while (peek() == '+' || peek() == '-') {
            val op = expr[pos++]
            val r = parseTerm()
            v = if (op == '+') v + r else v - r
        }
        return v
    }

    private fun parseTerm(): Double {
        var v = parseFactor()
        while (peek() == '*' || peek() == '/') {
            val op = expr[pos++]
            val r = parseFactor()
            if (op == '/' && r == 0.0) throw ArithmeticException("div0")
            v = if (op == '*') v * r else v / r
        }
        return v
    }

    private fun parseFactor(): Double = when (peek()) {
        '+' -> { pos++; parseFactor() }
        '-' -> { pos++; -parseFactor() }
        '(' -> {
            pos++
            val v = parseExpr()
            if (peek() != ')') throw IllegalArgumentException("unclosed")
            pos++
            v
        }
        else -> {
            val start = pos
            while (peek()?.let { it in '0'..'9' || it == '.' } == true) pos++
            if (pos == start) throw IllegalArgumentException("nan")
            expr.substring(start, pos).toDouble()
        }
    }
}

/** Recursive-descent arithmetic evaluator supporting (), unary -, + - * / and id-ID formatting */
private fun evaluateSimpleMath(raw: String): String? {
    val expr = raw.trim().replace(",", ".").replace(" ", "")
    if (expr.length < 3 || !expr.any { it in "+-*/" }) return null
    if (!expr.all { it in "0123456789.+-*/()" }) return null
    return runCatching {
        val parser = Slid3MathParser(expr)
        val result = parser.parseExpr()
        if (parser.pos != expr.length || result.isNaN() || result.isInfinite()) return null
        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
        nf.format(result)
    }.getOrNull()
}
