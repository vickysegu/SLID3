package com.vickysegu.slid3.model

import android.app.PendingIntent
import android.app.RemoteInput
import androidx.compose.runtime.Immutable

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
    val category: String = "LAINNYA"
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
data class ThemePreset(
    val id: String,
    val name: String,
    val cobaltHex: Long,
    val orangeHex: Long,
    val navyHex: Long
)

@Immutable
data class LauncherStateData(
    val presetId: String = "slid3_vector",
    val cobaltHex: Long = 0xFF2E53A8,
    val orangeHex: Long = 0xFFE86A28,
    val navyHex: Long = 0xFF151A48,
    val scanlineAlpha: Float = 0.08f,
    val hardShadowDp: Float = 4f,
    val cornerRadiusDp: Float = 6f,
    val bgMode: BgStyleMode = BgStyleMode.GRID,
    val iconStyle: IconStyleMode = IconStyleMode.ORIGINAL,
    val fontMode: FontStyleMode = FontStyleMode.Y2K,
    val iconPackPackage: String = "",
    val wallpaperUri: String = "",
    val wallpaperMode: WallpaperMode = WallpaperMode.DUOTONE,
    val wallpaperDim: Float = 0.45f,
    val favorites: List<String> = emptyList(),
    val hiddenApps: Set<String> = emptySet(),
    val recentApps: List<String> = emptyList(),
    val recentCollapsed: Boolean = false,
    val pinnedNotifApps: Set<String> = emptySet(),
    val mutedNotifApps: Set<String> = emptySet(),
    val categoryOverrides: Map<String, String> = emptyMap(),
    val customCategories: List<String> = listOf("KOMUNIKASI", "MEDIA", "KREATIF", "PRODUKTIVITAS", "LAINNYA"),
    val allAppsMode: AllAppsMode = AllAppsMode.LIST,
    val gridCols: Int = 4,
    val leftHanded: Boolean = false,
    val soundOn: Boolean = true,
    val stageWidgetIndex: Int = 0,
    val quickNote: String = "SLID3 · Pure Flat Y2K"
)

object Slid3Presets {
    val ALL = listOf(
        ThemePreset("slid3_vector", "SLID3 CLASSIC", 0xFF2E53A8, 0xFFE86A28, 0xFF151A48),
        ThemePreset("jet_set", "JET SET", 0xFF0E9F6E, 0xFFF59E0B, 0xFF0B2520),
        ThemePreset("dreamcast", "DREAMCAST", 0xFF2563EB, 0xFFFF6B00, 0xFF11183C),
        ThemePreset("wip3out_tdr", "WIP3OUT TDR", 0xFF334155, 0xFFF97316, 0xFF0F172A),
        ThemePreset("amoled", "AMOLED", 0xFF1E293B, 0xFF38BDF8, 0xFF000000)
    )
}
