package app.hearth.home

import kotlinx.coroutines.flow.first
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import androidx.core.content.FileProvider
import java.io.File

/** [opened]: the app has the screen, although the game did not start. */
data class LaunchResult(val ok: Boolean, val message: String, val command: String, val method: String = "", val opened: Boolean = false, /** The game's file is not there: another method can't help. */ val gone: Boolean = false,
    /** Why it did not start, for the player. [message] is for the launch log, with Android's own words. */ val why: NoStart? = null) {
    /** What the window says: never Android's words. */
    val says: String get() = (why ?: if (opened) NoStart.APP_ONLY else NoStart.NOT_OPENED).words
}

/** Every reason Hearth can tell apart when a game does not start: what happened, and what to do. */
enum class NoStart(val words: String) {
    NO_EMULATOR("No emulator is set for this platform. Choose one in the platform's settings."),
    NOT_INSTALLED("The emulator for this game is not installed. Install it in Settings, Emulators."),
    COMMAND_APP("The app in your launch command is not installed. Check the command in the platform's settings."),
    FILE_GONE("The file of this game was not found. If it is on an SD card, check that the card is in."),
    METHOD("This method does not fit the emulator, so only the app opened. Try the next method."),
    APP_ONLY("The emulator could not open this game, so only the app opened. Try the next method."),
    NOT_OPENED("The emulator did not open. Try the next method, or install the emulator again."),
    NO_ID("Hearth has no ID for this game, so only the app opened. Start the game there."),
    SHORTCUT("The shortcut of this game did not work, so only the app opened. Pin it again, or try the next method."),
    NO_SHORTCUT("This game has no shortcut yet, so only the app opened. Pin one, or try the next method."),
    NOT_HOME("Shortcuts need Hearth as the home app, so only the app opened. Try the next method."),
}

/** The start comes from Roost's lockscreen. The pictures go along to the apps that show Roost's card on their Starting screen; null: there is none. */
class FromRoost(val cover: File?, val art: File?)

/**
 * Starts games. A launch command is only ever turned into an Android [Intent]. It is never handed to a shell.
 */
object LaunchEngine {

    // ---------- finding emulators ----------

    fun installedPackage(ctx: Context, emu: EmulatorDef): String? {
        val pm = ctx.packageManager
        emu.packages.firstOrNull {
            runCatching { pm.packageInfoOf(it) }.isSuccess
        }?.let { return it }
        if (emu.labels.isEmpty()) return null
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.activitiesFor(main)
        return apps.firstOrNull { ri ->
            val label = ri.loadLabel(pm).toString()
            emu.labels.any { label.equals(it, ignoreCase = true) }
        }?.activityInfo?.packageName
    }

    // ---------- starting a game ----------

    /** The variant that applies to a game: its own choice, else its platform's, else the standard. */
    fun variantFor(emu: EmulatorDef?, sys: SystemCfg?, meta: GameMeta?, override: String? = null): LaunchVariant {
        val list = Catalog.variants(emu)
        val id = override ?: meta?.launchVariant ?: sys?.launchVariant
        return list.find { it.id == id } ?: list.first()
    }

    /**
     * Hearth's colours as they are right now (background, text, accent, dark or light), as text. They are sent along with a game start,
     * so an app that continues Hearth's Starting screen (Cauldron) can paint it in Hearth's colours whatever its own theme is.
     * Set by the app before each start; empty until then.
     */
    @Volatile var themeVars: Map<String, String> = emptyMap()

    fun launch(ctx: Context, g: GameEntry, sys: SystemCfg, def: SystemDef?, emu: EmulatorDef?, meta: GameMeta?, variantId: String? = null, roost: FromRoost? = null): LaunchResult {
        val r = launchInner(ctx, g, sys, def, emu, meta, variantId, roost)
        val label = if (sys.customLaunch != null) "Custom command" else variantFor(emu, sys, meta, variantId).label
        return r.copy(method = label)
    }

