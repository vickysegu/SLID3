package com.vickysegu.slid3.model

import android.app.PendingIntent
import android.app.RemoteInput
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

enum class LauncherScreen { HOME, ALL_APPS, NOTIF_HUB }
enum class AllAppsMode { LIST, GRID }
enum class IconStyleMode { ORIGINAL, MONO, OUTLINE }
enum class FontStyleMode { Y2K, MONO, SANS }
enum class BgStyleMode { GRID, FROSTED, DUOTONE, AMOLED }
enum class WallpaperMode { SCRIM, DUOTONE, GRID }

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: String = "UTILITAS"
)

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String
)

@Immutable
data class NotifItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val sender: String,
    val text: String,
    val timeLabel: String,
    val timestamp: Long,
    val contentIntent: PendingIntent? = null,
    val replyIntent: PendingIntent? = null,
    val remoteInput: RemoteInput? = null
)

@Immutable
data class WeatherInfo(
    val cityName: String = "Padang",
    val tempC: Int = 29,
    val humidity: Int = 75,
    val weatherCode: Int = 1,
    val condition: String = "Cerah Berawan",
    val isLive: Boolean = false
)

@Immutable
data class MediaTrackState(
    val title: String = "Siap Putar Musik",
    val artist: String = "Buka Spotify / YouTube Music",
    val isPlaying: Boolean = false,
    val progressFraction: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val albumArt: ImageBitmap? = null,
    val packageName: String = "",
    val hasActiveSession: Boolean = false
)

@Immutable
data class ThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val cobaltHex: Long,
    val orangeHex: Long,
    val accent2Hex: Long,
    val navyHex: Long,
    val bgMode: BgStyleMode = BgStyleMode.GRID,
    val scanlineAlpha: Float = 0.14f,
    val cornerRadiusDp: Float = 10f,
    val iconStyle: IconStyleMode = IconStyleMode.ORIGINAL,
    val fontMode: FontStyleMode = FontStyleMode.Y2K,
    val gridCols: Int = 4
)

@Immutable
data class LauncherStateData(
    val presetId: String = "slid3",
    val cobaltHex: Long = 0xFF1E46B8,
    val orangeHex: Long = 0xFFFF5A1F,
    val accent2Hex: Long = 0xFFC8FF2E,
    val navyHex: Long = 0xFF090E2B,
    val scanlineAlpha: Float = 0.14f,
    val hardShadowDp: Float = 4f,
    val cornerRadiusDp: Float = 10f,
    val bgMode: BgStyleMode = BgStyleMode.GRID,
    val iconStyle: IconStyleMode = IconStyleMode.ORIGINAL,
    val fontMode: FontStyleMode = FontStyleMode.Y2K,
    val iconPackPackage: String = "",
    val customIcons: Map<String, String> = emptyMap(),
    val wallpaperUri: String = "",
    val vectorWallpaper: String = "",
    val wallpaperMode: WallpaperMode = WallpaperMode.DUOTONE,
    val wallpaperDim: Float = 0.45f,
    val favorites: List<String> = emptyList(),
    val hiddenApps: Set<String> = emptySet(),
    val recentApps: List<String> = emptyList(),
    val recentCollapsed: Boolean = false,
    val pinnedNotifApps: Set<String> = emptySet(),
    val mutedNotifApps: Set<String> = emptySet(),
    val categoryOverrides: Map<String, String> = emptyMap(),
    val customCategories: List<String> = listOf(
        "KOMUNIKASI", "MEDIA", "GAME", "KREATIF", "PRODUKTIVITAS", "KEUANGAN", "UTILITAS", "LAINNYA"
    ),
    val categoryIcons: Map<String, String> = emptyMap(),
    val allAppsMode: AllAppsMode = AllAppsMode.LIST,
    val gridCols: Int = 4,
    val leftHanded: Boolean = false,
    val soundOn: Boolean = true,
    val stageWidgetIndex: Int = 0,
    val stageWidgets: List<String> = listOf("music", "clock", "timer", "notif", "note", "widget"),
    val timerDefaultSec: Int = 300,
    val customWidgetId: Int = -1,
    val weatherCity: String = "Padang",
    val quickNote: String = "SLID3 / Kinetic Android Launcher"
)

