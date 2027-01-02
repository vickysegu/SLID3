package com.vickysegu.slid3.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.*
import com.vickysegu.slid3.ui.components.Slid3ViseguWatermark
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette

@Composable
fun SettingsModal(
    state: LauncherStateData,
    allApps: List<AppEntry>,
    installedIconPacks: List<IconPackInfo>,
    onUpdateState: (LauncherStateData) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onPickCustomWidget: () -> Unit,
    onRemoveCustomWidget: () -> Unit,
    onOpenHomeRoleSettings: () -> Unit,
    onOpenNotifListenerSettings: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onResetDefaults: () -> Unit,
    onOpenViseguPortfolio: () -> Unit,
    onClose: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    var tab by remember { mutableStateOf("TEMA") }
    val tabs = listOf("TEMA", "TATA LETAK", "SISTEM", "GESTUR")

    val allStageWidgetDefs = listOf(
        "music" to "♪ MiniDisc",
        "clock" to "◈ Jam 3D",
        "timer" to "⏱ Timer",
        "notif" to "★ Notif",
        "note" to "✎ Catatan",
        "widget" to "⊞ Widget Android"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(pal.modalBg, RoundedCornerShape(8.dp))
                .border(2.dp, Color.White, RoundedCornerShape(8.dp))
        ) {
            // Sticky Header
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.cobalt)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "PENGATURAN LAUNCHER",
                    color = Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontSize = 14.sp,
                    letterSpacing = 1.sp
                )
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Tutup",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp).clickable(onClick = onClose)
                )
            }

            // 4-Tab Sticky Bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.navyDeep)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                tabs.forEach { t ->
                    val sel = tab == t
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .background(if (sel) pal.orange else pal.surfaceCard, RoundedCornerShape(4.dp))
                            .border(1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                            .clickable { tab = t }
                            .padding(vertical = 7.dp)
                    ) {
                        Text(t, color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.5.sp)
                    }
                }
            }

            // Tab Body
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                when (tab) {
                    "TEMA" -> {
                        SectionLabel("PRESET GAYA SLID3 ↘")
                        Slid3Presets.ALL.chunked(2).forEach { rowPresets ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                rowPresets.forEach { pr ->
                                    PresetChip(pr, state.presetId == pr.id, Modifier.weight(1f)) {
                                        onUpdateState(
                                            state.copy(
                                                presetId = pr.id,
                                                cobaltHex = pr.cobaltHex,
                                                orangeHex = pr.orangeHex,
                                                accent2Hex = pr.accent2Hex,
                                                navyHex = pr.navyHex,
                                                bgMode = pr.bgMode,
                                                scanlineAlpha = pr.scanlineAlpha,
                                                cornerRadiusDp = pr.cornerRadiusDp,
                                                iconStyle = pr.iconStyle,
                                                fontMode = pr.fontMode,
                                                gridCols = pr.gridCols
                                            )
                                        )
                                    }
                                }
                                if (rowPresets.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }

                        SectionLabel("GAYA IKON & ICON PACK (appfilter.xml) ↘")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            IconStyleMode.entries.forEach { mode ->
                                val sel = state.iconStyle == mode
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(if (sel) pal.orange else pal.surfaceCard, RoundedCornerShape(4.dp))
                                        .border(1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                        .clickable { onUpdateState(state.copy(iconStyle = mode)) }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(mode.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard, RoundedCornerShape(6.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Text("Play Store Icon Pack (${installedIconPacks.size} terdeteksi):", color = pal.cyan, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                val defSel = state.iconPackPackage.isEmpty()
                                Text(
                                    text = "BAWAAN SLID3",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .background(if (defSel) pal.orange else pal.navyDeep, RoundedCornerShape(4.dp))
                                        .border(1.dp, if (defSel) Color.White else Color.White.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                        .clickable { onUpdateState(state.copy(iconPackPackage = "")) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                                installedIconPacks.take(3).forEach { pack ->
                                    val sel = state.iconPackPackage == pack.packageName
                                    Text(
                                        text = pack.label.uppercase().take(12),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier
                                            .background(if (sel) pal.orange else pal.navyDeep, RoundedCornerShape(4.dp))
                                            .border(1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                            .clickable { onUpdateState(state.copy(iconPackPackage = pack.packageName)) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        SectionLabel("DETAIL VISUAL & CUSTOM WALLPAPER ↘")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard, RoundedCornerShape(6.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Text("CRT Scanline: ${(state.scanlineAlpha * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                            Slider(
                                value = state.scanlineAlpha,
                                onValueChange = { onUpdateState(state.copy(scanlineAlpha = it)) },
                                valueRange = 0f..0.3f,
                                colors = SliderDefaults.colors(thumbColor = pal.orange, activeTrackColor = pal.orange)
                            )
                            Text("Gelap Wallpaper: ${(state.wallpaperDim * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                            Slider(
                                value = state.wallpaperDim,
                                onValueChange = { onUpdateState(state.copy(wallpaperDim = it)) },
                                valueRange = 0f..0.85f,
                                colors = SliderDefaults.colors(thumbColor = pal.orange, activeTrackColor = pal.orange)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "⬆ PILIH WALLPAPER (+AUTO PALET)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .background(pal.orange, RoundedCornerShape(4.dp))
                                        .clickable(onClick = onPickWallpaper)
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                                if (state.wallpaperUri.isNotEmpty()) {
                                    Text(
                                        text = "✕ RESET",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier
                                            .background(Color(0xFF991B1B), RoundedCornerShape(4.dp))
                                            .clickable(onClick = onClearWallpaper)
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    "TATA LETAK" -> {
                        SectionLabel("KARTU HERO STAGE & CUSTOM WIDGET ↘")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard, RoundedCornerShape(6.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                "Pilih kartu yang tampil di Hero Stage (minimal 1 aktif):",
                                color = Color.White.copy(alpha = 0.80f),
                                fontSize = 10.5.sp
                            )
                            allStageWidgetDefs.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (id, label) ->
                                        val active = id in state.stageWidgets
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(if (active) pal.cobalt else pal.navyDeep, RoundedCornerShape(6.dp))
                                                .border(1.dp, if (active) pal.accent2 else Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                                .clickable {
                                                    val next = if (active) {
                                                        if (state.stageWidgets.size > 1) state.stageWidgets - id else state.stageWidgets
                                                    } else {
                                                        state.stageWidgets + id
                                                    }
                                                    onUpdateState(state.copy(stageWidgets = next, stageWidgetIndex = 0))
                                                }
                                                .padding(vertical = 7.dp, horizontal = 6.dp)
                                        ) {
                                            Text(
                                                text = if (active) "✓ $label" else label,
                                                color = if (active) pal.accent2 else Color.White.copy(alpha = 0.65f),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (state.customWidgetId >= 0) "⊞ GANTI WIDGET ANDROID" else "+ PASANG WIDGET ANDROID",
                                    color = pal.ink,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .background(pal.accent2, RoundedCornerShape(4.dp))
                                        .clickable {
                                            onClose()
                                            onPickCustomWidget()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                                if (state.customWidgetId >= 0) {
                                    Text(
                                        text = "HAPUS ✕",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier
                                            .background(Color(0xFF991B1B), RoundedCornerShape(4.dp))
                                            .clickable(onClick = onRemoveCustomWidget)
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        SectionLabel("CATATAN STAGE WIDGET ↘")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.navyDeep, RoundedCornerShape(4.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                .padding(10.dp)
                        ) {
                            BasicTextField(
                                value = state.quickNote,
                                onValueChange = { onUpdateState(state.copy(quickNote = it)) },
                                textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                cursorBrush = SolidColor(pal.orange),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        SectionLabel("LOKASI CUACA LIVE (OPEN-METEO) ↘")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            var cityDraft by remember(state.weatherCity) { mutableStateOf(state.weatherCity) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(pal.navyDeep, RoundedCornerShape(4.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                    .padding(10.dp)
                            ) {
                                BasicTextField(
                                    value = cityDraft,
                                    onValueChange = { cityDraft = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                    cursorBrush = SolidColor(pal.accent2),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                text = "TERAPKAN",
                                color = pal.ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .background(pal.accent2, RoundedCornerShape(4.dp))
                                    .clickable {
                                        val clean = cityDraft.trim().ifEmpty { "Padang" }
                                        onUpdateState(state.copy(weatherCity = clean))
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            )
                        }

                        SectionLabel("APLIKASI TERSEMBUNYI (${state.hiddenApps.size}) ↘")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard, RoundedCornerShape(6.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            if (state.hiddenApps.isEmpty()) {
                                Text(
                                    "Belum ada app tersembunyi. Tahan lama app di Home/All Apps untuk menyembunyikan atau pin favorit.",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 11.sp
                                )
                            } else {
                                state.hiddenApps.forEach { pkg ->
                                    val appName = allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(appName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "TAMPILKAN ↺",
                                            color = pal.cyan,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier
                                                .background(pal.navyDeep, RoundedCornerShape(4.dp))
                                                .clickable { onUpdateState(state.copy(hiddenApps = state.hiddenApps - pkg)) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        SectionLabel("TAMBAH KATEGORI FOLDER ↘")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            var newCatDraft by remember { mutableStateOf("") }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(pal.navyDeep, RoundedCornerShape(4.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                    .padding(10.dp)
                            ) {
                                BasicTextField(
                                    value = newCatDraft,
                                    onValueChange = { newCatDraft = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                    cursorBrush = SolidColor(pal.accent2),
                                    modifier = Modifier.fillMaxWidth(),
                                    decorationBox = { inner ->
                                        if (newCatDraft.isEmpty()) Text("Nama kategori baru (mis. GAME)...", color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp)
                                        inner()
                                    }
                                )
                            }
                            Text(
                                text = "+ TAMBAH",
                                color = pal.ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .background(pal.accent2, RoundedCornerShape(4.dp))
                                    .clickable {
                                        val clean = newCatDraft.trim().uppercase()
                                        if (clean.isNotEmpty() && clean !in state.customCategories) {
                                            onUpdateState(state.copy(customCategories = state.customCategories + clean))
                                            newCatDraft = ""
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            )
                        }

                        SectionLabel("GRID & ERGONOMI ↘")
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Kolom Grid All Apps", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(3, 4, 5).forEach { cols ->
                                    val sel = state.gridCols == cols
                                    Text(
                                        text = "${cols}×",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .background(if (sel) pal.orange else pal.surfaceCard, RoundedCornerShape(4.dp))
                                            .clickable { onUpdateState(state.copy(gridCols = cols)) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Mode Tangan (Rel A-Z & Dek)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (state.leftHanded) "◄ KIRI" else "KANAN ►",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .background(pal.cobalt, RoundedCornerShape(4.dp))
                                    .border(1.dp, Color.White, RoundedCornerShape(4.dp))
                                    .clickable { onUpdateState(state.copy(leftHanded = !state.leftHanded)) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    "SISTEM" -> {
                        SectionLabel("IZIN LAUNCHER ANDROID ↘")
                        ActionRow("Default Home Launcher", "Setel SLID3 sebagai layar utama (ROLE_HOME)", "ATUR", onOpenHomeRoleSettings)
                        ActionRow("Akses Notifikasi & Media", "Aktifkan Notif Hub, Hub Peek, Balas Cepat & MiniDisc", "ATUR", onOpenNotifListenerSettings)

                        if (state.mutedNotifApps.isNotEmpty()) {
                            SectionLabel("NOTIF DIBISUKAN (${state.mutedNotifApps.size}) ↘")
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(pal.surfaceCard, RoundedCornerShape(6.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                    .padding(10.dp)
                            ) {
                                state.mutedNotifApps.forEach { pkg ->
                                    val appName = allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(appName, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "UNMUTE ↺",
                                            color = pal.accent2,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier
                                                .background(pal.navyDeep, RoundedCornerShape(4.dp))
                                                .clickable { onUpdateState(state.copy(mutedNotifApps = state.mutedNotifApps - pkg)) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        SectionLabel("AUDIO & BACKUP ↘")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (state.soundOn) "SFX: ON" else "SFX: OFF",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                modifier = Modifier
                                    .background(if (state.soundOn) Color(0xFF059669) else pal.surfaceCard, RoundedCornerShape(4.dp))
                                    .clickable { onUpdateState(state.copy(soundOn = !state.soundOn)) }
                                    .padding(vertical = 9.dp, horizontal = 8.dp)
                            )
                            Text(
                                text = "EXPORT ↗",
                                color = pal.cyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                modifier = Modifier
                                    .weight(1f)
                                    .background(pal.surfaceCard, RoundedCornerShape(4.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                    .clickable(onClick = onExportJson)
                                    .padding(vertical = 9.dp, horizontal = 8.dp)
                            )
                            Text(
                                text = "IMPORT ↙",
                                color = pal.accent2,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                modifier = Modifier
                                    .weight(1f)
                                    .background(pal.surfaceCard, RoundedCornerShape(4.dp))
                                    .border(1.dp, pal.accent2.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                    .clickable(onClick = onImportJson)
                                    .padding(vertical = 9.dp, horizontal = 8.dp)
                            )
                            Text(
                                text = "RESET",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                modifier = Modifier
                                    .background(Color(0xFF991B1B), RoundedCornerShape(4.dp))
                                    .clickable(onClick = onResetDefaults)
                                    .padding(vertical = 9.dp, horizontal = 8.dp)
                            )
                        }

                        // VISEGU Creator Watermark -> https://vickysegu.github.io
                        Slid3ViseguWatermark(onOpenPortfolio = onOpenViseguPortfolio)
                    }

                    else -> {
                        SectionLabel("PETA GESTUR NAVIGASI ↘")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.surfaceCard, RoundedCornerShape(6.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .padding(12.dp)
                        ) {
                            GestureRow("→ Geser Kanan (Home)", "Hub Peek + Scrub Atas/Bawah · Tarik Jauh = Full Hub")
                            GestureRow("← Geser Kiri (Home)", "All Apps Blade Kanan (di atas Home diam)")
                            GestureRow("↓ Geser Turun (Home)", "System Control Center Android")
                            GestureRow("↔ Geser Hero Stage", "Pindah kartu MiniDisc, Jam 3D, Timer, Notif, Catatan, Widget")
                            GestureRow("↕ Tahan Lama App", "Pin Home (1-6), Pindah Kategori, Sembunyikan")
                        }
                        Text(
                            text = "TES CONTROL CENTER SISTEM ↗",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .background(pal.orange, RoundedCornerShape(4.dp))
                                .clickable(onClick = onOpenControlCenter)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val pal = LocalSlid3Palette.current
    Text(
        text = text,
        color = pal.cyan,
        fontFamily = pal.displayFont,
        fontWeight = FontWeight.Black,
        fontStyle = FontStyle.Italic,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )
}

@Composable
private fun PresetChip(preset: ThemePreset, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalSlid3Palette.current
    Column(
        modifier = modifier
            .background(if (selected) pal.orange.copy(alpha = 0.24f) else pal.surfaceCard, RoundedCornerShape(8.dp))
            .border(1.5.dp, if (selected) pal.accent2 else Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(Color(preset.cobaltHex), RoundedCornerShape(2.dp)))
            Box(Modifier.size(10.dp).background(Color(preset.orangeHex), RoundedCornerShape(2.dp)))
            Box(Modifier.size(10.dp).background(Color(preset.accent2Hex), RoundedCornerShape(2.dp)))
            Box(Modifier.size(10.dp).background(Color(preset.navyHex), RoundedCornerShape(2.dp)).border(0.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(2.dp)))
        }
        Text(preset.name, color = Color.White, fontFamily = pal.displayFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 11.sp)
        Text(preset.subtitle, color = Color.White.copy(alpha = 0.72f), fontSize = 9.5.sp)
    }
}

@Composable
private fun ActionRow(title: String, sub: String, btnText: String, onClick: () -> Unit) {
    val pal = LocalSlid3Palette.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(pal.surfaceCard, RoundedCornerShape(6.dp))
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .padding(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(sub, color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp)
        }
        Text(
            text = btnText,
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            modifier = Modifier
                .background(pal.orange, RoundedCornerShape(4.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun GestureRow(key: String, desc: String) {
    val pal = LocalSlid3Palette.current
    Column {
        Text(key, color = pal.cyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Text(desc, color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp)
    }
}
