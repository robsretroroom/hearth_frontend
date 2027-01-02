package app.hearth.home

import android.content.Context
import java.io.File

/**
 * What is left of a crash: one small file with the details, and nothing else. It is written in the moment Hearth crashes and read when Hearth is opened the next time, for the page "Hearth stopped".
 * Neither touches the library, the settings or a backup. Android ending Hearth, an update and "Force stop" are no crash and leave nothing.
 */
object Crash {
    private fun file(ctx: Context) = File(ctx.filesDir, "crash.txt")
    /** The page after a crash is open right now. If that fails too, the next one is drawn by Android alone. */
    @Volatile var onPage = false
    /** The keys and passwords Hearth knows right now. They are only asked for to leave them out. */
    @Volatile var secrets: () -> List<String> = { emptyList() }

    /** [plain]: the page itself crashed the last time. */
    class Note(val details: String, val plain: Boolean)

    /** From now on a crash leaves its details; what Android does with it stays as it is. */
    fun watch(app: Context) {
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { write(app, t, e) } catch (_: Throwable) { }
            before?.uncaughtException(t, e)
        }
    }

    private var wrote = false
    /** Two threads can crash at once: the first one counts. */
    @Synchronized private fun write(app: Context, t: Thread, e: Throwable) {
        if (wrote) return
        wrote = true
        val to = file(app)
        // first of all that there was a crash: the details can fail, when the memory is full
        to.writeText(if (onPage) PAGE else APP)
        to.writeText((if (onPage) PAGE else APP) + "\n" + details(t, e))
    }
    private const val APP = "app"
    private const val PAGE = "page"

    /** The crash that was not told yet, null without one. */
    fun waiting(ctx: Context): Note? {
        val f = file(ctx)
        if (!runCatching { f.exists() }.getOrDefault(false)) return null
        val text = runCatching { f.readText() }.getOrDefault("")
        return Note(text.substringAfter('\n', "").ifBlank { head() + "\nThe details could not be saved." }, text.substringBefore('\n') == PAGE)
    }

    /** The player goes on. Before Hearth starts, so that a new crash leaves a new file. */
    fun told(ctx: Context) { runCatching { file(ctx).delete() }; wrote = false; onPage = false }

    private fun head() = "Hearth " + BuildConfig.VERSION_NAME + (if (BuildConfig.QAM) " (quick menu)" else "") + "\nAndroid " + android.os.Build.VERSION.RELEASE + ", " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL

    internal fun details(t: Thread, e: Throwable): String = buildString {
        append(head()).append('\n')
        append(java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.ROOT).format(java.util.Date())).append(", thread ").append(clean(t.name)).append("\n")
        val seen = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Throwable, Boolean>())
        var now: Throwable? = e
        while (now != null && seen.size < 6 && seen.add(now)) {
            append(if (seen.size == 1) "\n" else "Caused by: ").append(now.javaClass.name)
            now.message?.let { append(": ").append(clean(it)) }
            append('\n')
            now.stackTrace.take(40).forEach { append("  at ").append(it.toString()).append('\n') }
            now = now.cause
        }
    }.take(20_000)

    private val address = Regex("(?i)\\b[a-z][a-z0-9+.-]*://\\S+|\\bwww\\.\\S+")
    /** "api.example.com" and what follows it, but no class such as java.io.File. */
    private val host = Regex("(?i)\\b(?:[a-z0-9-]+\\.)+(?:com|net|org|io|dev|app|fr|de|eu|tv|info|co|me)\\b(?!\\.[A-Za-z])(?:[:/?]\\S*)?")
    private val named = Regex("(?i)([\\w-]*(?:key|token|secret|passw|pass|auth|login|user|bearer|client_?id|devid|ssid)[\\w-]*[\"']?\\s*[:=]?\\s*)([\"'][^\"']*[\"']|(?<=[:=\\s])\\S+)")
    /** Letters and digits in one long piece, as keys are. */
    private val long = Regex("\\b(?=[A-Za-z_-]*\\d)(?=[\\d_-]*[A-Za-z])[A-Za-z0-9_-]{16,}\\b")

    /** A message without web addresses, keys and passwords: an address can hold a login. What a file held ("JSON input: …") is left out as a whole. */
    internal fun clean(text: String): String {
        var s = text.substringBefore("JSON input:")
        for (k in runCatching { secrets() }.getOrDefault(emptyList())) if (k.length > 2) s = s.replace(k, GONE)
        s = address.replace(s, GONE)
        s = host.replace(s, GONE)
        s = named.replace(s) { if (Regex("[:=]\\s*$").containsMatchIn(it.groupValues[1]) || it.groupValues[1].trimEnd().endsWith("bearer", true)) it.groupValues[1] + GONE else it.value }
        return long.replace(s, GONE).take(600)
    }
    private const val GONE = "(left out)"

    /** The look the page needs, each part on its own from the small file with the shared look. What can't be read is Dark, the default accent and A. */
    class Look(val theme: ThemeMode, val accent: Int, val swapped: Boolean, val letter: String)

    fun look(ctx: Context): Look {
        val usual = Settings()
        val p = runCatching { ThemeShare.prefs(ctx) }.getOrNull()
        val theme = runCatching { ThemeMode.entries.first { it.name == p!!.getString("theme", null) } }.getOrDefault(ThemeMode.DARK)
        val accent = runCatching { p!!.getInt("accent", usual.accent).also { require(it in app.hearth.home.ui.accentColors.indices) } }.getOrDefault(usual.accent)
        // the button and the letter on it only make sense together
        val button = runCatching { p!!.getBoolean("swapped", false) to p.getString("letter", "").orEmpty().also { require(it in listOf("", "A", "B")) } }.getOrDefault(false to "")
        return Look(theme, accent, button.first, button.second)
    }
}

/** Only so that a crash is noticed from the very beginning, in every part of Hearth. */
class HearthApp : android.app.Application() {
    override fun attachBaseContext(base: Context) { super.attachBaseContext(base); Crash.watch(this) }
}
