package app.hearth.home

import android.app.Activity
import android.app.PendingIntent
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException

/** Roost, the family's lockscreen: it shows the game played last, and Hearth starts it. Everything here only reads the library, except a game that was started. */
object Roost {
    const val PACKAGE = "app.hearth.roost"
    /** SHA-256 of the key Roost is signed with. */
    const val KEY = "1ba226a2d2ddcc031c37c0dad70242ca5e18ee1cb13c9f6706a1316522666a03"

    /** Only the tests, which can't sign with Roost's key, change it. */
    internal var trusted = KEY

    fun base(ctx: Context): Uri = Uri.parse("content://" + ctx.packageName + ".roost")
    /** The address a change is announced on. */
    fun uri(ctx: Context): Uri = Uri.withAppendedPath(base(ctx), "last")

    /** Only the real Roost: its package, signed with its own key and no other. [caller] is what Android says about who asks. */
    fun allowed(ctx: Context, caller: String?): Boolean {
        if (caller != PACKAGE) return false
        val by = runCatching { ctx.packageManager.getPackageInfo(PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.apkContentsSigners }.getOrNull() ?: return false
        return by.size == 1 && hash(by[0].toByteArray()) == trusted
    }

    private fun hash(b: ByteArray) = java.security.MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    private fun visible(d: AppData, id: String?): GameEntry? = if (id == null || d.meta[id]?.hidden == true) null else d.games.values.firstNotNullOfOrNull { l -> l.find { it.id == id } }

    /** The game on the Continue card. A hidden game is not on it. */
    fun last(d: AppData): GameEntry? = visible(d, d.settings.lastGameId)

    private fun picture(path: String?): File? = path?.let { File(it) }?.takeIf { it.isFile && it.length() > 0 }
    private fun cover(d: AppData, id: String) = picture(d.meta[id]?.cover)
    private fun art(d: AppData, id: String) = picture(d.meta[id]?.hero)
    private fun name(d: AppData, g: GameEntry) = d.meta[g.id]?.titleOverride?.takeIf { it.isNotBlank() } ?: g.title
    private fun system(d: AppData, g: GameEntry) = d.systems.find { it.id == g.systemId }?.name.orEmpty()

    fun bundle(ctx: Context, d: AppData): Bundle {
        val g = last(d) ?: return Bundle.EMPTY
        // the time of the file is in the address, so a new cover has a new one
        fun address(kind: String, f: File) = base(ctx).buildUpon().appendPath(kind).appendPath(g.id).appendQueryParameter("t", f.lastModified().toString()).build().toString()
        return Bundle().apply {
            putInt("format", 1)
            putString("id", g.id)
            putString("title", name(d, g))
            putString("system", system(d, g))
            putLong("lastPlayed", d.meta[g.id]?.lastPlayed ?: 0L)
            cover(d, g.id)?.let { putString("cover", address("cover", it)) }
            art(d, g.id)?.let { putString("art", address("art", it)) }
            putStringArrayList("packages", packages(ctx, d))
            putParcelable("play", play(ctx, g))
            putBoolean("card", card(ctx, d, g))
        }
    }

    /** The file behind an address of [bundle], null when there is none or the game is hidden. */
    fun file(d: AppData, uri: Uri): File? {
        val (kind, id) = uri.pathSegments.takeIf { it.size == 2 } ?: return null
        val g = visible(d, id) ?: return null
        return when (kind) { "cover" -> cover(d, g.id); "art" -> art(d, g.id); else -> null }
    }

    /** The first versions that show Roost's card on their Starting screen. */
    private val CARD_FROM = mapOf("app.hearth.cauldron" to "0.3.0-rc23", "app.hearth.cauldron.firelight" to "0.3.0-rc23", "app.hearth.skewer" to "0.3.0-rc11")

    /**
     * Whether "play" would start this game in an app that shows Roost's card. Roost keeps its own card up until that app says so; with any other app, an older
     * version, or a start that cannot work it must not wait.
     */
    private fun card(ctx: Context, d: AppData, g: GameEntry): Boolean {
        val s = resolve(ctx, d, g) ?: return false
        if (LaunchEngine.fileGone(ctx, s.start.path, s.sys, s.start.emu, d.meta[g.id]) != null) return false
        val pkg = LaunchEngine.target(ctx, s.sys, s.start.emu, d.meta[g.id])?.takeIf { it.direct }?.pkg ?: return false
        val from = CARD_FROM[pkg] ?: return false
        val version = runCatching { ctx.packageManager.packageInfoOf(pkg).versionName }.getOrNull() ?: return false
        return !Updater.isNewer(from, version)
    }

    /** What starts a game: the emulator, the file, and the platform as it counts for this start. Null for an Android game. */
    private class Resolved(val start: GameStart.Start, val sys: SystemCfg)
    private fun resolve(ctx: Context, d: AppData, g: GameEntry): Resolved? {
        val sys = d.systems.find { it.id == g.systemId }?.takeIf { it.id != "android" } ?: return null
        val start = GameStart(d) { LaunchEngine.installedPackage(ctx, it) != null }.startOf(g)
        return Resolved(start, if (start.platform) sys else sys.copy(customLaunch = null))
    }

    /** Starts exactly this game, whatever was played since. Nobody can change it, and only Hearth can make one. */
    private fun play(ctx: Context, g: GameEntry): PendingIntent = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, RoostStartActivity::class.java).setData(Uri.fromParts("hearth-play", g.id, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** The installed apps Hearth starts games with: the emulators of the platforms and of single games, and the Android games. Nothing about hidden games. */
    fun packages(ctx: Context, d: AppData): ArrayList<String> {
        val pm = ctx.packageManager
        val there = HashMap<String, Boolean>()
        fun installed(p: String) = there.getOrPut(p) { runCatching { pm.packageInfoOf(p) }.isSuccess }
        // asked once: reading the names of all apps takes a while
        val labels by lazy { pm.activitiesFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)).map { it.loadLabel(pm).toString().lowercase() to it.activityInfo.packageName } }
        fun packageOf(e: EmulatorDef): String? = e.packages.firstOrNull(::installed) ?: labels.firstOrNull { (l, _) -> e.labels.any { it.lowercase() == l } }?.second
        val all = Catalog.all(d).associateBy { it.id }
        val out = LinkedHashSet<String>()
        val emus = LinkedHashSet<EmulatorDef>()
        for (s in d.systems) {
            val shown = d.games[s.id].orEmpty().filter { d.meta[it.id]?.hidden != true }
            if (s.id == "android") { shown.forEach { g -> g.extra?.takeIf(::installed)?.let { out += it } }; continue }
            s.customLaunch?.packageName?.takeIf { it != "{pkg}" && installed(it) }?.let { out += it }
            all[s.emulatorId]?.let { emus += it }
            for (g in shown) {
                d.meta[g.id]?.emulatorId?.let { all[it] }?.let { emus += it }
                for (by in g.built.map { it.madeBy } + g.madeBy) if (by != null) all.values.find { by in it.packages }?.let { emus += it }
            }
        }
        emus.mapNotNullTo(out, ::packageOf)
        out -= ctx.packageName
        return ArrayList(out)
    }

