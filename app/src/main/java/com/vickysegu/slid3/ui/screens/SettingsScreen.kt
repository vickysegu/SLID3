package com.vickysegu.slid3.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.vickysegu.slid3.model.*
import com.vickysegu.slid3.ui.components.Slid3SubHeader
import com.vickysegu.slid3.ui.components.Slid3ViseguWatermark
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette

private data class CrewSkin(
    val id: String,
    val label: String,
    val dotHex: Long,
    val cobaltHex: Long,
    val orangeHex: Long,
    val accent2Hex: Long,
    val navyHex: Long
)

private val CREW_SKINS = listOf(
    CrewSkin("cobalt", "COBALT", 0xFF38BDF8L, 0xFF1E46B8L, 0xFFFF5A1FL, 0xFFC8FF2EL, 0xFF090E2BL),
    CrewSkin("lime", "LIME", 0xFFA3E635L, 0xFF0F766EL, 0xFFA3E635L, 0xFFA3E635L, 0xFF0E221DL),
    CrewSkin("dreamcast", "DREAM", 0xFFFF5A1FL, 0xFF334155L, 0xFFFF5A1FL, 0xFF38BDF8L, 0xFF161C30L),
    CrewSkin("cyber", "CYBER", 0xFFFB923CL, 0xFFE85D1AL, 0xFFFB923CL, 0xFFFDE047L, 0xFF1A1024L),
    CrewSkin("eclipse", "ECLIPSE", 0xFFE879F9L, 0xFF5B21B6L, 0xFFE879F9L, 0xFF38BDF8L, 0xFF140D2EL)
)

