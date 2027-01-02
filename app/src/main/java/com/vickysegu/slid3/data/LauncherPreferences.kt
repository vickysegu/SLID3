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
        val CUSTOM_ICONS = stringPreferencesKey("custom_icons_json")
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
        val CAT_ICONS = stringPreferencesKey("cat_icons_json")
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
    private val defaultCats = listOf(
        "KOMUNIKASI", "MEDIA", "GAME", "KREATIF", "PRODUKTIVITAS", "KEUANGAN", "UTILITAS", "LAINNYA"
    )

    private fun readState(p: androidx.datastore.preferences.core.Preferences): LauncherStateData {
        val parsedWidgets = csvToList(p[Keys.STAGE_WIDGETS]).ifEmpty { defaultStageWidgets }
        val savedCats = csvToList(p[Keys.CUSTOM_CATS])
        val mergedCats = if (savedCats.isEmpty()) defaultCats else savedCats
        return LauncherStateData(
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
            customIcons = jsonToMap(p[Keys.CUSTOM_ICONS]),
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
            customCategories = mergedCats,
            categoryIcons = jsonToMap(p[Keys.CAT_ICONS]),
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

    private fun writeState(p: androidx.datastore.preferences.core.MutablePreferences, data: LauncherStateData) {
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
        p[Keys.CUSTOM_ICONS] = JSONObject(data.customIcons).toString()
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
        p[Keys.CAT_ICONS] = JSONObject(data.categoryIcons).toString()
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

    val stateFlow: Flow<LauncherStateData> = context.slid3DataStore.data.map { p -> readState(p) }

    suspend fun save(data: LauncherStateData) {
        context.slid3DataStore.edit { p -> writeState(p, data) }
    }

    suspend fun update(transform: (LauncherStateData) -> LauncherStateData) {
        context.slid3DataStore.edit { p ->
            val updated = transform(readState(p))
            writeState(p, updated)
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
        put("wallpaperDim", data.wallpaperDim)
        put("gridCols", data.gridCols)
        put("leftHanded", data.leftHanded)
        put("soundOn", data.soundOn)
        put("timerDefaultSec", data.timerDefaultSec)
        put("weatherCity", data.weatherCity)
        put("quickNote", data.quickNote)
        put("stageWidgets", JSONArray(data.stageWidgets))
        put("favorites", JSONArray(data.favorites))
        put("hiddenApps", JSONArray(data.hiddenApps.toList()))
        put("pinnedNotifApps", JSONArray(data.pinnedNotifApps.toList()))
        put("mutedNotifApps", JSONArray(data.mutedNotifApps.toList()))
        put("customCategories", JSONArray(data.customCategories))
        put("categoryIcons", JSONObject(data.categoryIcons))
        put("categoryOverrides", JSONObject(data.categoryOverrides))
    }.toString(2)

    fun importFromJson(raw: String, fallback: LauncherStateData): Result<LauncherStateData> = runCatching {
        val obj = JSONObject(raw.trim())
        fun jsonArrayToList(key: String, def: List<String>): List<String> {
            val arr = obj.optJSONArray(key) ?: return def
            return buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }
        fun jsonObjToMap(key: String, def: Map<String, String>): Map<String, String> {
            val sub = obj.optJSONObject(key) ?: return def
            val out = LinkedHashMap<String, String>()
            val ks = sub.keys()
            while (ks.hasNext()) {
                val k = ks.next()
                out[k] = sub.optString(k)
            }
            return out
        }
        fallback.copy(
            presetId = obj.optString("presetId", fallback.presetId),
            cobaltHex = obj.optLong("cobaltHex", fallback.cobaltHex),
            orangeHex = obj.optLong("orangeHex", fallback.orangeHex),
            accent2Hex = obj.optLong("accent2Hex", fallback.accent2Hex),
            navyHex = obj.optLong("navyHex", fallback.navyHex),
            scanlineAlpha = obj.optDouble("scanlineAlpha", fallback.scanlineAlpha.toDouble()).toFloat().coerceIn(0f, 1f),
            hardShadowDp = obj.optDouble("hardShadowDp", fallback.hardShadowDp.toDouble()).toFloat().coerceIn(0f, 8f),
            cornerRadiusDp = obj.optDouble("cornerRadiusDp", fallback.cornerRadiusDp.toDouble()).toFloat().coerceIn(0f, 24f),
            bgMode = runCatching { BgStyleMode.valueOf(obj.optString("bgMode", fallback.bgMode.name)) }.getOrDefault(fallback.bgMode),
            iconStyle = runCatching { IconStyleMode.valueOf(obj.optString("iconStyle", fallback.iconStyle.name)) }.getOrDefault(fallback.iconStyle),
            fontMode = runCatching { FontStyleMode.valueOf(obj.optString("fontMode", fallback.fontMode.name)) }.getOrDefault(fallback.fontMode),
            iconPackPackage = obj.optString("iconPackPackage", fallback.iconPackPackage),
            vectorWallpaper = obj.optString("vectorWallpaper", fallback.vectorWallpaper),
            wallpaperMode = runCatching { WallpaperMode.valueOf(obj.optString("wallpaperMode", fallback.wallpaperMode.name)) }.getOrDefault(fallback.wallpaperMode),
            wallpaperDim = obj.optDouble("wallpaperDim", fallback.wallpaperDim.toDouble()).toFloat().coerceIn(0f, 0.85f),
            gridCols = obj.optInt("gridCols", fallback.gridCols).coerceIn(3, 5),
            leftHanded = obj.optBoolean("leftHanded", fallback.leftHanded),
            soundOn = obj.optBoolean("soundOn", fallback.soundOn),
            timerDefaultSec = obj.optInt("timerDefaultSec", fallback.timerDefaultSec).coerceIn(10, 10800),
            weatherCity = obj.optString("weatherCity", fallback.weatherCity).ifBlank { "Padang" },
            quickNote = obj.optString("quickNote", fallback.quickNote),
            stageWidgets = jsonArrayToList("stageWidgets", fallback.stageWidgets).ifEmpty { defaultStageWidgets },
            favorites = jsonArrayToList("favorites", fallback.favorites),
            hiddenApps = jsonArrayToList("hiddenApps", fallback.hiddenApps.toList()).toSet(),
            pinnedNotifApps = jsonArrayToList("pinnedNotifApps", fallback.pinnedNotifApps.toList()).toSet(),
            mutedNotifApps = jsonArrayToList("mutedNotifApps", fallback.mutedNotifApps.toList()).toSet(),
            customCategories = jsonArrayToList("customCategories", fallback.customCategories).ifEmpty { defaultCats },
            categoryIcons = jsonObjToMap("categoryIcons", fallback.categoryIcons),
            categoryOverrides = jsonObjToMap("categoryOverrides", fallback.categoryOverrides)
        )
    }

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
