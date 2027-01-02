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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.vickysegu.slid3.model.*
import com.vickysegu.slid3.ui.components.Slid3SubHeader
import com.vickysegu.slid3.ui.components.Slid3ViseguWatermark
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette

@Composable
fun SettingsScreen(
    state: LauncherStateData,
    allApps: List<AppEntry> = emptyList(),
    installedIconPacks: List<IconPackInfo>,
    isDefaultLauncher: Boolean = false,
    notifPermissionGranted: Boolean = false,
    accessibilityEnabled: Boolean = false,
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
    val tabs = listOf("TEMA STUDIO", "WALLPAPER", "TATA LETAK", "SISTEM")

    val primarySwatches = listOf(0xFF1E46B8L, 0xFF2E53A8L, 0xFF19331EL, 0xFF57534EL, 0xFF1E293BL, 0xFF5B21B6L)
    val accentSwatches = listOf(0xFFFF5A1FL, 0xFFE86A28L, 0xFFC8FF2EL, 0xFF38BDF8L, 0xFFF43F5EL, 0xFFFBBF24L)
    val surfaceSwatches = listOf(0xFF090E2BL, 0xFF151A48L, 0xFF060D08L, 0xFF292524L, 0xFF000000L, 0xFF111827L)

    val hiddenEntries = remember(allApps, state.hiddenApps) {
        val byPkg = allApps.associateBy { it.packageName }
        state.hiddenApps.map { pkg -> pkg to (byPkg[pkg]?.label ?: pkg.substringAfterLast('.')) }
            .sortedBy { it.second.lowercase() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pal.navyDeep.copy(alpha = 0.97f))
    ) {
        Slid3SubHeader(
            title = "PENGATURAN",
            bracketStatus = "STUDIO",
            presetId = state.presetId,
            leadingIcon = Icons.Rounded.Settings,
            onTitleClick = onClose
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.32f), RoundedCornerShape(5.dp))
                        .clickable { activeTab = idx }
                        .padding(vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        maxLines = 1
                    )
                }
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            when (activeTab) {
                0 -> {
                    item {
                        SectionTitle("PRESET VISUAL (7 MODE)")
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(Slid3Presets.ALL, key = { it.id }) { preset ->
                                val selected = state.presetId == preset.id
                                Column(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(preset.navyHex))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) pal.accent2 else Color.White.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(8.dp)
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
                                        .padding(10.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(preset.cobaltHex)))
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(preset.orangeHex)))
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(preset.accent2Hex)))
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(preset.name, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 11.sp)
                                    Text(preset.subtitle, color = Color.White.copy(alpha = 0.68f), fontSize = 9.5.sp)
                                }
                            }
                        }
                    }

                    item {
                        SectionTitle("PALET WARNA KUSTOM")
                        Spacer(modifier = Modifier.height(6.dp))
                        SwatchRow("UTAMA", primarySwatches, state.cobaltHex) { onUpdateState(state.copy(cobaltHex = it)) }
                        Spacer(modifier = Modifier.height(6.dp))
                        SwatchRow("AKSEN", accentSwatches, state.orangeHex) { onUpdateState(state.copy(orangeHex = it, accent2Hex = it)) }
                        Spacer(modifier = Modifier.height(6.dp))
                        SwatchRow("DASAR", surfaceSwatches, state.navyHex) { onUpdateState(state.copy(navyHex = it)) }
                    }

                    item {
                        SectionTitle("GAYA LATAR BELAKANG")
                        Spacer(modifier = Modifier.height(6.dp))
                        OptionRow(BgStyleMode.entries.map { it.name }, state.bgMode.name) {
                            onUpdateState(state.copy(bgMode = BgStyleMode.valueOf(it)))
                        }
                    }

                    item {
                        SectionTitle("GAYA IKON & TIPOGRAFI")
                        Spacer(modifier = Modifier.height(6.dp))
                        OptionRow(IconStyleMode.entries.map { it.name }, state.iconStyle.name) {
                            onUpdateState(state.copy(iconStyle = IconStyleMode.valueOf(it)))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OptionRow(FontStyleMode.entries.map { it.name }, state.fontMode.name) {
                            onUpdateState(state.copy(fontMode = FontStyleMode.valueOf(it)))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tip: Tahan lama ikon aplikasi di Home atau All Apps untuk pasang ikon kustom sendiri dari galeri.",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 10.sp
                        )
                    }

                    item {
                        SectionTitle("SCANLINE CRT & GEOMETRI")
                        SliderSettingRow("SCANLINE CRT", state.scanlineAlpha, 0f..0.35f, "${(state.scanlineAlpha * 100).toInt()}%") {
                            onUpdateState(state.copy(scanlineAlpha = it))
                        }
                        SliderSettingRow("HARD SHADOW", state.hardShadowDp, 0f..8f, "${state.hardShadowDp.toInt()}dp") {
                            onUpdateState(state.copy(hardShadowDp = it))
                        }
                        SliderSettingRow("RADIUS SUDUT", state.cornerRadiusDp, 6f..24f, "${state.cornerRadiusDp.toInt()}dp") {
                            onUpdateState(state.copy(cornerRadiusDp = it))
                        }
                    }

                    item {
                        SectionTitle("ICON PACK TERPASANG")
                        Spacer(modifier = Modifier.height(6.dp))
                        if (installedIconPacks.isEmpty()) {
                            Text(
                                text = "BAWAAN (Tidak ada Icon Pack terpasang di perangkat)",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 10.5.sp
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

                1 -> {
                    // WALLPAPER (6 Built-in Vector Wallpapers + Gallery + Auto-Extract Palette)
                    item {
                        SectionTitle("WALLPAPER VEKTOR BAWAAN (6 TEMA)")
                        Spacer(modifier = Modifier.height(6.dp))
                        val row1 = listOf("" to "MATI", "shibuya" to "SHIBUYA", "dreamcast" to "STRIPES", "cybergrid" to "RADAR")
                        val row2 = listOf("tokyo" to "TOKYO GRID", "sunset" to "SUNSET", "pulse" to "PULSE")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            row1.forEach { (id, label) ->
                                WallPickChip(label, state.vectorWallpaper == id, Modifier.weight(1f)) {
                                    onUpdateState(state.copy(vectorWallpaper = id, wallpaperUri = if (id.isNotBlank()) "" else state.wallpaperUri))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            row2.forEach { (id, label) ->
                                WallPickChip(label, state.vectorWallpaper == id, Modifier.weight(1f)) {
                                    onUpdateState(state.copy(vectorWallpaper = id, wallpaperUri = ""))
                                }
                            }
                        }
                    }

                    item {
                        SectionTitle("WALLPAPER GALERI & EKSTRAK PALET")
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ActionBtn(Icons.Rounded.Image, "PILIH FOTO GALERI", pal.cobalt, onPickWallpaper, Modifier.weight(1f))
                            ActionBtn(Icons.Rounded.DeleteOutline, "HAPUS", pal.navyBg, onClearWallpaper)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        ActionBtn(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "EKSTRAK PALET WARNA DARI WALLPAPER",
                            accent = pal.orange,
                            onClick = onExtractPaletteFromWallpaper,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        SectionTitle("PERLAKUAN WALLPAPER")
                        Spacer(modifier = Modifier.height(6.dp))
                        val treatOptions = listOf(
                            WallpaperMode.SCRIM to "ASLI+SCRIM",
                            WallpaperMode.DUOTONE to "DUOTONE",
                            WallpaperMode.GRID to "+GRID"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            treatOptions.forEach { (mode, label) ->
                                WallPickChip(label, state.wallpaperMode == mode, Modifier.weight(1f)) {
                                    onUpdateState(state.copy(wallpaperMode = mode))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        SliderSettingRow("KEGELAPAN SCRIM", state.wallpaperDim, 0f..0.85f, "${(state.wallpaperDim * 100).toInt()}%") {
                            onUpdateState(state.copy(wallpaperDim = it))
                        }
                    }
                }

                2 -> {
                    item {
                        SectionTitle("KATEGORI & FOLDER ALL APPS")
                        Spacer(modifier = Modifier.height(6.dp))
                        ActionBtn(
                            icon = Icons.Rounded.FolderCopy,
                            label = "ATUR KATEGORI (${state.customCategories.size} FOLDER) ↗",
                            accent = pal.cobalt,
                            onClick = onOpenManageCategories,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        SectionTitle("APLIKASI TERSEMBUNYI (${hiddenEntries.size})")
                        Spacer(modifier = Modifier.height(6.dp))
                        if (hiddenEntries.isEmpty()) {
                            Text(
                                text = "Tidak ada aplikasi yang disembunyikan. Tahan lama aplikasi di All Apps untuk menyembunyikannya.",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 10.5.sp
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(hiddenEntries, key = { it.first }) { (pkg, label) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(pal.cobalt.copy(alpha = 0.85f))
                                            .border(1.dp, pal.accent2.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                                            .clickable { onUnhideApp(pkg) }
                                            .padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = pal.accent2, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "$label · TAMPILKAN",
                                            color = Color.White,
                                            fontFamily = pal.displayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionTitle("WIDGET KUSTOM 4x1 DI HERO STAGE")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.customWidgetId >= 0) {
                                "Widget 4x1 aktif terpasang bersih di Hero Stage."
                            } else {
                                "Belum ada widget 4x1 terpasang. Pilih widget 1 baris dari daftar aplikasi."
                            },
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ActionBtn(
                                icon = Icons.Rounded.Widgets,
                                label = if (state.customWidgetId >= 0) "GANTI WIDGET 4x1" else "PILIH WIDGET 4x1",
                                accent = pal.orange,
                                onClick = onPickCustomWidget,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.customWidgetId >= 0) {
                                ActionBtn(Icons.Rounded.DeleteOutline, "HAPUS", pal.navyBg, onRemoveCustomWidget)
                            }
                        }
                    }

                    item {
                        SectionTitle("KOLOM FILE GRID")
                        Spacer(modifier = Modifier.height(6.dp))
                        OptionRow(listOf("3", "4", "5"), state.gridCols.toString()) {
                            onUpdateState(state.copy(gridCols = it.toInt()))
                        }
                    }

                    item {
                        SectionTitle("KARTU HERO STAGE AKTIF")
                        Spacer(modifier = Modifier.height(6.dp))
                        val allCards = listOf(
                            "music" to "MUSIK MINIDISC",
                            "clock" to "JAM & EMBLEM 3D",
                            "timer" to "TIMER KUSTOM",
                            "notif" to "RINGKASAN NOTIF",
                            "note" to "CATATAN CEPAT",
                            "widget" to "WIDGET 4x1"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            allCards.forEach { (id, label) ->
                                val enabled = id in state.stageWidgets
                                ToggleSettingRow(label, enabled) { check ->
                                    val next = if (check) {
                                        (state.stageWidgets + id).distinct()
                                    } else {
                                        val removed = state.stageWidgets.filter { it != id }
                                        if (removed.isEmpty()) listOf("clock") else removed
                                    }
                                    onUpdateState(
                                        state.copy(
                                            stageWidgets = next,
                                            stageWidgetIndex = state.stageWidgetIndex.coerceIn(0, next.lastIndex)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionTitle("ERGONOMI & AUDIO")
                        ToggleSettingRow("MODE TANGAN KIRI (LEFT-HANDED)", state.leftHanded) {
                            onUpdateState(state.copy(leftHanded = it))
                        }
                        ToggleSettingRow("EFEK SUARA SINTETIS SLID3", state.soundOn) {
                            onUpdateState(state.copy(soundOn = it))
                        }
                    }
                }

                else -> {
                    item {
                        SectionTitle("INTEGRASI ANDROID")
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusActionBtn(
                                icon = Icons.Rounded.Home,
                                label = "JADIKAN LAUNCHER DEFAULT",
                                active = isDefaultLauncher,
                                onClick = onOpenDefaultLauncherSettings
                            )
                            StatusActionBtn(
                                icon = Icons.Rounded.NotificationsActive,
                                label = "IZIN AKSES NOTIFIKASI",
                                active = notifPermissionGranted,
                                onClick = onOpenNotifSettings
                            )
                            StatusActionBtn(
                                icon = Icons.Rounded.AccessibilityNew,
                                label = "LAYANAN GESTUR CONTROL CENTER",
                                active = accessibilityEnabled,
                                onClick = onOpenAccessibilitySettings
                            )
                        }
                    }

                    item {
                        SectionTitle("BACKUP & PEMULIHAN TEMA")
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                ActionBtn(Icons.Rounded.ContentCopy, "EXPORT JSON", pal.cobalt, onExportJson, Modifier.weight(1f))
                                ActionBtn(Icons.Rounded.UploadFile, "IMPORT JSON", pal.navyBg, { showImportDialog = true }, Modifier.weight(1f))
                            }
                            ActionBtn(Icons.Rounded.RestartAlt, "RESET KE PENGATURAN AWAL", pal.orange, { showResetConfirm = true }, Modifier.fillMaxWidth())
                        }
                    }

                    item {
                        SectionTitle("PANDUAN GESTUR SLID3")
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(pal.navyBg.copy(alpha = 0.72f))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            listOf(
                                "Geser Kiri dari Home" to "Buka All Apps (List A-Z / File Grid)",
                                "Geser Kanan dari Home" to "Hub Peek -> Notif Hub",
                                "Geser Kiri/Kanan di Hero Stage" to "Ganti kartu Stage (Musik/Jam/Timer/Notif/Catatan)",
                                "Tarik Turun di Hero Stage" to "Tarik Control Center Android",
                                "Tahan Tombol Grid/List" to "Buka Pengelola Kategori Folder"
                            ).forEach { (g, desc) ->
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(g, color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.weight(0.48f))
                                    Text(desc, color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp, modifier = Modifier.weight(0.52f))
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Slid3ViseguWatermark(onOpenPortfolio = onOpenPortfolio)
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
private fun StatusActionBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.cobalt)
            .border(1.dp, if (active) pal.accent2 else Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 11.sp)
        }
        Text(
            text = if (active) "✓ AKTIF" else "ATUR",
            color = if (active) pal.ink else Color.White,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(if (active) pal.accent2 else pal.orange)
                .padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun WallPickChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalSlid3Palette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) pal.orange else pal.navyBg)
            .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 4.dp)
    ) {
        Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, maxLines = 1)
    }
}

@Composable
private fun SectionTitle(title: String) {
    val pal = LocalSlid3Palette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.width(4.dp).height(13.dp).background(pal.orange))
        Text(title, color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 11.5.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun SwatchRow(label: String, swatches: List<Long>, selectedHex: Long, onSelect: (Long) -> Unit) {
    val pal = LocalSlid3Palette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Color.White.copy(alpha = 0.85f), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, modifier = Modifier.width(62.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEach { hex ->
                val sel = hex == selectedHex
                Box(
                    modifier = Modifier
                        .size(28.dp)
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
private fun OptionRow(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val pal = LocalSlid3Palette.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        options.forEach { opt ->
            val sel = opt == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (sel) pal.orange else pal.navyBg)
                    .border(1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .clickable { onSelect(opt) }
                    .padding(vertical = 8.dp)
            ) {
                Text(opt, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun SmallChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val pal = LocalSlid3Palette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) pal.orange else pal.navyBg)
            .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    }
}

@Composable
private fun SliderSettingRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, displayValue: String, onValueChange: (Float) -> Unit) {
    val pal = LocalSlid3Palette.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, color = Color.White.copy(alpha = 0.85f), fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
            Text(displayValue, color = pal.accent2, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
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
private fun ToggleSettingRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.navyBg.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = pal.orange, uncheckedThumbColor = Color.White.copy(alpha = 0.75f), uncheckedTrackColor = pal.navyDeep)
        )
    }
}

@Composable
private fun ActionBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent)
            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 11.sp)
    }
}
