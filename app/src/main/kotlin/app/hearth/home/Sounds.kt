package app.hearth.home

import android.content.Context
import android.os.Handler
import android.os.Looper
import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.FireSounds
import java.io.File

/**
 * When Hearth plays which of the Firelight sounds; the kit's FireSounds makes and plays them (FIRELIGHT.md, "Sounds"). One press gives one
 * sound: while it is dealt with ([tap]) everything asked for is collected, and only what says most is played. A menu entry that starts a game sounds like
 * a start, not like a menu closing. The focus that jumps along when a dialog, a menu or another page appears stays silent.
 */
object Sounds {
    private val main = Handler(Looper.getMainLooper())
    private var asked: ArrayList<Ask>? = null
    private var quietUntil = 0L
    private var lastEdge = 0L
    private val hint = Runnable { play(FireSound.Select) }

    /** Goes up with everything that was answered, also what stayed silent: a press after which it is the same led nowhere. */
    var count = 0
        private set
    /** A text is being typed in a dialog: there the arrows move the cursor. */
    var typing = false
    /** Only for the tests: what is played. */
    var heard: ((FireSound) -> Unit)? = null

    fun init(context: Context) {
        FireSounds.init(context)
        // the files of the sounds from before Firelight
        val old = listOf("sounds", "sounds2").map { File(context.cacheDir, it) }
        Thread { old.forEach { runCatching { it.deleteRecursively() } } }.start()
    }

    /** What was asked for. The kit has one sound for several things, but how much they say differs: [weight] keeps that apart. */
    private class Ask(val sound: FireSound, val weight: Int, /** Makes no sound itself, see [later]. */ val later: Boolean = false)

    // What says most wins. Of two that say the same much, the one asked for last.
    private const val CLOSED = 2
    private const val OPENED = 4
    private const val SWITCHED = 5
    private const val FAILED = 6
    private fun weight(s: FireSound): Int = when (s) {
        FireSound.Move, FireSound.Edge -> 0
        FireSound.Select, FireSound.Back -> 1
        FireSound.Notify -> 3
        FireSound.Tab -> 5
        else -> 6
    }

    /** A menu, the quick menu or a dialog opens. */
    fun opened(quiet: Long = 250) = play(Ask(FireSound.Select, OPENED), quiet)
    /** It closes again. */
    fun closed(quiet: Long = 250) = play(Ask(FireSound.Back, CLOSED), quiet)
    /** The press being dealt with leads back, also when it is A or a finger. Closing says the rest, so outside a press this does nothing. */
    fun down() { if (asked != null) play(FireSound.Back) }
    /** A switch, on or off. */
    fun switched() = play(Ask(FireSound.Select, SWITCHED), 250)
    /** The press being dealt with gets its sound when it is known what comes of it, so until then it has none. When that is known at once, its sound counts. */
    fun later() { if (asked != null) play(Ask(FireSound.Select, FAILED, later = true), 0) }
    /** The chime: something was found, is finished or did not work. In a press it takes the place of the press's own sound. Two at the same moment are one. */
    fun news() {
        val now = System.currentTimeMillis()
        if (asked == null && now - lastNews < 300) { count++; return }
        lastNews = now
        play(Ask(FireSound.Notify, FAILED), 0)
    }
    private var lastNews = 0L
    /** A press is being dealt with right now. */
    val pressed: Boolean get() = asked != null

    /** [quiet]: how long the focus stays silent afterwards, in ms. */
    fun play(s: FireSound, quiet: Long = if (weight(s) == 1 || weight(s) == 5 || s == FireSound.Favorite) 250 else 0) = play(Ask(s, weight(s)), quiet)

    private fun play(a: Ask, quiet: Long) {
        if (Looper.myLooper() != Looper.getMainLooper()) { main.post { play(a, quiet) }; return }
        count++
        val now = System.currentTimeMillis()
        quietUntil = maxOf(quietUntil, now + quiet)
        val list = asked
        if (list != null) { list += a; return }
        if (a.later) { main.removeCallbacks(hint); return }
        if (a.weight > 0) main.removeCallbacks(hint)
        // held at the end of a list or a bar it does not go on and on
        if (a.sound == FireSound.Edge) { val again = now - lastEdge < 200; lastEdge = now; if (again) return }
        heard?.invoke(a.sound)
        FireSounds.play(a.sound)
    }

    /** Runs what a press does and plays one sound for all of it: what it asked for itself, else [or]. */
    fun <T> tap(or: FireSound?, act: () -> T): T {
        val outer = asked
        val mine = ArrayList<Ask>()
        asked = mine
        try { return act() } finally {
            asked = outer
            var best: Ask? = null
            for (a in mine) if (best == null || a.weight >= best.weight) best = a
            // A goes up, also when it closes a window (Save, an entry that opens a page). Down only for what cancels or removes, and that asks for Back itself
            if (or == FireSound.Select && best?.weight == CLOSED) best = mine.lastOrNull { it.weight == 1 } ?: Ask(FireSound.Select, 1)
            // each of them has already said how long the focus stays silent
            val own = best?.takeIf { it.weight > 0 }
            if (own != null) play(own, 0) else if (or != null) play(or) else best?.let { play(it, 0) }
        }
    }

    /** An item got the focus. [then] may be more than that (another tab opens) and then sounds like it. */
    fun focus(then: (() -> Unit)?) {
        count++
        if (asked != null) { then?.invoke(); return }
        val silent = System.currentTimeMillis() < quietUntil
        val until = quietUntil
        val mine = ArrayList<Ask>()
        asked = mine
        try { then?.invoke() } finally { asked = null }
        // moving on may follow at once, so this leaves no silence behind
        quietUntil = until
        if (!silent) play(mine.maxByOrNull { it.weight } ?: Ask(FireSound.Move, 0), 0)
    }

    /** One step of a value or of a row that is a single item: [moved] false at its end. */
    fun step(moved: Boolean) = play(if (moved) FireSound.Move else FireSound.Edge)

    /** A finger on a button hint: what the button does has its own sound, nearly always. When nothing comes, this. */
    fun hintTapped() { main.removeCallbacks(hint); main.postDelayed(hint, 80) }

    /** The hint "A" had nothing to press: it stays silent. */
    fun hintEmpty() { main.removeCallbacks(hint) }

    /** The focus is about to move by itself, not by a press: that has no sound. */
    fun hush(ms: Long = 150) { quietUntil = maxOf(quietUntil, System.currentTimeMillis() + ms) }

    /** A press did something that has no sound (a text scrolled). */
    fun silent() { count++ }
}
