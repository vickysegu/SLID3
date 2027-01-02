package com.vickysegu.slid3.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vickysegu.slid3.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.slid3DataStore by preferencesDataStore(name = "slid3_launcher_v1")

class LauncherPreferences(private val context: Context) {
    private object Keys {
        val PRESET = stringPreferencesKey("preset_id")
        val COBALT = longPreferencesKey("cobalt_hex")
        val ORANGE = longPreferencesKey("orange_hex")
        val ACCENT2 = longPreferencesKey("accent2_hex")
        val NAVY = longPreferencesKey("navy_hex")
        val SCANLINE = floatPreferencesKey("scanline_alpha")
        val SHADOW = floatPreferencesKey("hard_shadow_dp")
        val RADIUS = floatPreferencesKey("corner_radius_dp")
        val BG_MODE = stringPreferencesKey("bg_mode")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val FONT_MODE = stringPreferencesKey("font_mode")
        val ICON_PACK = stringPreferencesKey("icon_pack")
        val WALL_URI = stringPreferencesKey("wall_uri")
        val VECTOR_WALL = stringPreferencesKey("vector_wall")
        val WALL_MODE = stringPreferencesKey("wall_mode")
        val WALL_DIM = floatPreferencesKey("wall_dim")
        val FAVORITES = stringPreferencesKey("favorites_csv")
        val HIDDEN = stringPreferencesKey("hidden_csv")
        val RECENTS = stringPreferencesKey("recents_csv")
        val RECENT_COLLAPSED = booleanPreferencesKey("recent_collapsed")
        val PINNED_NOTIF = stringPreferencesKey("pinned_notif_csv")
        val MUTED_NOTIF = stringPreferencesKey("muted_notif_csv")
        val CAT_OVERRIDES = stringPreferencesKey("cat_overrides_json")
        val CUSTOM_CATS = stringPreferencesKey("custom_cats_csv")
        val ALLAPPS_MODE = stringPreferencesKey("allapps_mode")
        val GRID_COLS = intPreferencesKey("grid_cols")
        val LEFT_HAND = booleanPreferencesKey("left_handed")
        val SOUND_ON = booleanPreferencesKey("sound_on")
        val STAGE_IDX = intPreferencesKey("stage_idx")
        val STAGE_WIDGETS = stringPreferencesKey("stage_widgets_csv")
        val TIMER_DEFAULT_SEC = intPreferencesKey("timer_default_sec")
        val CUSTOM_WIDGET_ID = intPreferencesKey("custom_widget_id")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val QUICK_NOTE = stringPreferencesKey("quick_note")
    }

    private val defaultStageWidgets = listOf("music", "clock", "timer", "notif", "note", "widget")
    private val defaultCats = listOf("KOMUNIKASI", "MEDIA", "KREATIF", "PRODUKTIVITAS", "LAINNYA")