    /** The app a start goes to. [direct]: it gets the game itself, not only a shortcut or a plain opening. */
    internal class Target(val pkg: String, val direct: Boolean, val kind: LaunchKind, val spec: LaunchSpec?)

    /** Null: the emulator is not installed. */
    internal fun target(ctx: Context, sys: SystemCfg, emu: EmulatorDef?, meta: GameMeta?, variantId: String? = null): Target? {
        val variant = variantFor(emu, sys, meta, variantId)
        val custom = sys.customLaunch
        val spec = custom ?: variant.spec ?: (if (variant.kind == LaunchKind.DIRECT) emu?.spec else null)
        val kind = if (custom != null) LaunchKind.DIRECT else variant.kind
        val pkg = when {
            custom != null && custom.packageName != "{pkg}" -> custom.packageName
            emu != null -> installedPackage(ctx, emu)
            else -> null
        } ?: return null
        return Target(pkg, kind == LaunchKind.DIRECT && spec != null, kind, spec)
    }

    /**
     * Null, or what to say in place of a start that hands over a file which is not there. A shortcut, or only opening the app, needs none; and without file
     * access Hearth can't know, so then the game starts as always. Looks at the file, so not on the main thread. The same for Hearth's Play and for Roost.
     */
    fun fileGone(ctx: Context, path: String, sys: SystemCfg, emu: EmulatorDef?, meta: GameMeta?, variantId: String? = null): LaunchResult? {
        if (!path.startsWith("/") || !runCatching { android.os.Environment.isExternalStorageManager() }.getOrDefault(false)) return null
        val to = target(ctx, sys, emu, meta, variantId) ?: return null
        if (!to.direct || !handsFile(to.spec!!) || File(path).exists()) return null
        return LaunchResult(false, FILE_GONE, "", if (sys.customLaunch != null) "Custom command" else variantFor(emu, sys, meta, variantId).label, gone = true, why = NoStart.FILE_GONE)
    }
    val FILE_GONE = NoStart.FILE_GONE.words

    private fun handsFile(s: LaunchSpec): Boolean = (listOfNotNull(s.data) + s.extras.map { it.value }).any { "{file." in it || "{disc.m3u}" in it }

    private fun launchInner(ctx: Context, g: GameEntry, sys: SystemCfg, def: SystemDef?, emu: EmulatorDef?, meta: GameMeta?, variantId: String?, roost: FromRoost?): LaunchResult {
        val file = File(g.path)
        val vars = mutableMapOf(
            "file.path" to g.path,
            "file.name" to file.name,
            "file.stem" to file.nameWithoutExtension,
            "rom.dir" to (file.parent ?: ""),
            "core" to (def?.core ?: ""),
            "disc.m3u" to (if (g.path.endsWith(".m3u", true)) g.path else ""),
            "game.extra" to (g.extra ?: ""),
            "game.title" to (meta?.titleOverride ?: g.title),
        )
        // GameNative export entries keep "SOURCE|id" in extra. Games added by hand hold just a Steam id.
        val extra = g.extra.orEmpty()
        vars["game.source"] = if (extra.contains('|')) extra.substringBefore('|') else "STEAM"
        vars["game.id"] = if (extra.contains('|')) extra.substringAfter('|') else extra
        val to = target(ctx, sys, emu, meta, variantId) ?: return LaunchResult(false, "The emulator is not installed.", "", why = if (emu == null) NoStart.NO_EMULATOR else NoStart.NOT_INSTALLED)
        val pkg = to.pkg; val spec = to.spec; val kind = to.kind
        vars["pkg"] = pkg
        vars.putAll(themeVars)

        val usesId = spec?.extras?.any { it.value.contains("{game.id}") } == true
        if (usesId && vars["game.id"].isNullOrBlank()) {
            return openApp(ctx, pkg, "No game id found for this entry. Opened the app only.", "", roost, NoStart.NO_ID)
        }

        val r = when (kind) {
            LaunchKind.SHORTCUT, LaunchKind.LEARNED -> shortcutLaunch(ctx, g, pkg, meta?.learned, roost)
            LaunchKind.OPEN_ONLY -> openApp(ctx, pkg, "Opened the app.", "", roost)
            LaunchKind.DIRECT -> if (spec == null) openApp(ctx, pkg, "Opened the app.", "", roost) else runDirect(ctx, spec, pkg, vars, roost)
        }
        // an own launch command can name an app that is not there
        return if (!r.ok && !r.opened && sys.customLaunch != null && runCatching { ctx.packageManager.getPackageInfo(pkg, 0) }.isFailure) r.copy(why = NoStart.COMMAND_APP) else r
    }

