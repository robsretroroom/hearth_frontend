package app.hearth.home

import app.hearth.home.ui.firelight.HearthFolder
import java.io.File
import java.security.MessageDigest

/**
 * The pictures the player chose or uploaded, as files beside the backups: Backups/Artwork/hearth/ in the Hearth folder, or in Documents/Hearth while there
 * is none. The search brings everything else again, but never a choice. A file is named after what is in it, so the same picture is there only once; which
 * game and which kind it belongs to is in the backup itself (GameMeta.own), under the game's code, which comes from its path.
 */
object OwnPictures {
    private val NAME = Regex("[0-9a-f]{24}\\.(jpg|png|gif|webp|img)")

    /** [root] is the Hearth folder, or Documents/Hearth. */
    fun dir(root: File): File = File(Suite.backups(root), HearthFolder.artwork("hearth").removePrefix(HearthFolder.BACKUPS + "/"))

    /** The folder a backup file lies in belongs to this one: the pictures are found from there, wherever it is. */
    fun rootOf(backup: File): File = backup.absoluteFile.parentFile!!.let { if (it.name.equals(HearthFolder.BACKUPS, true)) it.parentFile!! else it }

    private fun nameOf(f: File): String {
        val d = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(1 shl 16); while (true) { val n = i.read(b); if (n < 0) break; d.update(b, 0, n) } }
        val head = f.inputStream().use { i -> ByteArray(12).also { i.read(it) } }
        val ext = when {
            head[0] == 0xFF.toByte() -> "jpg"
            String(head, 1, 3, Charsets.ISO_8859_1) == "PNG" -> "png"
            String(head, 0, 3, Charsets.ISO_8859_1) == "GIF" -> "gif"
            String(head, 8, 4, Charsets.ISO_8859_1) == "WEBP" -> "webp"
            else -> "img"
        }
        return d.digest().joinToString("") { "%02x".format(it) }.take(24) + "." + ext
    }

    /**
     * Before 0.3.0-rc20 Hearth only noted that a game has pictures of the player's, not which. All four of such a game count then, the ones that are really
     * there; the icon of an app is Hearth's own drawing. Only once: what the search brings later is never the player's.
     */
    fun markOld(d: AppData): AppData = d.copy(
        meta = d.meta.mapValues { (_, m) ->
            if (!m.userPicked) m else m.copy(own = Pictures.KINDS.filter { k -> Pictures.of(m, k).let { Pictures.there(it) && !(k == "cover" && File(it!!).name.startsWith("app_")) } }.associateWith { "" } + m.own)
        },
        settings = d.settings.copy(ownMarked = true),
    )

    /** [data] names the files. [missing]: so many of the player's pictures could not be copied. */
    class Saved(val data: AppData, val missing: Int)

    /** Copies what is not there yet. Never throws: a picture that can't be read is counted, and the backup goes on. */
    fun save(d: AppData, root: File): Saved {
        val dir = dir(root)
        var missing = 0
        fun keep(path: String?, name: String): String {
            if (name.isNotBlank() && File(dir, name).length() > 0) return name
            val new = runCatching {
                val f = File(path!!)
                if (!Pictures.there(path) || !Pictures.isPicture(f)) return@runCatching null
                val n = nameOf(f)
                val to = File(dir, n)
                if (to.exists() && to.length() != f.length()) to.delete()
                if (to.exists() || Suite.copyChecked(f, to)) n else null
            }.getOrNull()
            if (new == null) missing++
            // a name from before stays: the file may be in the other place
            return new ?: name
        }
        val meta = d.meta.mapValues { (_, m) -> if (m.own.isEmpty()) m else m.copy(own = m.own.mapValues { (kind, name) -> keep(Pictures.of(m, kind), name) }) }
        val s = d.settings
        val bg = if (s.bgImage == null) "" else keep(s.bgImage, s.bgSaved)
        // Android's gallery leaves the folder out
        if (dir.isDirectory) runCatching { File(dir, ".nomedia").createNewFile() }
        return Saved(d.copy(meta = meta, settings = s.copy(bgSaved = bg)), missing)
    }

    /** Notes the names [saved] found in what is known now, where the picture is still the same one. */
    fun note(now: AppData, saved: AppData): AppData = now.copy(
        meta = now.meta.mapValues { (id, m) ->
            val o = saved.meta[id]
            if (o == null || m.own.isEmpty()) m else m.copy(own = m.own.mapValues { (kind, name) -> o.own[kind]?.takeIf { Pictures.of(o, kind) == Pictures.of(m, kind) } ?: name })
        },
        settings = if (now.settings.bgImage == saved.settings.bgImage) now.settings.copy(bgSaved = saved.settings.bgSaved) else now.settings,
    )

    /** Deletes the pictures none of [backups] names any more. When one of them can't be read, nothing is deleted. */
    fun sweep(roots: List<File>, backups: List<File>) {
        val files = roots.distinct().flatMap { r -> dir(r).listFiles { f -> f.isFile && NAME.matches(f.name) }.orEmpty().toList() }
        if (files.isEmpty() || backups.isEmpty()) return
        val left = files.toMutableList()
        for (b in backups) { val text = runCatching { b.readText() }.getOrNull() ?: return; left.removeAll { "\"" + it.name + "\"" in text } }
        left.forEach { it.delete() }
    }

    /** [links] are the player's pictures that were brought back, [background] the one of Hearth itself, [missing] are not in any of the folders. */
    class Back(val links: List<Pictures.Link>, val background: String?, val missing: Int)

    /** Copies the player's pictures that are gone here from [dirs] into [covers]. Those that are there stay. */
    fun bring(d: AppData, dirs: List<File>, covers: File): Back {
        val links = ArrayList<Pictures.Link>()
        var missing = 0
        var time = System.currentTimeMillis()
        fun get(name: String, dest: File): Boolean {
            val src = dirs.map { File(it, name) }.firstOrNull { it.length() > 0 } ?: return false
            return runCatching { Pictures.receive(dest) { t -> src.copyTo(t, true) } }.isSuccess
        }
        for ((id, m) in d.meta) for ((kind, name) in m.own) {
            val p = Pictures.of(m, kind)
            if (Pictures.there(p)) continue
            val dest = File(covers, "$id-$kind-${time++}.img")
            if (name.isNotBlank() && get(name, dest)) links += Pictures.Link(id, kind, p, dest.path) else missing++
        }
        val s = d.settings
        var bg: String? = null
        if (s.bgImage != null && !Pictures.there(s.bgImage)) {
            val dest = File(covers.parentFile, "background-${time}.img")
            if (s.bgSaved.isNotBlank() && get(s.bgSaved, dest)) bg = dest.path else missing++
        }
        return Back(links, bg, missing)
    }

    /** The entry [l] names points to the file that came back. It is still the player's, and still known by its source. */
    fun put(m: GameMeta, l: Pictures.Link): GameMeta {
        if (Pictures.of(m, l.kind) != l.from) return m
        val code = l.from?.let { m.artFrom[File(it).name] }
        return Pictures.put(m, l.kind, l.to).copy(own = m.own, userPicked = true, artFrom = if (code == null) m.artFrom else m.artFrom - File(l.from).name + (File(l.to).name to code))
    }
}
