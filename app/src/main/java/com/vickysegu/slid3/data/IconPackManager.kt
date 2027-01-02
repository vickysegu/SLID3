package com.vickysegu.slid3.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
import com.vickysegu.slid3.model.IconPackInfo
import org.xmlpull.v1.XmlPullParser

class IconPackManager(private val context: Context) {
    private var loadedPackPkg: String = ""
    private var packResources: Resources? = null
    private val componentMap = HashMap<String, String>()

    fun discoverInstalledPacks(): List<IconPackInfo> {
        val pm = context.packageManager
        val actions = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")
        val seen = LinkedHashMap<String, IconPackInfo>()
        for (act in actions) {
            val list = runCatching {
                pm.queryIntentActivities(Intent(act), PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())
            for (ri in list) {
                val pkg = ri.activityInfo.packageName
                if (!seen.containsKey(pkg)) {
                    seen[pkg] = IconPackInfo(pkg, ri.loadLabel(pm).toString())
                }
            }
        }
        return seen.values.sortedBy { it.label.lowercase() }
    }

    fun loadPack(packPackage: String) {
        if (packPackage == loadedPackPkg) return
        componentMap.clear()
        packResources = null
        loadedPackPkg = packPackage
        if (packPackage.isBlank()) return

        runCatching {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            packResources = res
            val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
            if (xmlId != 0) {
                parseAppFilter(res.getXml(xmlId))
            } else {
                res.assets.open("appfilter.xml").use { input ->
                    val parser = Xml.newPullParser()
                    parser.setInput(input, "UTF-8")
                    parseAppFilter(parser)
                }
            }
        }
    }

    private fun parseAppFilter(parser: XmlPullParser) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val comp = parser.getAttributeValue(null, "component")
                val draw = parser.getAttributeValue(null, "drawable")
                if (!comp.isNullOrBlank() && !draw.isNullOrBlank()) {
                    componentMap[comp] = draw
                }
            }
            event = parser.next()
        }
    }

    fun resolveDrawable(packageName: String, activityName: String): Drawable? {
        val res = packResources ?: return null
        if (loadedPackPkg.isBlank()) return null
        val key = "ComponentInfo{$packageName/$activityName}"
        val drawableName = componentMap[key] ?: return null
        val id = res.getIdentifier(drawableName, "drawable", loadedPackPkg)
        if (id == 0) return null
        return runCatching { res.getDrawable(id, null) }.getOrNull()
    }
}