    /** What Roost would notice, without looking at files or apps. */
    private fun seen(d: AppData): Any? = last(d)?.let { g ->
        val m = d.meta[g.id]
        listOf(g.id, name(d, g), system(d, g), m?.lastPlayed, m?.cover, m?.hero, d.systems.map { listOf(it.emulatorId, it.customLaunch?.packageName, it.launchVariant) }, d.meta.values.mapNotNullTo(HashSet()) { it.emulatorId }, m?.emulatorId, m?.launchVariant)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var followed: java.lang.ref.WeakReference<Store>? = null

    /** Announces every change for as long as this process runs. Asked for by whoever can change the library; it starts only once. */
    @Synchronized fun follow(ctx: Context, store: Store) {
        if (followed?.get() === store) return
        followed = java.lang.ref.WeakReference(store)
        val app = ctx.applicationContext
        scope.launch { store.state.map { seen(it) }.distinctUntilChanged().drop(1).collect { app.contentResolver.notifyChange(uri(app), null) } }
    }

    /** What Hearth says after a start from Roost that did not work. Without [game] it is only a line. */
    class Help(val game: GameEntry?, val message: String, val method: String = "", val gone: Boolean = false)
    val help = MutableStateFlow<Help?>(null)

    private var started: Pair<String, Long>? = null
    /** Two presses in a row are one start. */
    @Synchronized private fun twice(id: String): Boolean {
        val now = android.os.SystemClock.elapsedRealtime()
        if (started?.let { it.first == id && now - it.second < 2000 } == true) return true
        started = id to now
        return false
    }
    internal fun failed(message: String): Boolean { again(); help.value = Help(null, message); return true }
    @Synchronized internal fun again() { started = null }

    /**
     * Starts a game the way Hearth's own Play does: same emulator, file, method and look, counted and logged the same way. No Starting picture and no sound:
     * Roost has its own. [from] is the small screen that has the right to start apps. True when Hearth has to come to the front with its help.
     */
    suspend fun start(from: Activity, store: Store, id: String): Boolean = withContext(Dispatchers.IO) {
        if (twice(id)) return@withContext false
        val d = store.state.value
        fun failed(h: Help): Boolean { again(); help.value = h; return true }
        val g = d.games.values.firstNotNullOfOrNull { l -> l.find { it.id == id } } ?: return@withContext failed(Help(null, "This game is not in your library any more"))
        if (g.systemId == "android") {
            val i = g.extra?.let { from.packageManager.getLaunchIntentForPackage(it) } ?: return@withContext failed(Help(null, GameStart.appGone(g)))
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { LaunchEngine.startQuietly(from, i, g.extra, FromRoost(null, null)) }.isFailure) return@withContext failed(Help(null, GameStart.appGone(g)))
            store.update { GameStart.played(it, g) }
            store.saveNow()
            return@withContext false
        }
        val r = resolve(from, d, g) ?: return@withContext failed(Help(null, "This game is not in your library any more"))
        val start = r.start; val cfg = r.sys
        LaunchEngine.themeVars = GameStart.themeVars(from, d.settings)
        val res = LaunchEngine.fileGone(from, start.path, cfg, start.emu, d.meta[id])
            ?: LaunchEngine.launch(from, g.copy(path = start.path), cfg, Catalog.system(cfg.catalogId ?: cfg.id), start.emu, d.meta[id], roost = FromRoost(cover(d, id), art(d, id)))
        GameStart.record(store, g, start.emu, res)
        store.saveNow()
        if (res.ok) return@withContext false
        failed(Help(g, res.says, res.method, res.gone))
        // the emulator is open, only without the game: it keeps the screen, and Hearth says it when it is back, as after its own Play
        !res.opened
    }