object Slid3Presets {
    val ALL = listOf(
        ThemePreset(
            id = "slid3",
            name = "SLID3 VECTOR",
            subtitle = "Cobalt / Orange / Lime",
            cobaltHex = 0xFF1E46B8,
            orangeHex = 0xFFFF5A1F,
            accent2Hex = 0xFFC8FF2E,
            navyHex = 0xFF090E2B,
            bgMode = BgStyleMode.GRID,
            scanlineAlpha = 0.14f,
            cornerRadiusDp = 10f,
            iconStyle = IconStyleMode.ORIGINAL,
            fontMode = FontStyleMode.Y2K
        ),
        ThemePreset(
            id = "acid",
            name = "ACID CYBER",
            subtitle = "Obsidian / Acid Lime",
            cobaltHex = 0xFF19331E,
            orangeHex = 0xFFC8FF2E,
            accent2Hex = 0xFFC8FF2E,
            navyHex = 0xFF060D08,
            bgMode = BgStyleMode.GRID,
            scanlineAlpha = 0.12f,
            cornerRadiusDp = 8f,
            iconStyle = IconStyleMode.MONO,
            fontMode = FontStyleMode.Y2K
        ),
        ThemePreset(
            id = "classic",
            name = "COBALT CLASSIC",
            subtitle = "Kobalt / Flat Y2K",
            cobaltHex = 0xFF2E53A8,
            orangeHex = 0xFFE86A28,
            accent2Hex = 0xFF38BDF8,
            navyHex = 0xFF151A48,
            bgMode = BgStyleMode.GRID,
            scanlineAlpha = 0.25f,
            cornerRadiusDp = 10f,
            iconStyle = IconStyleMode.ORIGINAL,
            fontMode = FontStyleMode.Y2K
        ),
        ThemePreset(
            id = "wipeout",
            name = "WIP3OUT TDR",
            subtitle = "Slate / Minimalis 99",
            cobaltHex = 0xFF57534E,
            orangeHex = 0xFFF97316,
            accent2Hex = 0xFFFBBF24,
            navyHex = 0xFF292524,
            bgMode = BgStyleMode.DUOTONE,
            scanlineAlpha = 0.10f,
            cornerRadiusDp = 6f,
            iconStyle = IconStyleMode.MONO,
            fontMode = FontStyleMode.MONO
        ),
        ThemePreset(
            id = "minimal",
            name = "NEO-FLAT",
            subtitle = "Bersih / Tanpa CRT",
            cobaltHex = 0xFF2B4C9B,
            orangeHex = 0xFF38BDF8,
            accent2Hex = 0xFF93C5FD,
            navyHex = 0xFF101536,
            bgMode = BgStyleMode.DUOTONE,
            scanlineAlpha = 0.0f,
            cornerRadiusDp = 12f,
            iconStyle = IconStyleMode.ORIGINAL,
            fontMode = FontStyleMode.SANS
        ),
        ThemePreset(
            id = "amoled",
            name = "AMOLED CYBER",
            subtitle = "Hitam Pekat / Tajam",
            cobaltHex = 0xFF1E293B,
            orangeHex = 0xFFFF6B2C,
            accent2Hex = 0xFFC8FF2E,
            navyHex = 0xFF000000,
            bgMode = BgStyleMode.AMOLED,
            scanlineAlpha = 0.15f,
            cornerRadiusDp = 8f,
            iconStyle = IconStyleMode.MONO,
            fontMode = FontStyleMode.MONO
        ),
        ThemePreset(
            id = "compact",
            name = "ONE-HAND 5x",
            subtitle = "Padat / Outline",
            cobaltHex = 0xFF2E53A8,
            orangeHex = 0xFFE86A28,
            accent2Hex = 0xFFFB923C,
            navyHex = 0xFF151A48,
            bgMode = BgStyleMode.DUOTONE,
            scanlineAlpha = 0.20f,
            cornerRadiusDp = 8f,
            iconStyle = IconStyleMode.OUTLINE,
            fontMode = FontStyleMode.Y2K,
            gridCols = 5
        )
    )
}