    val stateFlow: Flow<LauncherStateData> = context.slid3DataStore.data.map { p ->
        val parsedWidgets = csvToList(p[Keys.STAGE_WIDGETS]).ifEmpty { defaultStageWidgets }
        LauncherStateData(
            presetId = p[Keys.PRESET] ?: "slid3",
            cobaltHex = p[Keys.COBALT] ?: 0xFF1E46B8,
            orangeHex = p[Keys.ORANGE] ?: 0xFFFF5A1F,
            accent2Hex = p[Keys.ACCENT2] ?: 0xFFC8FF2E,
            navyHex = p[Keys.NAVY] ?: 0xFF090E2B,
            scanlineAlpha = p[Keys.SCANLINE] ?: 0.14f,
            hardShadowDp = p[Keys.SHADOW] ?: 4f,
            cornerRadiusDp = p[Keys.RADIUS] ?: 10f,
            bgMode = runCatching { BgStyleMode.valueOf(p[Keys.BG_MODE] ?: "GRID") }.getOrDefault(BgStyleMode.GRID),
            iconStyle = runCatching { IconStyleMode.valueOf(p[Keys.ICON_STYLE] ?: "ORIGINAL") }.getOrDefault(IconStyleMode.ORIGINAL),
            fontMode = runCatching { FontStyleMode.valueOf(p[Keys.FONT_MODE] ?: "Y2K") }.getOrDefault(FontStyleMode.Y2K),
            iconPackPackage = p[Keys.ICON_PACK] ?: "",
            wallpaperUri = p[Keys.WALL_URI] ?: "",
            vectorWallpaper = p[Keys.VECTOR_WALL] ?: "",
            wallpaperMode = runCatching { WallpaperMode.valueOf(p[Keys.WALL_MODE] ?: "DUOTONE") }.getOrDefault(WallpaperMode.DUOTONE),
            wallpaperDim = p[Keys.WALL_DIM] ?: 0.45f,
            favorites = csvToList(p[Keys.FAVORITES]),
            hiddenApps = csvToList(p[Keys.HIDDEN]).toSet(),
            recentApps = csvToList(p[Keys.RECENTS]),
            recentCollapsed = p[Keys.RECENT_COLLAPSED] ?: false,
            pinnedNotifApps = csvToList(p[Keys.PINNED_NOTIF]).toSet(),
            mutedNotifApps = csvToList(p[Keys.MUTED_NOTIF]).toSet(),
            categoryOverrides = jsonToMap(p[Keys.CAT_OVERRIDES]),
            customCategories = csvToList(p[Keys.CUSTOM_CATS]).ifEmpty { defaultCats },
            allAppsMode = runCatching { AllAppsMode.valueOf(p[Keys.ALLAPPS_MODE] ?: "LIST") }.getOrDefault(AllAppsMode.LIST),
            gridCols = (p[Keys.GRID_COLS] ?: 4).coerceIn(3, 5),
            leftHanded = p[Keys.LEFT_HAND] ?: false,
            soundOn = p[Keys.SOUND_ON] ?: true,
            stageWidgetIndex = p[Keys.STAGE_IDX] ?: 0,
            stageWidgets = parsedWidgets,
            timerDefaultSec = (p[Keys.TIMER_DEFAULT_SEC] ?: 300).coerceIn(10, 10800),
            customWidgetId = p[Keys.CUSTOM_WIDGET_ID] ?: -1,
            weatherCity = p[Keys.WEATHER_CITY]?.takeIf { it.isNotBlank() } ?: "Padang",
            quickNote = p[Keys.QUICK_NOTE] ?: "SLID3 / Kinetic Android Launcher"
        )
    }

    suspend fun save(data: LauncherStateData) {
        context.slid3DataStore.edit { p ->
            p[Keys.PRESET] = data.presetId
            p[Keys.COBALT] = data.cobaltHex
            p[Keys.ORANGE] = data.orangeHex
            p[Keys.ACCENT2] = data.accent2Hex
            p[Keys.NAVY] = data.navyHex
            p[Keys.SCANLINE] = data.scanlineAlpha
            p[Keys.SHADOW] = data.hardShadowDp
            p[Keys.RADIUS] = data.cornerRadiusDp
            p[Keys.BG_MODE] = data.bgMode.name
            p[Keys.ICON_STYLE] = data.iconStyle.name
            p[Keys.FONT_MODE] = data.fontMode.name
            p[Keys.ICON_PACK] = data.iconPackPackage
            p[Keys.WALL_URI] = data.wallpaperUri
            p[Keys.VECTOR_WALL] = data.vectorWallpaper
            p[Keys.WALL_MODE] = data.wallpaperMode.name
            p[Keys.WALL_DIM] = data.wallpaperDim
            p[Keys.FAVORITES] = data.favorites.joinToString(",")
            p[Keys.HIDDEN] = data.hiddenApps.joinToString(",")
            p[Keys.RECENTS] = data.recentApps.take(8).joinToString(",")
            p[Keys.RECENT_COLLAPSED] = data.recentCollapsed
            p[Keys.PINNED_NOTIF] = data.pinnedNotifApps.joinToString(",")
            p[Keys.MUTED_NOTIF] = data.mutedNotifApps.joinToString(",")
            p[Keys.CAT_OVERRIDES] = JSONObject(data.categoryOverrides).toString()
            p[Keys.CUSTOM_CATS] = data.customCategories.ifEmpty { defaultCats }.joinToString(",")
            p[Keys.ALLAPPS_MODE] = data.allAppsMode.name
            p[Keys.GRID_COLS] = data.gridCols
            p[Keys.LEFT_HAND] = data.leftHanded
            p[Keys.SOUND_ON] = data.soundOn
            p[Keys.STAGE_IDX] = data.stageWidgetIndex
            p[Keys.STAGE_WIDGETS] = data.stageWidgets.ifEmpty { defaultStageWidgets }.joinToString(",")
            p[Keys.TIMER_DEFAULT_SEC] = data.timerDefaultSec.coerceIn(10, 10800)
            p[Keys.CUSTOM_WIDGET_ID] = data.customWidgetId
            p[Keys.WEATHER_CITY] = data.weatherCity.ifBlank { "Padang" }
            p[Keys.QUICK_NOTE] = data.quickNote
        }
    }

