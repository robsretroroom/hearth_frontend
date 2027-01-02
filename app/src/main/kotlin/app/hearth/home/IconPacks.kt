package app.hearth.home

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/** An installed icon pack: its package and the name shown in the picker. */
data class IconPack(val pkg: String, val label: String)

/**
 * Icon packs in the usual launcher format (ADW, Nova and Apex themes). A pack lists, for each app, the drawable that replaces its icon
 * in an appfilter.xml file. Apps the pack does not cover keep the icon Android gives them.
 */
object IconPacks {
    private val actions = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.anddoes.launcher.THEME", "com.fede.launcher.THEME_ICONPACK")

    /** The pack in use, "" for none. Read by the icons, so they redraw when it changes. */
    var active by mutableStateOf("")
        private set
    private var map: Map<String, String> = emptyMap()

    fun installed(ctx: Context): List<IconPack> {
        val pm = ctx.packageManager
        val out = LinkedHashMap<String, IconPack>()
        for (a in actions) {
            runCatching { pm.activitiesFor(Intent(a)) }.getOrDefault(emptyList()).forEach {
                val pkg = it.activityInfo.packageName
                if (pkg !in out) out[pkg] = IconPack(pkg, it.loadLabel(pm).toString())
            }
        }
        return out.values.sortedBy { it.label.lowercase() }
    }

    /** Reads the pack's list off the main thread. [pkg] "" switches back to the system icons. */
    suspend fun use(ctx: Context, pkg: String) {
        if (pkg == active) return
        val m = if (pkg.isBlank()) emptyMap() else withContext(Dispatchers.IO) { runCatching { read(ctx, pkg) }.getOrDefault(emptyMap()) }
        map = m
        // a pack that is gone or has no usable list counts as none
        active = if (m.isEmpty()) "" else pkg
    }

    private fun read(ctx: Context, pack: String): Map<String, String> {
        val pm = ctx.packageManager
        val res = pm.getResourcesForApplication(pack)
        val id = res.getIdentifier("appfilter", "xml", pack)
        val parser: XmlPullParser = if (id != 0) res.getXml(id) else {
            XmlPullParserFactory.newInstance().newPullParser().also { it.setInput(res.assets.open("appfilter.xml"), null) }
        }
        val out = HashMap<String, String>()
        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && parser.name == "item") {
                val comp = parser.getAttributeValue(null, "component")
                val draw = parser.getAttributeValue(null, "drawable")
                // "ComponentInfo{package/activity}"
                if (comp != null && draw != null && comp.startsWith("ComponentInfo{") && comp.endsWith("}")) {
                    out.putIfAbsent(comp.substring(14, comp.length - 1), draw)
                }
            }
            ev = parser.next()
        }
        return out
    }

    /** The pack's icon for an app, or null when no pack is in use or it has none for this app. */
    fun icon(ctx: Context, pkg: String): Bitmap? {
        val pack = active
        if (pack.isEmpty()) return null
        val pm = ctx.packageManager
        val comp = pm.getLaunchIntentForPackage(pkg)?.component ?: return null
        val name = map[comp.flattenToString()] ?: map["${comp.packageName}/${comp.className}"] ?: return null
        return runCatching {
            val res = pm.getResourcesForApplication(pack)
            val rid = res.getIdentifier(name, "drawable", pack).takeIf { it != 0 } ?: res.getIdentifier(name, "mipmap", pack)
            if (rid == 0) null else res.getDrawable(rid, null).toBitmap(128, 128)
        }.getOrNull()
    }
}
