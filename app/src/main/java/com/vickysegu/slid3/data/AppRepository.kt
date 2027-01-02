package com.vickysegu.slid3.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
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
    private val iconCache = LruCache<String, ImageBitmap>(180)
    private var activePack: String = ""

    fun clearIconCacheIfPackChanged(packPkg: String) {
        if (packPkg != activePack) {
            activePack = packPkg
            iconCache.evictAll()
            iconPackManager.loadPack(packPkg)
        }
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
                val cat = overrides[pkg] ?: autoCategory(pkg, label)
                AppEntry(pkg, act, label, cat)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun loadAppIcon(app: AppEntry): ImageBitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "${activePack}:${app.packageName}"
        iconCache.get(cacheKey)?.let { return@withContext it }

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

    private fun autoCategory(pkg: String, label: String): String {
        val s = "$pkg $label".lowercase()
        return when {
            listOf("whatsapp", "telegram", "discord", "mail", "gmail", "msg", "sms", "phone", "dialer", "instagram", "twitter", "x.").any { it in s } -> "KOMUNIKASI"
            listOf("spotify", "music", "youtube", "netflix", "video", "gallery", "photos", "camera", "tiktok").any { it in s } -> "MEDIA"
            listOf("figma", "canva", "sketch", "draw", "edit", "studio", "lightroom", "snapseed").any { it in s } -> "KREATIF"
            listOf("docs", "sheets", "drive", "keep", "note", "calendar", "clock", "calc", "files", "browser", "chrome", "notion").any { it in s } -> "PRODUKTIVITAS"
            else -> "LAINNYA"
        }
    }
}