@Composable
fun SettingsScreen(
    state: LauncherStateData,
    allApps: List<AppEntry> = emptyList(),
    installedIconPacks: List<IconPackInfo>,
    isDefaultLauncher: Boolean = false,
    notifPermissionGranted: Boolean = false,
    accessibilityEnabled: Boolean = false,
    fullscreenImmersive: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    onUpdateState: (LauncherStateData) -> Unit,
    onUnhideApp: (String) -> Unit = {},
    onOpenManageCategories: () -> Unit = {},
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onExtractPaletteFromWallpaper: () -> Unit,
    onPickCustomWidget: () -> Unit,
    onRemoveCustomWidget: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit = {},
    onTestControlCenter: () -> Unit = {},
    onExportJson: () -> Unit,
    onImportJson: (String) -> Unit = {},
    onResetDefault: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    var activeTab by remember { mutableIntStateOf(0) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    // Exact 4 prototype tabs (HTML L5143-5148)
    val tabs = listOf("[TEMA]", "[TATA LETAK]", "[SISTEM]", "[GESTUR]")

    val primarySwatches = listOf(0xFF1E46B8L, 0xFF2E53A8L, 0xFF19331EL, 0xFF57534EL, 0xFF1E293BL, 0xFF5B21B6L)
    val accentSwatches = listOf(0xFFFF5A1FL, 0xFFE86A28L, 0xFFC8FF2EL, 0xFF38BDF8L, 0xFFF43F5EL, 0xFFFBBF24L)
    val surfaceSwatches = listOf(0xFF090E2BL, 0xFF151A48L, 0xFF060D08L, 0xFF292524L, 0xFF000000L, 0xFF111827L)

    val hiddenEntries = remember(allApps, state.hiddenApps) {
        val byPkg = allApps.associateBy { it.packageName }
        state.hiddenApps.map { pkg -> pkg to (byPkg[pkg]?.label ?: pkg.substringAfterLast('.')) }
            .sortedBy { it.second.lowercase() }
    }

    var quickNoteInput by remember(state.quickNote) { mutableStateOf(state.quickNote) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pal.navyDeep.copy(alpha = 0.98f))
    ) {
        Slid3SubHeader(
            title = "PENGATURAN",
            bracketStatus = "SLID3",
            presetId = state.presetId,
            leadingIcon = Icons.Rounded.Settings,
            onTitleClick = onClose
        )

        // 4 Prototype Tabs: [TEMA] [TATA LETAK] [SISTEM] [GESTUR]
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = idx == activeTab
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) pal.orange else pal.navyBg)
                        .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.30f), RoundedCornerShape(5.dp))
                        .clickable { activeTab = idx }
                        .padding(vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 9.5.sp,
                        maxLines = 1
                    )
                }
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 20.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            when (activeTab) {
                // ============================================================
                // TAB 0: [TEMA] — 1:1 HTML L5151-5265
                // ============================================================
                0 -> {
                    item {
                        SectionHeader("PRESET GAYA ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Slid3Presets.ALL.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { preset ->
                                        val selected = state.presetId == preset.id
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (selected) pal.orange.copy(alpha = 0.25f) else pal.surfaceCard)
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) pal.orange else Color.White.copy(alpha = 0.22f),
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    onUpdateState(
                                                        state.copy(
                                                            presetId = preset.id,
                                                            cobaltHex = preset.cobaltHex,
                                                            orangeHex = preset.orangeHex,
                                                            accent2Hex = preset.accent2Hex,
                                                            navyHex = preset.navyHex,
                                                            bgMode = preset.bgMode,
                                                            scanlineAlpha = preset.scanlineAlpha,
                                                            cornerRadiusDp = preset.cornerRadiusDp,
                                                            iconStyle = preset.iconStyle,
                                                            fontMode = preset.fontMode,
                                                            gridCols = preset.gridCols
                                                        )
                                                    )
                                                }
                                                .padding(9.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(preset.name, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(preset.cobaltHex)))
                                                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(preset.orangeHex)))
                                                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(preset.accent2Hex)))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(preset.subtitle, color = Color.White.copy(alpha = 0.72f), fontSize = 9.5.sp, maxLines = 1)
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SectionHeader("PALET WARNA & KONTUR ↘")
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.22f))
                                    .border(1.dp, Color(0xFF34D399).copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                    .clickable(onClick = onExtractPaletteFromWallpaper)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("✦ AUTO PALET", color = Color(0xFFA7F3D0), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            SwatchRow("PRIMARY", primarySwatches, state.cobaltHex) { onUpdateState(state.copy(cobaltHex = it)) }
                            SwatchRow("ACCENT", accentSwatches, state.orangeHex) { onUpdateState(state.copy(orangeHex = it, accent2Hex = it)) }
                            SwatchRow("SURFACE", surfaceSwatches, state.navyHex) { onUpdateState(state.copy(navyHex = it)) }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            SliderSettingRow("CRT Scanline", state.scanlineAlpha, 0f..0.35f, "${(state.scanlineAlpha * 100 / 0.35f).toInt()}%") {
                                onUpdateState(state.copy(scanlineAlpha = it))
                            }
                            SliderSettingRow("Hard Shadow", state.hardShadowDp, 0f..8f, "${(state.hardShadowDp / 8f * 100).toInt()}%") {
                                onUpdateState(state.copy(hardShadowDp = it))
                            }
                            SliderSettingRow("Sudut Radius", state.cornerRadiusDp, 6f..24f, "${state.cornerRadiusDp.toInt()}px") {
                                onUpdateState(state.copy(cornerRadiusDp = it))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            InlineOptionRow("Background", BgStyleMode.entries.map { it.name }, state.bgMode.name) {
                                onUpdateState(state.copy(bgMode = BgStyleMode.valueOf(it)))
                            }
                            InlineOptionRow(
                                label = "Gaya Ikon",
                                options = listOf("ASLI", "MONO", "OUTLINE"),
                                selected = when (state.iconStyle) {
                                    IconStyleMode.ORIGINAL -> "ASLI"
                                    IconStyleMode.MONO -> "MONO"
                                    IconStyleMode.OUTLINE -> "OUTLINE"
                                }
                            ) { sel ->
                                val mode = when (sel) {
                                    "MONO" -> IconStyleMode.MONO
                                    "OUTLINE" -> IconStyleMode.OUTLINE
                                    else -> IconStyleMode.ORIGINAL
                                }
                                onUpdateState(state.copy(iconStyle = mode))
                            }
                            InlineOptionRow("Font", FontStyleMode.entries.map { it.name }, state.fontMode.name) {
                                onUpdateState(state.copy(fontMode = FontStyleMode.valueOf(it)))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Icon Pack", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text("PLAY STORE · appfilter.xml", color = Color(0xFF67E8F9), fontFamily = pal.displayFont, fontSize = 8.5.sp)
                                }
                                if (installedIconPacks.isEmpty()) {
                                    Text("BAWAAN (Tidak ada Icon Pack terpasang)", color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        item {
                                            SmallChoiceChip("BAWAAN", state.iconPackPackage.isEmpty()) {
                                                onUpdateState(state.copy(iconPackPackage = ""))
                                            }
                                        }
                                        items(installedIconPacks, key = { it.packageName }) { pack ->
                                            SmallChoiceChip(pack.label.uppercase(), state.iconPackPackage == pack.packageName) {
                                                onUpdateState(state.copy(iconPackPackage = pack.packageName))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        val hasWall = state.wallpaperUri.isNotBlank() || state.vectorWallpaper.isNotBlank()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SectionHeader("CUSTOM WALLPAPER ↘")
                            if (hasWall) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFF43F5E).copy(alpha = 0.25f))
                                        .border(1.dp, Color(0xFFFB7185).copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                        .clickable(onClick = onClearWallpaper)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text("✕ RESET", color = Color(0xFFFECDD3), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(pal.orange)
                                        .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                                        .clickable(onClick = onPickWallpaper)
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text("⬆ UPLOAD GAMBAR", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 9.5.sp)
                                }
                                listOf("shibuya" to "✦ SHIBUYA", "dreamcast" to "✦ STRIPES", "cybergrid" to "✦ RADAR").forEach { (id, lbl) ->
                                    SmallChoiceChip(lbl, state.vectorWallpaper == id) {
                                        onUpdateState(state.copy(vectorWallpaper = id, wallpaperUri = ""))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("" to "MATI", "tokyo" to "✦ TOKYO", "sunset" to "✦ SUNSET", "pulse" to "✦ PULSE").forEach { (id, lbl) ->
                                    WallPickChip(lbl, state.vectorWallpaper == id && state.wallpaperUri.isBlank(), Modifier.weight(1f)) {
                                        if (id.isEmpty()) onClearWallpaper()
                                        else onUpdateState(state.copy(vectorWallpaper = id, wallpaperUri = ""))
                                    }
                                }
                            }
                            InlineOptionRow(
                                label = "Treatment",
                                options = listOf("ASLI+SCRIM", "DUOTONE", "+GRID"),
                                selected = when (state.wallpaperMode) {
                                    WallpaperMode.SCRIM -> "ASLI+SCRIM"
                                    WallpaperMode.DUOTONE -> "DUOTONE"
                                    WallpaperMode.GRID -> "+GRID"
                                }
                            ) { sel ->
                                val mode = when (sel) {
                                    "ASLI+SCRIM" -> WallpaperMode.SCRIM
                                    "+GRID" -> WallpaperMode.GRID
                                    else -> WallpaperMode.DUOTONE
                                }
                                onUpdateState(state.copy(wallpaperMode = mode))
                            }
                            SliderSettingRow("Gelap / Scrim", state.wallpaperDim, 0f..0.85f, "${(state.wallpaperDim * 100).toInt()}%") {
                                onUpdateState(state.copy(wallpaperDim = it))
                            }
                        }
                    }
                }

                // ============================================================
                // TAB 1: [TATA LETAK] — 1:1 HTML L5267-5329
                // ============================================================
                1 -> {
                    item {
                        SectionHeader("APLIKASI TERSEMBUNYI (${hiddenEntries.size}) ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            if (hiddenEntries.isEmpty()) {
                                Text(
                                    text = "Belum ada app tersembunyi. App yang disembunyikan tetap bisa dibuka lewat cari [🔍].",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 10.5.sp
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(hiddenEntries, key = { it.first }) { (pkg, label) ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.White.copy(alpha = 0.12f))
                                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                                .clickable { onUnhideApp(pkg) }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                        ) {
                                            Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                            Text("↺", color = Color(0xFF67E8F9), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader("STAGE WIDGET & CATATAN ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            val stageItems = listOf(
                                "music" to "♪ MiniDisc",
                                "clock" to "◈ 3D Emblem",
                                "timer" to "⏱ Timer",
                                "notif" to "★ Pinned",
                                "note" to "✎ Catatan",
                                "widget" to "⊞ Widget 4x1"
                            )
                            stageItems.chunked(3).forEach { rowItems ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    rowItems.forEach { (id, label) ->
                                        val on = id in state.stageWidgets
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (on) Color(0xFF10B981).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                                                .border(1.dp, if (on) Color(0xFF34D399).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                                                .clickable {
                                                    val next = if (on) {
                                                        val removed = state.stageWidgets.filter { it != id }
                                                        if (removed.isEmpty()) listOf("clock") else removed
                                                    } else {
                                                        (state.stageWidgets + id).distinct()
                                                    }
                                                    onUpdateState(
                                                        state.copy(
                                                            stageWidgets = next,
                                                            stageWidgetIndex = state.stageWidgetIndex.coerceIn(0, next.lastIndex)
                                                        )
                                                    )
                                                }
                                                .padding(vertical = 6.dp, horizontal = 4.dp)
                                        ) {
                                            Text(
                                                text = (if (on) "✓ " else "+ ") + label,
                                                color = if (on) Color(0xFFA7F3D0) else Color.White.copy(alpha = 0.72f),
                                                fontFamily = pal.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.5.sp,
                                                maxLines = 1
                                            )
                                        }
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
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pal.navyDeep)
                                        .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                ) {
                                    if (quickNoteInput.isEmpty()) {
                                        Text("Tulis catatan cepat untuk widget Stage...", color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp)
                                    }
                                    BasicTextField(
                                        value = quickNoteInput,
                                        onValueChange = { quickNoteInput = it.take(120) },
                                        singleLine = true,
                                        cursorBrush = SolidColor(pal.accent2),
                                        textStyle = TextStyle(color = Color.White, fontSize = 11.5.sp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                SmallChoiceChip("SIMPAN", quickNoteInput != state.quickNote) {
                                    onUpdateState(state.copy(quickNote = quickNoteInput))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                ActionBtn(
                                    icon = Icons.Rounded.Widgets,
                                    label = if (state.customWidgetId >= 0) "GANTI WIDGET 4x1" else "PILIH WIDGET 4x1",
                                    accent = pal.cobalt,
                                    onClick = onPickCustomWidget,
                                    modifier = Modifier.weight(1f)
                                )
                                if (state.customWidgetId >= 0) {
                                    ActionBtn(Icons.Rounded.DeleteOutline, "HAPUS", pal.navyBg, onRemoveCustomWidget)
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader("ALL APPS, GRID & ERGONOMI ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            InlineOptionRow("Kepadatan Grid", listOf("3×", "4×", "5×"), "${state.gridCols}×") { sel ->
                                onUpdateState(state.copy(gridCols = sel.first().digitToInt()))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Folder Kategori Grid", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                SmallChoiceChip("ATUR KATEGORI ↗", false, onOpenManageCategories)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Transisi Layar", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text(
                                    text = "DUAL-BLADE LOCKED",
                                    color = Color(0xFF67E8F9),
                                    fontFamily = pal.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Mode Tangan (Rel A–Z & Dek)", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                SmallChoiceChip(if (state.leftHanded) "◄ KIRI" else "KANAN ►", state.leftHanded) {
                                    onUpdateState(state.copy(leftHanded = !state.leftHanded))
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Fullscreen Immersive", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (fullscreenImmersive) Color(0xFF10B981) else Color.White.copy(alpha = 0.15f))
                                        .clickable(onClick = onToggleFullscreen)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = if (fullscreenImmersive) "AKTIF" else "MATI",
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // ============================================================
                // TAB 2: [SISTEM] — 1:1 HTML L5331-5393
                // ============================================================
                2 -> {
                    item {
                        SectionHeader("IZIN LAUNCHER ANDROID ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PermSettingRow(
                                title = "Default Home Launcher",
                                sub = "Gunakan SLID3 sebagai layar utama Android (ROLE_HOME)",
                                active = isDefaultLauncher,
                                onClick = onOpenDefaultLauncherSettings
                            )
                            PermSettingRow(
                                title = "Akses Notifikasi & Media",
                                sub = "Tampilkan Notif Hub, Hub Peek, Balas Cepat & Album Art",
                                active = notifPermissionGranted,
                                onClick = onOpenNotifSettings
                            )
                            PermSettingRow(
                                title = "Layanan Gestur Control Center",
                                sub = "Tarik turun untuk membuka Control Center / Quick Settings",
                                active = accessibilityEnabled,
                                onClick = onOpenAccessibilitySettings
                            )
                        }
                    }

                    item {
                        SectionHeader("SKIN KRU & AUDIO ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CREW_SKINS.forEach { skin ->
                                    val sel = state.cobaltHex == skin.cobaltHex && state.orangeHex == skin.orangeHex
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (sel) pal.orange else Color.White.copy(alpha = 0.10f))
                                            .clickable {
                                                onUpdateState(
                                                    state.copy(
                                                        cobaltHex = skin.cobaltHex,
                                                        orangeHex = skin.orangeHex,
                                                        accent2Hex = skin.accent2Hex,
                                                        navyHex = skin.navyHex
                                                    )
                                                )
                                            }
                                            .padding(horizontal = 4.dp, vertical = 6.dp)
                                    ) {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(skin.dotHex)))
                                        Text(skin.label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, maxLines = 1)
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Efek Suara Sintetis Y2K", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (state.soundOn) Color(0xFF10B981) else Color.White.copy(alpha = 0.15f))
                                        .clickable { onUpdateState(state.copy(soundOn = !state.soundOn)) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(if (state.soundOn) "SFX ON" else "SFX OFF", color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader("BACKUP JSON & RESET ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(pal.surfaceCard)
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(5.dp))
                                    .clickable(onClick = onExportJson)
                                    .padding(vertical = 10.dp)
                            ) {
                                Text("EXPORT ↗", color = Color(0xFFA5F3FC), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(pal.surfaceCard)
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(5.dp))
                                    .clickable { showImportDialog = true }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text("IMPORT ↘", color = Color(0xFFFDE68A), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFFE11D48).copy(alpha = 0.35f))
                                    .border(1.dp, Color(0xFFFB7185).copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                                    .clickable { showResetConfirm = true }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text("RESET ✕", color = Color(0xFFFFE4E6), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Slid3ViseguWatermark(onOpenPortfolio = onOpenPortfolio)
                    }
                }

                // ============================================================
                // TAB 3: [GESTUR] — 1:1 HTML L5395-5424
                // ============================================================
                else -> {
                    item {
                        SectionHeader("PETA GESTUR NAVIGASI ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            listOf(
                                "→ Geser Kanan (Home)" to "BB10 Hub Peek / Notif Hub",
                                "← Geser Kiri (Home)" to "All Apps (List / File Grid)",
                                "↕ Scrub Vertikal (Home Dial)" to "Pratinjau App & Emblem 3D",
                                "↓ Geser Turun (Stage / Kosong)" to "System Control Center",
                                "↔ Geser Kartu Notif" to "Kiri: Hapus · Kanan: Balas",
                                "↕ Slide Tepi List A–Z" to "Lompat Huruf A–Z Niagara",
                                "⊞ Tahan Tombol Grid/List" to "Kustom Kategori Folder"
                            ).forEach { (gesture, desc) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(gesture, color = Color(0xFF67E8F9), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.weight(0.52f))
                                    Text(desc, color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, modifier = Modifier.weight(0.48f))
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader("ARSITEKTUR TRANSISI ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsCard {
                            Text(
                                text = "HUB PEEK KLASIK ↔ HOME DIAM ↔ BLADE KANAN (ALL APPS)",
                                color = Color.White,
                                fontFamily = pal.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 10.5.sp
                            )
                            Text(
                                text = "Geser kanan = Hub Peek (tahan & scrub atas/bawah untuk langsung buka notif, atau tarik lewat batas untuk Full Notif Hub). Geser kiri = All Apps Blade Kanan.",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    item {
                        SectionHeader("TES CEPAT INTERAKSI ↘")
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ActionBtn(
                                icon = Icons.Rounded.Tune,
                                label = "CONTROL CENTER ↗",
                                accent = pal.cobalt,
                                onClick = onTestControlCenter,
                                modifier = Modifier.weight(1f)
                            )
                            ActionBtn(
                                icon = Icons.Rounded.FolderCopy,
                                label = "ATUR KATEGORI ↗",
                                accent = pal.orange,
                                onClick = onOpenManageCategories,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.navyBg)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            ActionBtn(Icons.Rounded.Check, "SELESAI & KEMBALI KE HOME", pal.orange, onClose, Modifier.fillMaxWidth())
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showImportDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.navyDeep)
                    .border(2.dp, pal.accent2, RoundedCornerShape(10.dp))
                    .padding(16.dp)
            ) {
                Text("IMPORT BACKUP JSON", color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Tempel teks JSON hasil Export SLID3 di bawah ini:", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                Spacer(modifier = Modifier.height(8.dp))
                BasicTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    cursorBrush = SolidColor(pal.accent2),
                    textStyle = TextStyle(color = Color.White, fontSize = 11.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.navyBg)
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .padding(8.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                    SmallChoiceChip("BATAL", false) { showImportDialog = false }
                    SmallChoiceChip("TERAPKAN", true) {
                        if (jsonInput.isNotBlank()) onImportJson(jsonInput)
                        showImportDialog = false
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        Dialog(onDismissRequest = { showResetConfirm = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.navyDeep)
                    .border(2.dp, pal.orange, RoundedCornerShape(10.dp))
                    .padding(16.dp)
            ) {
                Text("RESET PENGATURAN AWAL?", color = pal.orange, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Semua tema, wallpaper, widget 4x1, dan pengaturan tata letak akan dikembalikan ke bawaan SLID3. Favorit aplikasi tetap aman.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.5.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                    SmallChoiceChip("BATAL", false) { showResetConfirm = false }
                    SmallChoiceChip("YA, RESET", true) {
                        showResetConfirm = false
                        onResetDefault()
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalSlid3Palette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.surfaceCard)
            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(6.dp))
            .padding(10.dp),
        content = content
    )
}

@Composable
private fun SectionHeader(title: String) {
    val pal = LocalSlid3Palette.current
    Text(
        text = title,
        color = pal.accent2,
        fontFamily = pal.displayFont,
        fontWeight = FontWeight.Bold,
        fontStyle = FontStyle.Italic,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )
}

@Composable
private fun PermSettingRow(title: String, sub: String, active: Boolean, onClick: () -> Unit) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.surfaceCard)
            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            Text(sub, color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(if (active) Color(0xFF10B981) else pal.orange)
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (active) "✓ AKTIF" else "ATUR",
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun InlineOptionRow(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { opt ->
                val sel = opt == selected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (sel) pal.orange else Color.White.copy(alpha = 0.10f))
                        .clickable { onSelect(opt) }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(opt, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun WallPickChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalSlid3Palette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) pal.orange else Color.White.copy(alpha = 0.10f))
            .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp)
    ) {
        Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun SwatchRow(label: String, swatches: List<Long>, selectedHex: Long, onSelect: (Long) -> Unit) {
    val pal = LocalSlid3Palette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Color.White.copy(alpha = 0.85f), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(62.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEach { hex ->
                val sel = hex == selectedHex
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.4f), CircleShape)
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

@Composable
private fun SmallChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val pal = LocalSlid3Palette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) pal.orange else Color.White.copy(alpha = 0.12f))
            .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.28f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
    }
}

@Composable
private fun SliderSettingRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, displayValue: String, onValueChange: (Float) -> Unit) {
    val pal = LocalSlid3Palette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, color = Color.White.copy(alpha = 0.85f), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            Text(displayValue, color = Color(0xFF67E8F9), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = pal.orange, activeTrackColor = pal.orange, inactiveTrackColor = Color.White.copy(alpha = 0.25f))
        )
    }
}

@Composable
private fun ActionBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(accent)
            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
        Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 10.5.sp, maxLines = 1)
    }
}