    /** The apps that open on Hearth's Starting picture and go on from there. */
    private val HANDOVER = setOf("app.hearth.cauldron", "app.hearth.cauldron.firelight", "app.hearth.skewer")

    /**
     * Cauldron (and Skewer) opens on Hearth's own Starting picture, so nothing may move between the two. Android ignores "no animation"
     * when another app's screen comes to the front and plays its own slide; what it does take is "grow from this place". That
     * place is the whole screen, so nothing grows: Cauldron's picture only fades in over Hearth's, which stays where it is.
     *
     * Every start gets its own mark. All games start with the same intent (the path is only an extra), and for an intent it
     * knows already Android just brings the open Cauldron to the front, without telling it about the new game.
     */
    internal fun startQuietly(ctx: Context, i: Intent, pkg: String, roost: FromRoost? = null) {
        // from Roost every app opens without a slide: Roost's own card is on the screen
        if (pkg !in HANDOVER && roost == null) { ctx.startActivity(i); return }
        if (pkg in HANDOVER) i.identifier = java.util.UUID.randomUUID().toString()
        val quiet = runCatching {
            val size = android.graphics.Point()
            @Suppress("DEPRECATION")
            ctx.getSystemService(android.hardware.display.DisplayManager::class.java).getDisplay(android.view.Display.DEFAULT_DISPLAY).getRealSize(size)
            // a view that is not on the screen counts from the screen's corner
            android.app.ActivityOptions.makeScaleUpAnimation(android.view.View(ctx), 0, 0, size.x, size.y)
        }.getOrElse { android.app.ActivityOptions.makeCustomAnimation(ctx, 0, 0) }
        ctx.startActivity(i, quiet.toBundle())
    }

