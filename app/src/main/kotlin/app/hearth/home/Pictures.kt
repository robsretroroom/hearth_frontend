package app.hearth.home

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The picture files of the games. The rules are in FIRELIGHT.md, "Pictures are never lost". */
object Pictures {
    val KINDS = listOf("cover", "hero", "logo", "wide")
    /** The name says game, kind and time. The game is a code of its path, so it never changes and never belongs to another one. */
    private val name = Regex("(.+)-(cover|hero|logo|wide)-(\\d+)\\.img")

    fun of(m: GameMeta?, kind: String): String? = when (kind) { "cover" -> m?.cover; "wide" -> m?.wide; "logo" -> m?.logo; else -> m?.hero }
    /** Only the path. A picture that is there is no longer a removed one, and a new one is not the player's unless the caller says so. */
    fun put(m: GameMeta, kind: String, path: String?): GameMeta {
        val n = when (kind) { "cover" -> m.copy(cover = path); "wide" -> m.copy(wide = path); "logo" -> m.copy(logo = path); else -> m.copy(hero = path) }
            .let { if (path != of(m, kind) && kind in it.own) it.copy(own = it.own - kind) else it }
        return if (path != null && kind in n.artRemoved) n.copy(artRemoved = n.artRemoved - kind) else n
    }
    /** The file is there and not empty. */
    fun there(path: String?): Boolean = path != null && File(path).length() > 0

    private fun head(f: File): ByteArray = runCatching { f.inputStream().use { i -> val b = ByteArray(16); var n = 0; while (n < 16) { val r = i.read(b, n, 16 - n); if (r < 0) break; n += r }; b.copyOf(n) } }.getOrDefault(ByteArray(0))

    /** Starts like a picture Android can show. An error page or an answer in text does not. */
    fun isPicture(f: File): Boolean {
        val b = head(f)
        if (b.size < 12) return false
        fun at(i: Int, s: String) = s.indices.all { b[i + it] == s[it].code.toByte() }
        return (b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte()) || at(1, "PNG") || at(0, "GIF8") || (at(0, "RIFF") && at(8, "WEBP")) || at(0, "BM") || at(4, "ftyp") ||
            (b[0].toInt() == 0 && b[1].toInt() == 0 && b[2].toInt() == 1 && b[3].toInt() == 0)
    }
    /** What is left of a file that was being written when the power went: nothing, or only zeros. */
    private fun broken(f: File): Boolean = f.length() == 0L || head(f).let { it.isNotEmpty() && it.all { b -> b.toInt() == 0 } }

    /** Writes a new picture so that [dest] is either whole or not there: a temporary file, flushed to the disk, checked, renamed. Throws when it fails. */
    fun receive(dest: File, write: (File) -> Unit) {
        val tmp = File(dest.path + ".tmp")
        try {
            dest.parentFile?.mkdirs()
            write(tmp)
            java.io.RandomAccessFile(tmp, "rw").use { it.fd.sync() }
            if (!isPicture(tmp)) throw NotAPicture()
            if (!tmp.renameTo(dest)) throw IOException("could not be saved")
        } finally { tmp.delete() }
    }
    fun receive(dest: File, from: InputStream) = receive(dest) { t -> t.outputStream().use { from.copyTo(it) } }
    class NotAPicture : IOException("not a picture")

    /** In short why something failed, without a web address: it can hold a login. */
    fun why(e: Throwable?): String = when {
        e == null -> "no answer"
        e is NotAPicture -> "not a picture"
        e.message?.matches(Regex("HTTP \\d+")) == true -> e.message!!
        e is IOException -> "no connection or no space"
        else -> e.javaClass.simpleName
    }

    /** One entry that points to another file now. */
    class Link(val game: String, val kind: String, val from: String?, val to: String)
    /** [lost]: noted, but the file is gone (game, kind). [broken]: the files that were there but empty; they are deleted. */
    class Found(val links: List<Link>, val lost: List<Pair<String, String>>, val broken: Set<String>)

    /** Compares what is noted with the files in [dir], without the internet. */
    fun check(d: AppData, dir: File): Found {
        val files = dir.listFiles().orEmpty()
        // left behind when Hearth was stopped while downloading
        files.filter { it.name.endsWith(".tmp") && System.currentTimeMillis() - it.lastModified() > 3_600_000L }.forEach { it.delete() }
        val broken = HashSet<String>()
        val whole = HashMap<String, File>()
        for (f in files) if (!f.name.endsWith(".tmp")) { if (broken(f)) { broken += f.name; f.delete() } else whole[f.name] = f }
        // newest first
        val spare = HashMap<String, MutableList<File>>()
        for (f in whole.values) name.matchEntire(f.name)?.let { spare.getOrPut(it.groupValues[1] + "-" + it.groupValues[2]) { ArrayList() }.add(f) }
        fun time(f: File) = name.matchEntire(f.name)?.groupValues?.get(3)?.toLongOrNull() ?: 0L
        val links = ArrayList<Link>()
        val lost = ArrayList<Pair<String, String>>()
        val known = d.games.values.flatten().mapTo(HashSet()) { it.id }
        for (id in known + d.meta.keys) {
            val m = d.meta[id]
            for (kind in KINDS) {
                val p = of(m, kind)
                if (p != null) {
                    val f = File(p)
                    if (f.parentFile == dir && f.name in whole || f.parentFile != dir && there(p)) continue
                }
                if (m != null && kind in m.artRemoved) continue
                // the same file in Hearth's own folder: a backup can come from another edition
                val to = p?.let { whole[File(it).name] } ?: spare["$id-$kind"]?.sortedByDescending { time(it) }?.firstOrNull { isPicture(it) }
                if (to != null) links += Link(id, kind, p, to.path) else if (p != null) lost += id to kind
            }
        }
        return Found(links, lost, broken)
    }
}

/** A short diary of the pictures: saved, replaced, linked again, lost, removed. For finding out why one is gone. Never holds a web address. */
class PictureLog(private val file: File) {
    private val lines = ArrayList<String>()
    private var read = false
    private fun load() { if (!read) { read = true; runCatching { lines.addAll(file.readLines().filter { it.isNotBlank() }.takeLast(MAX)) } } }

    fun add(what: String, kind: String, game: String, why: String = "") = synchronized(this) {
        runCatching {
            load()
            val text = what + " " + kind + " of " + game.replace('\n', ' ') + if (why.isBlank()) "" else " ($why)"
            // the same thing again at every start says nothing new
            if (what == "lost" && lines.lastOrNull { it.endsWith(" $kind of $game") || " $kind of $game (" in it }?.substringAfter("  ") == text) return@runCatching
            val line = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date()) + "  " + text
            lines += line
            if (lines.size > MAX * 2) { while (lines.size > MAX) lines.removeAt(0); file.writeText(lines.joinToString("\n", postfix = "\n")) }
            else file.appendText(line + "\n")
        }
        Unit
    }
    fun last(n: Int): List<String> = synchronized(this) { load(); lines.takeLast(n) }
    private companion object { const val MAX = 300 }
}
