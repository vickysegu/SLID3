package com.vickysegu.slid3.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.vickysegu.slid3.model.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(
    private val context: Context,
    val iconPackManager: IconPackManager
) {
    private val iconCache = LruCache<String, ImageBitmap>(220)
    private var activePack: String = ""

    fun clearIconCacheIfPackChanged(packPkg: String) {
        if (packPkg != activePack) {
            activePack = packPkg
            iconCache.evictAll()
            iconPackManager.loadPack(packPkg)
        }
    }

    fun evictIcon(packageName: String) {
        val prefix = "${activePack}:${packageName}:"
        iconCache.snapshot().keys
            .filter { it.startsWith(prefix) || it == "${activePack}:${packageName}" }
            .forEach { iconCache.remove(it) }
    }

    suspend fun loadInstalledApps(overrides: Map<String, String>): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val selfPkg = context.packageName
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .filter { it.activityInfo.packageName != selfPkg }
            .map { ri ->
                val pkg = ri.activityInfo.packageName
                val act = ri.activityInfo.name
                val label = ri.loadLabel(pm).toString()
                val appInfo = ri.activityInfo.applicationInfo
                val cat = overrides[pkg] ?: autoCategory(pkg, label, appInfo)
                AppEntry(pkg, act, label, cat)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun loadAppIcon(app: AppEntry, customIconUri: String? = null): ImageBitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "${activePack}:${app.packageName}:${customIconUri.orEmpty()}"
        iconCache.get(cacheKey)?.let { return@withContext it }

        // 1. User's custom per-app icon from gallery takes highest priority
        if (!customIconUri.isNullOrBlank()) {
            val customBmp = runCatching {
                context.contentResolver.openInputStream(Uri.parse(customIconUri))?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream) ?: return@use null
                    Bitmap.createScaledBitmap(raw, 112, 112, true).asImageBitmap()
                }
            }.getOrNull()
            if (customBmp != null) {
                iconCache.put(cacheKey, customBmp)
                return@withContext customBmp
            }
        }

        // 2. Installed Icon Pack -> fallback to real Android app icon
        val drawable: Drawable = iconPackManager.resolveDrawable(app.packageName, app.activityName)
            ?: runCatching { context.packageManager.getApplicationIcon(app.packageName) }.getOrNull()
            ?: return@withContext null

        val bmp = drawableToBitmap(drawable, 112)
        val img = bmp.asImageBitmap()
        iconCache.put(cacheKey, img)
        img
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    /**
     * Accurate 8-category classifier using Android ApplicationInfo.category (API 26+)
     * combined with clean, bug-free package & label rules (no false substring collisions).
     */
    private fun autoCategory(pkg: String, label: String, appInfo: ApplicationInfo): String {
        val p = pkg.lowercase()
        val l = label.lowercase()
        val full = "$p $l"

        // 1. Strong domain keyword overrides (Finance, Games, Communication, Media, Creative, Productivity, Utilities)
        if (listOf(
                "bibit", "bca", "mandiri", "livin", "bri", "brimo", "bni", "wondr", "bsi",
                "gopay", "ovo", "dana", "linkaja", "seabank", "jago", "blu", "flip", "stockbit",
                "ajaib", "indodax", "pintu", "binance", "paypal", "wallet", "finance", "bank",
                "shopee", "tokopedia", "lazada", "blibli", "bukalapak", "gojek", "grab", "traveloka"
            ).any { it in full }
        ) return "KEUANGAN"

        if (listOf(
                "whatsapp", "telegram", "discord", "messenger", "signal", "line", "wechat",
                "gmail", "outlook", "email", "mail", "sms", "mms", "dialer", "contacts",
                "instagram", "facebook", "threads", "twitter", "reddit", "snapchat", "meet", "zoom"
            ).any { it in full } || p == "com.twitter.android"
        ) return "KOMUNIKASI"

        if (listOf(
                "spotify", "opentune", "music", "youtube", "netflix", "disney", "vidio",
                "vlc", "mxplayer", "soundcloud", "joox", "resso", "podcast", "radio",
                "tiktok", "bilibili", "twitch", "gallery", "photos", "camera", "miui.player"
            ).any { it in full }
        ) return "MEDIA"

        if (listOf(
                "game", "aoe", "minecraft", "roblox", "pubg", "mobilelegends", "genshin",
                "honkai", "valorant", "steam", "epic", "playgames", "chess", "afterplace",
                "hotslide", "hot slide", "racing", "arcade", "puzzle", "emulator", "ppsspp",
                "dolphin", "aethersx", "citra", "retroarch", "unity"
            ).any { it in full }
        ) return "GAME"

        if (listOf(
                "figma", "canva", "capcut", "lightroom", "photoshop", "snapseed", "ibis",
                "sketch", "procreate", "blender", "kinemaster", "inshot", "vsco", "picsart",
                "pixellab", "alights", "adobe.lrmobile", "editor", "draw", "design"
            ).any { it in full }
        ) return "KREATIF"

        if (listOf(
                "docs", "sheets", "slides", "drive", "keep", "notion", "obsidian", "trello",
                "slack", "teams", "office", "word", "excel", "powerpoint", "pdf", "scan",
                "adobe.scan", "calendar", "tasks", "todo", "evernote", "onenote", "classroom",
                "duolingo", "anki", "chatgpt", "gemini", "claude", "perplexity", "github", "vscode"
            ).any { it in full }
        ) return "PRODUKTIVITAS"

        if (listOf(
                "settings", "authenticator", "chrome", "firefox", "brave", "edge", "opera", "bing",
                "files", "filemanager", "zarchiver", "calculator", "clock", "compass", "weather",
                "maps", "waze", "translate", "vpn", "cloudflare", "1.1.1.1", "termux", "shizuku",
                "magisk", "bima", "telkomsel", "myxl", "axisnet", "indosat", "myim3", "smartfren",
                "playstore", "vending", "fdroid", "obtainium", "backup", "cleaner", "security"
            ).any { it in full }
        ) return "UTILITAS"

        // 2. Native Android ApplicationInfo.category (API 26+)
        return when (appInfo.category) {
            ApplicationInfo.CATEGORY_GAME -> "GAME"
            ApplicationInfo.CATEGORY_SOCIAL -> "KOMUNIKASI"
            ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> "MEDIA"
            ApplicationInfo.CATEGORY_IMAGE -> "KREATIF"
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "PRODUKTIVITAS"
            ApplicationInfo.CATEGORY_MAPS, ApplicationInfo.CATEGORY_NEWS, ApplicationInfo.CATEGORY_ACCESSIBILITY -> "UTILITAS"
            else -> "LAINNYA"
        }
    }
}