    /**
     * What Cauldron and Skewer get on top when Roost starts the game: that it does, and the addresses of the cover and the artwork, each left out when there
     * is none. Only the started app may read the two (they are in the ClipData, which is what Android gives the right for).
     */
    private fun tellRoost(ctx: Context, i: Intent, pkg: String, roost: FromRoost?) {
        if (roost == null || pkg !in HANDOVER) return
        i.putExtra("hearthStart", "roost")
        var clip: android.content.ClipData? = null
        for ((key, file) in listOf("hearthCover" to roost.cover, "hearthArt" to roost.art)) {
            val uri = file?.let { runCatching { FileProvider.getUriForFile(ctx, ctx.packageName + ".files", it) }.getOrNull() } ?: continue
            i.putExtra(key, uri.toString())
            val item = android.content.ClipData.Item(uri)
            clip = clip?.apply { addItem(item) } ?: android.content.ClipData("Pictures", arrayOf("image/*"), item)
        }
        if (clip != null) { i.clipData = clip; i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    private fun runDirect(ctx: Context, spec: LaunchSpec, pkg: String, vars: Map<String, String>, roost: FromRoost?): LaunchResult {
        var command = ""
        try {
            val i = build(ctx, spec, pkg, vars, explicitActivity = true)
            tellRoost(ctx, i, pkg, roost)
            command = describe(i)
            startQuietly(ctx, i, pkg, roost)
            return LaunchResult(true, "Started", command)
        } catch (e: ActivityNotFoundException) {
            // The activity name may differ in a fork. Ask Android which activity handles the intent.
            if (spec.data != null) {
                try {
                    val i2 = build(ctx, spec, pkg, vars, explicitActivity = false)
                    val hit = ctx.packageManager
                        .activitiesFor(i2)
                        .firstOrNull { it.activityInfo.packageName == pkg }
                    if (hit != null) {
                        i2.setClassName(pkg, hit.activityInfo.name)
                        tellRoost(ctx, i2, pkg, roost)
                        command = describe(i2)
                        if (roost == null) ctx.startActivity(i2) else startQuietly(ctx, i2, pkg, roost)
                        return LaunchResult(true, "Started (activity looked up)", command)
                    }
                } catch (e2: Exception) {
                    return openApp(ctx, pkg, "Could not start the game: " + (e2.message ?: e2.javaClass.simpleName), command, roost, whyNot(e2))
                }
            }
            return openApp(ctx, pkg, "Activity not found. Opened the app only.", command, roost, NoStart.METHOD)
        } catch (e: Exception) {
            return openApp(ctx, pkg, "Could not start the game: " + (e.message ?: e.javaClass.simpleName), command, roost, whyNot(e))
        }
    }

    /** Android refuses a screen that is not open to other apps, or there is none of that name: the method is the wrong one. Anything else is the game. */
    private fun whyNot(e: Exception) = if (e is SecurityException || e is ActivityNotFoundException) NoStart.METHOD else NoStart.APP_ONLY

    private fun openApp(ctx: Context, pkg: String, message: String, command: String, roost: FromRoost?, why: NoStart = NoStart.APP_ONLY): LaunchResult {
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
            ?: return LaunchResult(false, "$message The app has no launcher activity.", command, why = NoStart.NOT_OPENED)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            if (roost == null) ctx.startActivity(i) else startQuietly(ctx, i, pkg, roost)
            LaunchResult(message.startsWith("Opened"), message, command, opened = true, why = why)
        } catch (e: Exception) {
            LaunchResult(false, message + " " + (e.message ?: ""), command, why = NoStart.NOT_OPENED)
        }
    }

    private fun shortcutLaunch(ctx: Context, g: GameEntry, pkg: String, learned: String?, roost: FromRoost?): LaunchResult {
        val la = ctx.getSystemService(LauncherApps::class.java)
        val me = Process.myUserHandle()
        if (la != null && la.hasShortcutHostPermission()) {
            try {
                if (learned != null && learned.startsWith("$pkg|")) {
                    la.startShortcut(pkg, learned.substringAfter('|'), null, null, me)
                    return LaunchResult(true, "Started the learned shortcut", "shortcut $learned")
                }
                val q = LauncherApps.ShortcutQuery().setPackage(pkg).setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
                val list = la.getShortcuts(q, me).orEmpty()
                val hit = list.firstOrNull {
                    val l = it.shortLabel?.toString().orEmpty()
                    l.isNotBlank() && (l.contains(g.title, true) || g.title.contains(l, true))
                }
                if (hit != null) {
                    la.startShortcut(hit.`package`, hit.id, null, null, me)
                    return LaunchResult(true, "Started the home screen shortcut", "shortcut " + hit.`package` + "|" + hit.id)
                }
            } catch (e: Exception) {
                return openApp(ctx, pkg, "Shortcut failed: " + (e.message ?: e.javaClass.simpleName) + ".", "", roost, NoStart.SHORTCUT)
            }
            return openApp(ctx, pkg, "No shortcut found for this game. Opened the app only.", "", roost, NoStart.NO_SHORTCUT)
        }
        return openApp(ctx, pkg, "Hearth is not the home app, so shortcuts cannot be started. Opened the app only.", "", roost, NoStart.NOT_HOME)
    }

    // ---------- building intents ----------

    fun fill(t: String, v: Map<String, String>): String {
        var r = t
        for ((k, value) in v) r = r.replace("{" + k + "}", value)
        return r
    }

    private fun flagOf(name: String): Int = when (name.uppercase()) {
        "CLEAR_TOP" -> Intent.FLAG_ACTIVITY_CLEAR_TOP
        "CLEAR_TASK" -> Intent.FLAG_ACTIVITY_CLEAR_TASK
        "NO_HISTORY" -> Intent.FLAG_ACTIVITY_NO_HISTORY
        "SINGLE_TOP" -> Intent.FLAG_ACTIVITY_SINGLE_TOP
        "NEW_TASK" -> Intent.FLAG_ACTIVITY_NEW_TASK
        "RESET_TASK_IF_NEEDED" -> Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        "NO_ANIMATION" -> Intent.FLAG_ACTIVITY_NO_ANIMATION
        else -> 0
    }

    fun build(ctx: Context, spec: LaunchSpec, pkg: String, vars: Map<String, String>, explicitActivity: Boolean): Intent {
        val v = vars.toMutableMap()
        v["pkg"] = pkg
        val needsUri = spec.data?.contains("{file.uri}") == true || spec.extras.any { it.value.contains("{file.uri}") }
        if (needsUri) {
            val path = v["file.path"].orEmpty()
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", File(path))
            ctx.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            v["file.uri"] = uri.toString()
        }
        val i = Intent()
        val activity = spec.activity?.let { if (it.startsWith(".")) pkg + it else it }
        if (explicitActivity && activity != null) i.setClassName(pkg, activity) else i.setPackage(pkg)
        i.action = spec.action ?: if (spec.data != null) Intent.ACTION_VIEW else Intent.ACTION_MAIN
        spec.data?.let { d ->
            val u = Uri.parse(fill(d, v))
            if (spec.mime != null) i.setDataAndType(u, spec.mime) else i.data = u
            if (u.scheme == "content") i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        for (e in spec.extras) {
            val value = fill(e.value, v)
            when (e.type) {
                "z" -> i.putExtra(e.key, value.toBoolean())
                "i" -> i.putExtra(e.key, value.toIntOrNull() ?: 0)
                // "a": a number when the value is one, otherwise text (some stores use text ids)
                "a" -> { val n = value.toIntOrNull(); if (n != null) i.putExtra(e.key, n) else i.putExtra(e.key, value) }
                else -> i.putExtra(e.key, value)
            }
        }
        var flags = Intent.FLAG_ACTIVITY_NEW_TASK
        for (f in spec.flags) flags = flags or flagOf(f)
        i.addFlags(flags)
        return i
    }

    /** Hearth only sets text, whole numbers and true or false. A value of another type gives back the default that was asked for. */
    private fun extraText(ex: android.os.Bundle, k: String): String = ex.getString(k)
        ?: if (ex.getInt(k, 0) == ex.getInt(k, 1)) ex.getInt(k, 0).toString() else ex.getBoolean(k).toString()

    fun describe(i: Intent): String = buildString {
        append("am start")
        val c = i.component
        if (c != null) append(" -n ").append(c.flattenToShortString()) else i.`package`?.let { append(" -p ").append(it) }
        i.action?.let { append(" -a ").append(it) }
        i.dataString?.let { append(" -d ").append(it) }
        i.type?.let { append(" -t ").append(it) }
        val ex = i.extras
        if (ex != null) for (k in ex.keySet()) append(" -e ").append(k).append(' ').append(extraText(ex, k))
    }

    // ---------- reading and writing launch commands ----------

    fun tokenize(s: String): List<String> {
        val out = ArrayList<String>()
        val cur = StringBuilder()
        var quote: Char? = null
        var has = false
        for (c in s) {
            if (quote != null) {
                if (c == quote) quote = null else cur.append(c)
            } else if (c == '"' || c == '\'') {
                quote = c
                has = true
            } else if (c.isWhitespace()) {
                if (cur.isNotEmpty() || has) {
                    out.add(cur.toString())
                    cur.clear()
                    has = false
                }
            } else {
                cur.append(c)
            }
        }
        if (cur.isNotEmpty() || has) out.add(cur.toString())
        return out
    }

    /** Reads an `am start ...` style command into a [LaunchSpec]. Returns null if no package can be found. */
    fun parseCommand(cmd: String): LaunchSpec? {
        val t = tokenize(cmd.replace("\\\n", " ").replace("{file.basename}", "{file.stem}").replace("{file.dir}", "{rom.dir}"))
        var pkg: String? = null
        var act: String? = null
        var action: String? = null
        var data: String? = null
        var mime: String? = null
        val extras = ArrayList<Extra>()
        val flags = ArrayList<String>()
        var i = 0
        while (i < t.size) {
            val a = t[i]
            val n1 = t.getOrNull(i + 1) ?: ""
            val n2 = t.getOrNull(i + 2) ?: ""
            when (a) {
                "-n" -> {
                    pkg = n1.substringBefore('/')
                    act = n1.substringAfter('/', "").ifBlank { null }
                    i += 2
                }
                "-p" -> { if (pkg == null) pkg = n1; i += 2 }
                "-a" -> { action = n1; i += 2 }
                "-d" -> { data = n1; i += 2 }
                "-t" -> { mime = n1; i += 2 }
                "-e", "--es" -> { extras.add(Extra(n1, n2, "s")); i += 3 }
                "--ez" -> { extras.add(Extra(n1, n2, "z")); i += 3 }
                "--ei" -> { extras.add(Extra(n1, n2, "i")); i += 3 }
                "-f" -> i += 2
                "--activity-clear-top" -> { flags.add("CLEAR_TOP"); i++ }
                "--activity-clear-task" -> { flags.add("CLEAR_TASK"); i++ }
                "--activity-single-top" -> { flags.add("SINGLE_TOP"); i++ }
                "--activity-no-history" -> { flags.add("NO_HISTORY"); i++ }
                else -> i++
            }
        }
        val p = pkg ?: return null
        if (p.isBlank()) return null
        return LaunchSpec(p, act, action, data, mime, extras, flags)
    }

    fun specToCommand(s: LaunchSpec): String = buildString {
        append("am start")
        val a = s.activity
        if (a != null) append(" -n ").append(s.packageName).append('/').append(a) else append(" -p ").append(s.packageName)
        s.action?.let { append(" -a ").append(it) }
        s.data?.let { append(" -d ").append(it) }
        s.mime?.let { append(" -t ").append(it) }
        for (e in s.extras) {
            val flag = when (e.type) { "z" -> "--ez"; "i" -> "--ei"; else -> "-e" }
            append(' ').append(flag).append(' ').append(e.key).append(' ').append(e.value)
        }
        for (f in s.flags) when (f.uppercase()) {
            "CLEAR_TOP" -> append(" --activity-clear-top")
            "CLEAR_TASK" -> append(" --activity-clear-task")
            "SINGLE_TOP" -> append(" --activity-single-top")
            "NO_HISTORY" -> append(" --activity-no-history")
        }
    }
}

/**
 * Waits until a started game has the screen. [host]: is Hearth's own screen covered, and is Hearth in front.
 * If nothing opens within [quick], nothing will. Once the other app is on its way, a cold start can take several seconds, so
 * the Starting picture stays until that app covers it or Hearth is in front again (the app closed itself). There is no limit:
 * one of the two always comes, and Cauldron may ask something in a window over this picture for as long as it takes.
 *
 * Skewer's first screen is see-through and opens the game in another task. Android could give Hearth the front for a moment between
 * the two, so Hearth being in front only counts once it has lasted for [moment].
 */
internal suspend fun untilTakenOver(host: kotlinx.coroutines.flow.Flow<Pair<Boolean, Boolean>>, quick: Long = 2500, moment: Long = 300) {
    var away = kotlinx.coroutines.withTimeoutOrNull(quick) { host.first { (covered, front) -> covered || !front } } ?: return
    while (!away.first) {
        if (host.first { (covered, front) -> covered || front }.first) return
        away = kotlinx.coroutines.withTimeoutOrNull(moment) { host.first { (covered, front) -> covered || !front } } ?: return
    }
}
