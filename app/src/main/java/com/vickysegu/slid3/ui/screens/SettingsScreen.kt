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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.*
import com.vickysegu.slid3.ui.components.Slid3SubHeader
import com.vickysegu.slid3.ui.components.Slid3ViseguWatermark
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette

@Composable
fun SettingsScreen(
    state: LauncherStateData,
    installedIconPacks: List<IconPackInfo>,
    onUpdateState: (LauncherStateData) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onPickCustomWidget: () -> Unit,
    onRemoveCustomWidget: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    onExportJson: () -> Unit,
    onResetDefault: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("TEMA STUDIO", "WALLPAPER", "TATA LETAK", "SISTEM")

    val primarySwatches = listOf(0xFF1E46B8L, 0xFF2E53A8L, 0xFF19331EL, 0xFF57534EL, 0xFF1E293BL, 0xFF5B21B6L)
    val accentSwatches = listOf(0xFFFF5A1FL, 0xFFE86A28L, 0xFFC8FF2EL, 0xFF38BDF8L, 0xFFF43F5EL, 0xFFFBBF24L)
    val surfaceSwatches = listOf(0xFF090E2BL, 0xFF151A48L, 0xFF060D08L, 0xFF292524L, 0xFF000000L, 0xFF111827L)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pal.navyDeep.copy(alpha = 0.97f))
    ) {
        // Header with Preset Ornament
        Slid3SubHeader(
            title = "PENGATURAN",
            bracketStatus = "STUDIO",
            presetId = state.presetId,
            onTitleClick = onClose
        )

        // Tab Strip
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

        // Scrollable Body
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            when (activeTab) {
                0 -> {
                    // TEMA STUDIO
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
                                    Text(
                                        text = preset.name,
                                        color = Color.White,
                                        fontFamily = pal.displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        color = Color.White.copy(alpha = 0.68f),
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionTitle("PALET WARNA KUSTOM")
                        Spacer(modifier = Modifier.height(6.dp))
                        SwatchRow("UTAMA", primarySwatches, state.cobaltHex) { onUpdateState(state.copy(cobaltHex = it)) }
                        Spacer(modifier = Modifier.height(6.dp))
                        SwatchRow("AKSEN", accentSwatches, state.orangeHex) { onUpdateState(state.copy(orangeHex = it)) }
                        Spacer(modifier = Modifier.height(6.dp))
                        SwatchRow("DASAR", surfaceSwatches, state.navyHex) { onUpdateState(state.copy(navyHex = it)) }
                    }

                    item {
                        SectionTitle("GAYA LATAR BELAKANG")
                        Spacer(modifier = Modifier.height(6.dp))
                        OptionRow(
                            options = BgStyleMode.entries.map { it.name },
                            selected = state.bgMode.name,
                            onSelect = { onUpdateState(state.copy(bgMode = BgStyleMode.valueOf(it))) }
                        )
                    }

                    item {
                        SectionTitle("GAYA IKON & TIPOGRAFI")
                        Spacer(modifier = Modifier.height(6.dp))
                        OptionRow(
                            options = IconStyleMode.entries.map { it.name },
                            selected = state.iconStyle.name,
                            onSelect = { onUpdateState(state.copy(iconStyle = IconStyleMode.valueOf(it))) }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OptionRow(
                            options = FontStyleMode.entries.map { it.name },
                            selected = state.fontMode.name,
                            onSelect = { onUpdateState(state.copy(fontMode = FontStyleMode.valueOf(it))) }
                        )
                    }

                    item {
                        SectionTitle("SCANLINE CRT & GEOMETRI")
                        SliderSettingRow(
                            label = "SCANLINE CRT",
                            value = state.scanlineAlpha,
                            range = 0f..0.35f,
                            displayValue = "${(state.scanlineAlpha * 100).toInt()}%",
                            onValueChange = { onUpdateState(state.copy(scanlineAlpha = it)) }
                        )
                        SliderSettingRow(
                            label = "HARD SHADOW",
                            value = state.hardShadowDp,
                            range = 0f..8f,
                            displayValue = "${state.hardShadowDp.toInt()}dp",
                            onValueChange = { onUpdateState(state.copy(hardShadowDp = it)) }
                        )
                        SliderSettingRow(
                            label = "RADIUS SUDUT",
                            value = state.cornerRadiusDp,
                            range = 0f..18f,
                            displayValue = "${state.cornerRadiusDp.toInt()}dp",
                            onValueChange = { onUpdateState(state.copy(cornerRadiusDp = it)) }
                        )
                    }

                    if (installedIconPacks.isNotEmpty()) {
                        item {
                            SectionTitle("ICON PACK TERPASANG")
                            Spacer(modifier = Modifier.height(6.dp))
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
                    // WALLPAPER (Built-in HTML Vector Wallpapers + Gallery Photo + Treatment)
                    item {
                        SectionTitle("WALLPAPER VEKTOR BAWAAN SLID3")
                        Spacer(modifier = Modifier.height(6.dp))
                        val vectorOptions = listOf(
                            "" to "MATI",
                            "shibuya" to "SHIBUYA",
                            "dreamcast" to "STRIPES",
                            "cybergrid" to "RADAR"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            vectorOptions.forEach { (id, label) ->
                                val selected = state.vectorWallpaper == id
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selected) pal.orange else pal.navyBg)
                                        .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                        .clickable {
                                            onUpdateState(state.copy(vectorWallpaper = id, wallpaperUri = if (id.isNotBlank()) "" else state.wallpaperUri))
                                        }
                                        .padding(vertical = 9.dp)
                                ) {
                                    Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    item {
                        SectionTitle("WALLPAPER GALERI KUSTOM")
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ActionBtn(
                                icon = Icons.Rounded.Image,
                                label = "PILIH FOTO GALERI",
                                accent = pal.cobalt,
                                onClick = onPickWallpaper,
                                modifier = Modifier.weight(1f)
                            )
                            ActionBtn(
                                icon = Icons.Rounded.DeleteOutline,
                                label = "HAPUS",
                                accent = pal.navyBg,
                                onClick = onClearWallpaper
                            )
                        }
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
                                val selected = state.wallpaperMode == mode
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selected) pal.orange else pal.navyBg)
                                        .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                        .clickable { onUpdateState(state.copy(wallpaperMode = mode)) }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(label, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        SliderSettingRow(
                            label = "KEGELAPAN SCRIM",
                            value = state.wallpaperDim,
                            range = 0.15f..0.85f,
                            displayValue = "${(state.wallpaperDim * 100).toInt()}%",
                            onValueChange = { onUpdateState(state.copy(wallpaperDim = it)) }
                        )
                    }
                }

                2 -> {
                    // TATA LETAK (Grid Cols, Left-Handed, Stage Cards, 4x1 Custom Widget Management)
                    item {
                        SectionTitle("WIDGET KUSTOM 4x1 DI HERO STAGE")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.customWidgetId >= 0) {
                                "Widget 4x1 aktif terpasang bersih di Hero Stage (tanpa tombol mengganggu)."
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
                                ActionBtn(
                                    icon = Icons.Rounded.DeleteOutline,
                                    label = "HAPUS",
                                    accent = pal.navyBg,
                                    onClick = onRemoveCustomWidget
                                )
                            }
                        }
                    }

                    item {
                        SectionTitle("KOLOM FILE GRID")
                        Spacer(modifier = Modifier.height(6.dp))
                        OptionRow(
                            options = listOf("3", "4", "5"),
                            selected = state.gridCols.toString(),
                            onSelect = { onUpdateState(state.copy(gridCols = it.toInt())) }
                        )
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
                                ToggleSettingRow(
                                    label = label,
                                    checked = enabled,
                                    onCheckedChange = { check ->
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
                                )
                            }
                        }
                    }

                    item {
                        SectionTitle("ERGONOMI & AUDIO")
                        ToggleSettingRow(
                            label = "MODE TANGAN KIRI (LEFT-HANDED)",
                            checked = state.leftHanded,
                            onCheckedChange = { onUpdateState(state.copy(leftHanded = it)) }
                        )
                        ToggleSettingRow(
                            label = "EFEK SUARA SINTETIS SLID3",
                            checked = state.soundOn,
                            onCheckedChange = { onUpdateState(state.copy(soundOn = it)) }
                        )
                    }
                }

                else -> {
                    // SISTEM
                    item {
                        SectionTitle("INTEGRASI ANDROID")
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ActionBtn(
                                icon = Icons.Rounded.Home,
                                label = "JADIKAN LAUNCHER DEFAULT",
                                accent = pal.cobalt,
                                onClick = onOpenDefaultLauncherSettings,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ActionBtn(
                                icon = Icons.Rounded.NotificationsActive,
                                label = "IZIN AKSES NOTIFIKASI",
                                accent = pal.cobalt,
                                onClick = onOpenNotifSettings,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ActionBtn(
                                icon = Icons.Rounded.ContentCopy,
                                label = "SALIN BACKUP TEMA (JSON)",
                                accent = pal.navyBg,
                                onClick = onExportJson,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ActionBtn(
                                icon = Icons.Rounded.RestartAlt,
                                label = "RESET KE PENGATURAN AWAL",
                                accent = pal.orange,
                                onClick = onResetDefault,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Slid3ViseguWatermark(onOpenPortfolio = onOpenPortfolio)
                    }
                }
            }
        }

        // Bottom Close Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.navyBg)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            ActionBtn(
                icon = Icons.Rounded.Check,
                label = "SELESAI & KEMBALI KE HOME",
                accent = pal.orange,
                onClick = onClose,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    val pal = LocalSlid3Palette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.width(4.dp).height(13.dp).background(pal.orange))
        Text(
            text = title,
            color = pal.accent2,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontSize = 11.5.sp,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun SwatchRow(
    label: String,
    swatches: List<Long>,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.85f),
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            modifier = Modifier.width(62.dp)
        )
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
private fun OptionRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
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
private fun SliderSettingRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    displayValue: String,
    onValueChange: (Float) -> Unit
) {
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
            colors = SliderDefaults.colors(
                thumbColor = pal.orange,
                activeTrackColor = pal.orange,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            )
        )
    }
}

@Composable
private fun ToggleSettingRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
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
        Text(
            text = label,
            color = Color.White,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = pal.orange,
                uncheckedThumbColor = Color.White.copy(alpha = 0.75f),
                uncheckedTrackColor = pal.navyDeep
            )
        )
    }
}

@Composable
private fun ActionBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
        Text(
            text = label,
            color = Color.White,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontSize = 11.sp
        )
    }
}
