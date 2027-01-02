package com.vickysegu.slid3.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import com.vickysegu.slid3.ui.components.*
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette
import kotlinx.coroutines.launch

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
    initialFocusSearch: Boolean,
    onSearchFocusConsumed: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onModeChange: (AllAppsMode) -> Unit,
    onToggleRecentCollapsed: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var searchQuery by remember { mutableStateOf("") }
    var openedFolder by remember { mutableStateOf<String?>(null) }
    var activeCat by remember { mutableStateOf("SEMUA") }

    LaunchedEffect(initialFocusSearch) {
        if (initialFocusSearch) {
            onSearchFocusConsumed()
        }
    }

    // Visible apps (exclude hidden) with effective category override applied
    val visibleApps = remember(allApps, state.hiddenApps, state.categoryOverrides) {
        allApps
            .filter { it.packageName !in state.hiddenApps }
            .map { app ->
                val overridden = state.categoryOverrides[app.packageName]
                if (!overridden.isNullOrBlank()) app.copy(category = overridden) else app
            }
            .sortedBy { it.label.lowercase() }
    }

    val filteredApps = remember(visibleApps, searchQuery, activeCat) {
        val q = searchQuery.trim().lowercase()
        visibleApps.filter { app ->
            val passesCategory = activeCat == "SEMUA" || q.isNotEmpty() || app.category == activeCat
            val passesQuery = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.category.lowercase().contains(q)
            passesCategory && passesQuery
        }
    }

    val listCategories = remember(visibleApps) {
        listOf("SEMUA") + visibleApps.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }

    // Recent apps list
    val recentEntries = remember(visibleApps, state.recentApps) {
        val byPkg = visibleApps.associateBy { it.packageName }
        state.recentApps.mapNotNull { byPkg[it] }.take(6)
    }

    // Build Alphabet-grouped list + letter-to-index lookup for Niagara A-Z Rail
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

    // Niagara A-Z Rail interaction state
    var railActive by remember { mutableStateOf(false) }
    var activeLetter by remember { mutableStateOf<String?>(null) }
    var railHeightPx by remember { mutableIntStateOf(1) }

    fun jumpToLetterAtY(y: Float) {
        if (availableLetters.isEmpty()) return
        val idx = ((y / railHeightPx.toFloat()) * availableLetters.size)
            .toInt()
            .coerceIn(0, availableLetters.lastIndex)
        val letter = availableLetters[idx]
        if (letter != activeLetter) {
            activeLetter = letter
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val targetIdx = letterToIndex[letter]
            if (targetIdx != null) {
                scope.launch { listState.scrollToItem(targetIdx) }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 1. Sub-Header with Preset Title Ornament
        Slid3SubHeader(
            title = "ALL APPS",
            bracketStatus = "${filteredApps.size} APP",
            presetId = state.presetId,
            onTitleClick = onBackHome
        )

        // 2. Search Bar + Mode Toggle (LIST A-Z vs FILE GRID)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(pal.navyDeep.copy(alpha = 0.90f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = pal.accent2, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Cari aplikasi...",
                            color = Color.White.copy(alpha = 0.50f),
                            fontSize = 12.5.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        cursorBrush = SolidColor(pal.accent2),
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus",
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }

            // Mode switcher buttons
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(pal.navyDeep)
                    .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            ) {
                ModePillBtn(
                    icon = Icons.Rounded.FormatListBulleted,
                    selected = state.allAppsMode == AllAppsMode.LIST,
                    onClick = {
                        openedFolder = null
                        onModeChange(AllAppsMode.LIST)
                    }
                )
                ModePillBtn(
                    icon = Icons.Rounded.GridView,
                    selected = state.allAppsMode == AllAppsMode.GRID,
                    onClick = { onModeChange(AllAppsMode.GRID) }
                )
            }
        }

        if (state.allAppsMode == AllAppsMode.LIST && listCategories.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
            ) {
                items(listCategories, key = { "list_category_$it" }) { category ->
                    val selected = activeCat == category
                    Text(
                        text = category,
                        color = if (selected) pal.navyDeep else Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) pal.orange else pal.navyDeep.copy(alpha = 0.9f))
                            .border(1.dp, Color.White.copy(alpha = if (selected) 0.75f else 0.35f), RoundedCornerShape(6.dp))
                            .clickable { activeCat = category }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 3. Collapsible Recent Apps Strip (when not searching)
        if (searchQuery.isEmpty() && recentEntries.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleRecentCollapsed)
                        .padding(vertical = 3.dp)
                ) {
                    Text(
                        text = "TERAKHIR DIBUKA",
                        color = pal.accent2,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp
                    )
                    Icon(
                        imageVector = if (state.recentCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (!state.recentCollapsed) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(recentEntries, key = { "rec_${it.packageName}" }) { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(pal.cobalt.copy(alpha = 0.75f))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                    .clickable { onLaunchApp(app) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Slid3AppIcon(
                                    bitmap = iconCache[app.packageName],
                                    fallbackLetter = app.label,
                                    iconStyle = state.iconStyle,
                                    size = 20.dp
                                )
                                Text(
                                    text = app.label,
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Main Content Area: LIST A-Z (with Alphabet Headers + Niagara Rail) OR FILE GRID (with Folder Vector Icons)
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (state.allAppsMode == AllAppsMode.LIST || searchQuery.isNotEmpty()) {
                // LIST A-Z MODE
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    contentPadding = PaddingValues(
                        start = if (state.leftHanded) 28.dp else 12.dp,
                        end = if (state.leftHanded) 12.dp else 28.dp,
                        top = 4.dp,
                        bottom = 16.dp
                    ),
                    modifier = Modifier.fillMaxSize()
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
                                // Alphabet Section Header (Cyber Orange bar + Letter + Count)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 2.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(16.dp)
                                                .background(pal.orange)
                                        )
                                        Text(
                                            text = item.letter,
                                            color = pal.accent2,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 15.sp,
                                            letterSpacing = 1.2.sp
                                        )
                                    }
                                    Text(
                                        text = "${item.count}",
                                        color = Color.White.copy(alpha = 0.60f),
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            is AlphaRowItem.App -> {
                                val app = item.entry
                                val isFav = app.packageName in state.favorites
                                val unread = notifCounts[app.packageName] ?: 0
                                val shape = slid3SlantedShape(skewPx = 10f, flushLeft = false)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clip(shape)
                                        .background(pal.navyDeep.copy(alpha = 0.86f))
                                        .border(1.dp, Color.White.copy(alpha = 0.24f), shape)
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onAppLongPress(app)
                                            }
                                        )
                                        .padding(start = 12.dp, end = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(22.dp)
                                                .background(if (isFav) pal.orange else pal.cobalt)
                                        )
                                        Slid3AppIcon(
                                            bitmap = iconCache[app.packageName],
                                            fallbackLetter = app.label,
                                            iconStyle = state.iconStyle,
                                            size = 30.dp
                                        )
                                        Column {
                                            Text(
                                                text = app.label,
                                                color = Color.White,
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = app.category,
                                                color = Color.White.copy(alpha = 0.56f),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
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
                                                    .background(pal.accent2)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = unread.toString(),
                                                    color = pal.navyDeep,
                                                    fontFamily = pal.displayFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.5.sp
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = "Favorit",
                                            tint = if (isFav) pal.orange else Color.White.copy(alpha = 0.45f),
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable { onToggleFavorite(app.packageName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // REAL NIAGARA A-Z LETTER RAIL (Subtle idle edge -> expands on touch/drag + floating #alpha-bubble)
                if (availableLetters.isNotEmpty()) {
                    val railAlign = if (state.leftHanded) Alignment.CenterStart else Alignment.CenterEnd
                    Box(
                        contentAlignment = railAlign,
                        modifier = Modifier
                            .align(railAlign)
                            .fillMaxHeight()
                            .width(34.dp)
                            .padding(vertical = 8.dp)
                            .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                            .pointerInput(availableLetters) {
                                detectTapGestures(
                                    onPress = { offset ->
                                        railActive = true
                                        jumpToLetterAtY(offset.y)
                                        tryAwaitRelease()
                                        railActive = false
                                        activeLetter = null
                                    }
                                )
                            }
                            .pointerInput(availableLetters) {
                                detectVerticalDragGestures(
                                    onDragStart = { offset ->
                                        railActive = true
                                        jumpToLetterAtY(offset.y)
                                    },
                                    onVerticalDrag = { change, _ ->
                                        change.consume()
                                        jumpToLetterAtY(change.position.y)
                                    },
                                    onDragEnd = {
                                        railActive = false
                                        activeLetter = null
                                    },
                                    onDragCancel = {
                                        railActive = false
                                        activeLetter = null
                                    }
                                )
                            }
                    ) {
                        if (!railActive) {
                            // Subtle Niagara edge handle when idle
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .width(4.dp)
                                    .fillMaxHeight(0.55f)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.34f))
                            )
                        } else {
                            // Full vertical A-Z Letter Rail on touch/drag
                            Column(
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(24.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pal.navyDeep.copy(alpha = 0.92f))
                                    .border(1.dp, pal.accent2.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(vertical = 4.dp)
                            ) {
                                availableLetters.forEach { letter ->
                                    val isCur = letter == activeLetter
                                    Text(
                                        text = letter,
                                        color = if (isCur) pal.orange else Color.White.copy(alpha = 0.78f),
                                        fontFamily = pal.displayFont,
                                        fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = if (isCur) 12.sp else 9.sp
                                    )
                                }
                            }
                        }
                    }

                    // Floating #alpha-bubble beside the Niagara rail
                    Column(
                        modifier = Modifier
                            .align(if (state.leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                            .padding(
                                start = if (state.leftHanded) 48.dp else 0.dp,
                                end = if (state.leftHanded) 0.dp else 48.dp
                            )
                    ) {
                        AnimatedVisibility(
                            visible = railActive && activeLetter != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(pal.orange)
                                    .border(2.5.dp, Color.White, CircleShape)
                            ) {
                                Text(
                                    text = activeLetter.orEmpty(),
                                    color = Color.White,
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 28.sp
                                )
                            }
                        }
                    }
                }
            } else {
                // FILE GRID MODE (Chamfered Folder Tiles with Centered Vector Icons)
                if (openedFolder == null) {
                    val categories = remember(visibleApps, state.customCategories) {
                        val base = listOf("SEMUA") + state.customCategories
                        val extra = visibleApps.map { it.category }.distinct().filter { it !in base }
                        base + extra
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(categories, key = { "folder_$it" }) { catName ->
                            val appsInCat = if (catName == "SEMUA") visibleApps
                            else visibleApps.filter { it.category == catName }
                            val catUnread = appsInCat.sumOf { notifCounts[it.packageName] ?: 0 }
                            val chamfer = slid3ChamferShape(12.dp)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(106.dp)
                                    .clip(chamfer)
                                    .background(pal.cobalt.copy(alpha = 0.84f))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.45f), chamfer)
                                    .clickable { openedFolder = catName }
                            ) {
                                // Folded top-right corner accent
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val c = 12.dp.toPx() * 1.4f
                                    drawPath(
                                        Path().apply {
                                            moveTo(size.width - c, 0f)
                                            lineTo(size.width, c)
                                            lineTo(size.width - c, c)
                                            close()
                                        },
                                        color = pal.orange
                                    )
                                }

                                // Top-left unread badge
                                if (catUnread > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(pal.accent2)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "$catUnread NEW",
                                            color = pal.navyDeep,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        )
                                    }
                                }

                                // Centered Category Vector Icon + Folder Name
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = categoryIconVector(catName),
                                        contentDescription = catName,
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = catName,
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Bottom-right count pill (brc-fm-count)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pal.navyDeep.copy(alpha = 0.88f))
                                        .border(1.dp, pal.accent2.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${appsInCat.size}",
                                        color = pal.accent2,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Inside Opened Category Folder
                    val folderApps = remember(visibleApps, openedFolder) {
                        if (openedFolder == "SEMUA") visibleApps
                        else visibleApps.filter { it.category == openedFolder }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.navyDeep.copy(alpha = 0.88f))
                                .border(1.dp, pal.accent2.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                .clickable { openedFolder = null }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = pal.accent2, modifier = Modifier.size(16.dp))
                            Icon(categoryIconVector(openedFolder!!), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                text = "FOLDER / $openedFolder (${folderApps.size})",
                                color = Color.White,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 12.sp
                            )
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(state.gridCols),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(folderApps, key = { "grid_${it.packageName}" }) { app ->
                                val unread = notifCounts[app.packageName] ?: 0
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
                                            size = 40.dp
                                        )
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

        // 5. Bottom Deck Back to Home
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
                        .background(pal.cobalt)
                        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onBackHome)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Home", tint = Color.White, modifier = Modifier.size(15.dp))
                    Text(
                        text = "HOME",
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = if (state.allAppsMode == AllAppsMode.LIST) "NIAGARA A-Z RAIL" else "FILE GRID ${state.gridCols} KOLOM",
                    color = pal.accent2,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
private fun ModePillBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(38.dp)
            .fillMaxHeight()
            .background(if (selected) pal.orange else Color.Transparent)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}