    internal val starting = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
}

/** The small screen behind [Roost]'s "play". Nothing is drawn on it. Not exported: only the PendingIntent Hearth gave to Roost opens it. */
class RoostStartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // asked for before the window is on the screen, so Android shows its bars at no moment (the theme says the same for the status bar)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).let {
            it.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        quiet()
        val id = intent?.data?.schemeSpecificPart
        // made again by Android: the start is under way or done
        if (savedInstanceState != null || id.isNullOrEmpty()) { finish(); quiet(); return }
        val store = Store.of(this)
        Roost.follow(this, store)
        Roost.starting.launch {
            val help = runCatching { Roost.start(this@RoostStartActivity, store, id) }.getOrElse {
                GameStart.note(store, store.state.value.games.values.firstNotNullOfOrNull { l -> l.find { g -> g.id == id } }?.title ?: id, "Could not start the game: " + (it.message ?: it.javaClass.simpleName))
                Roost.failed("The game did not start. Try it from Hearth")
            }
            if (help) runCatching { startActivity(Intent(this@RoostStartActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            finish(); quiet()
        }
    }

    @Suppress("DEPRECATION") private fun quiet() = overridePendingTransition(0, 0)
}

/**
 * Tells Roost, and only Roost, which game was played last. Read-only. Android starts it when Roost asks, Hearth does not have to be open.
 *
 * content://app.hearth.home.roost, call("last") gives a Bundle, empty when there is no game to continue:
 * format (Int, 1), id, title and system (String), lastPlayed (Long, milliseconds), cover and art (String, addresses here that open as a stream, left out
 * when there is none), packages (ArrayList<String>, the installed apps Hearth starts games with), play (PendingIntent that starts this game) and card
 * (Boolean, whether play starts it in an app that shows Roost's card).
 * A change is announced on content://app.hearth.home.roost/last. Roost depends on these names: add freely, never rename or remove one without raising the format.
 */
class RoostProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    private fun asked(): Context? = context?.takeIf { Roost.allowed(it, callingPackage) }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = asked() ?: return null
        if (method != "last") return null
        val data = Store.of(ctx).state.value
        // what Hearth asks Android here (the installed apps, the PendingIntent) it asks as itself
        val who = clearCallingIdentity()
        return try { Roost.bundle(ctx, data) } finally { restoreCallingIdentity(who) }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val ctx = asked()
        val file = if (ctx == null || mode != "r") null else Roost.file(Store.of(ctx).state.value, uri)
        return ParcelFileDescriptor.open(file ?: throw FileNotFoundException("Nothing here"), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int = 0
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0
}