    fun exportToJson(data: LauncherStateData): String = JSONObject().apply {
        put("presetId", data.presetId)
        put("cobaltHex", data.cobaltHex)
        put("orangeHex", data.orangeHex)
        put("accent2Hex", data.accent2Hex)
        put("navyHex", data.navyHex)
        put("scanlineAlpha", data.scanlineAlpha)
        put("hardShadowDp", data.hardShadowDp)
        put("cornerRadiusDp", data.cornerRadiusDp)
        put("bgMode", data.bgMode.name)
        put("iconStyle", data.iconStyle.name)
        put("fontMode", data.fontMode.name)
        put("iconPackPackage", data.iconPackPackage)
        put("vectorWallpaper", data.vectorWallpaper)
        put("wallpaperMode", data.wallpaperMode.name)
        put("gridCols", data.gridCols)
        put("leftHanded", data.leftHanded)
        put("timerDefaultSec", data.timerDefaultSec)
        put("weatherCity", data.weatherCity)
        put("quickNote", data.quickNote)
        put("stageWidgets", JSONArray(data.stageWidgets))
        put("favorites", JSONArray(data.favorites))
        put("hiddenApps", JSONArray(data.hiddenApps.toList()))
    }.toString(2)

    fun importFromJson(raw: String, current: LauncherStateData): LauncherStateData? = runCatching {
        val o = JSONObject(raw)
        current.copy(
            presetId = o.optString("presetId", current.presetId),
            cobaltHex = o.optLong("cobaltHex", current.cobaltHex),
            orangeHex = o.optLong("orangeHex", current.orangeHex),
            accent2Hex = o.optLong("accent2Hex", current.accent2Hex),
            navyHex = o.optLong("navyHex", current.navyHex),
            scanlineAlpha = o.optDouble("scanlineAlpha", current.scanlineAlpha.toDouble()).toFloat(),
            hardShadowDp = o.optDouble("hardShadowDp", current.hardShadowDp.toDouble()).toFloat(),
            cornerRadiusDp = o.optDouble("cornerRadiusDp", current.cornerRadiusDp.toDouble()).toFloat(),
            vectorWallpaper = o.optString("vectorWallpaper", current.vectorWallpaper),
            gridCols = o.optInt("gridCols", current.gridCols).coerceIn(3, 5),
            leftHanded = o.optBoolean("leftHanded", current.leftHanded),
            timerDefaultSec = o.optInt("timerDefaultSec", current.timerDefaultSec).coerceIn(10, 10800),
            weatherCity = o.optString("weatherCity", current.weatherCity).ifBlank { "Padang" },
            quickNote = o.optString("quickNote", current.quickNote)
        )
    }.getOrNull()

    private fun csvToList(csv: String?): List<String> =
        csv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    private fun jsonToMap(raw: String?): Map<String, String> = runCatching {
        if (raw.isNullOrBlank()) return emptyMap()
        val obj = JSONObject(raw)
        val out = LinkedHashMap<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = obj.optString(k)
        }
        out
    }.getOrDefault(emptyMap())
}
