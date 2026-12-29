package app.hearth.home

import android.os.Environment
import app.hearth.home.ui.firelight.HearthFolder
import java.io.File
import java.security.MessageDigest

/**
 * The one Hearth folder of the suite, as Hearth uses it: real paths. The names and suite.json are in [HearthFolder], the rules in
 * FIRELIGHT.md. Nothing here deletes a folder or touches another app's files. Everything works on files, so call it off the main thread.
 */
object Suite {
    class Storage(val volume: String, val label: String, val root: File)

    /** Internal storage and the SD cards that are in now. The tests put folders of their own here. */
    var storages: () -> List<Storage> = {
        val out = arrayListOf(Storage(HearthFolder.PRIMARY, "Internal storage", Environment.getExternalStorageDirectory()))
        runCatching {
            val cards = File("/storage").listFiles { f -> f.isDirectory && f.name != "emulated" && f.name != "self" && f.canRead() }.orEmpty().sortedBy { it.name }
            cards.forEachIndexed { i, f -> out += Storage(f.name, if (cards.size == 1) "SD card" else "SD card " + (i + 1), f) }
        }
        out
    }

    /** A Hearth folder that is there. */
    data class Place(val label: String, val dir: File) {
        /** After "on": "internal storage", "the SD card", "SD card 2". */
        val at: String get() = if (label == "Internal storage") "internal storage" else if (label == "SD card") "the SD card" else label
    }

    private fun File.under(root: File) = path.equals(root.path, true) || path.startsWith(root.path + "/", true)
    fun storageOf(path: String): Storage? = storages().firstOrNull { File(path).under(it.root) }

    /** Whether the storage of [path] is in. False for an SD card that was taken out: then nothing may be concluded from missing files. */
    fun storageThere(path: String): Boolean = storageOf(path) != null || File(path).exists()

    private fun child(dir: File, name: String): File? = File(dir, name).takeIf { it.exists() } ?: dir.listFiles()?.firstOrNull { it.name.equals(name, true) }

    fun find(): List<Place> = storages().mapNotNull { s ->
        val dir = child(s.root, HearthFolder.NAME)?.takeIf { it.isDirectory } ?: return@mapNotNull null
        if (HearthFolder.isHearthFolder(dir.name) { child(dir, it) != null }) Place(s.label, dir) else null
    }

    fun marker(dir: File): HearthFolder.Marker? = File(dir, HearthFolder.MARKER).takeIf { it.isFile }?.let { f -> runCatching { f.readText() }.getOrNull() }?.let { HearthFolder.read(it) }

    /** Where the games of this Hearth folder are: Roms, or the folder its marker names. */
    fun gamesOf(dir: File): File {
        val g = marker(dir)?.games
        if (g != null) return File(storages().firstOrNull { it.volume == g.volume }?.root ?: File("/storage/" + g.volume), g.path)
        return child(dir, HearthFolder.ROMS) ?: File(dir, HearthFolder.ROMS)
    }

    /** The Hearth folder that [roms] lies in, when it is its Roms folder. */
    fun ofGames(roms: String): File? {
        val f = File(roms)
        return f.parentFile?.takeIf { f.name.equals(HearthFolder.ROMS, true) && it.name.equals(HearthFolder.NAME, true) }
    }

    /** Creates what is missing in [dir] (never Saves, that is Cauldron's) and notes in the marker where the games are. */
    fun ensure(dir: File, roms: String) {
        if (!dir.isDirectory && !dir.mkdirs()) throw java.io.IOException("Could not create " + dir.path)
        for (n in listOf(HearthFolder.BACKUPS, HearthFolder.SHARED)) if (child(dir, n) == null) File(dir, n).mkdirs()
        val file = File(dir, HearthFolder.MARKER)
        val old = file.takeIf { it.isFile }?.let { runCatching { it.readText() }.getOrNull() }
        val now = old?.let { HearthFolder.read(it) }
        if (now != null && now.format > HearthFolder.FORMAT) return // from a newer app: used, never rewritten
        val games = when {
            roms.isBlank() -> now?.games
            ofGames(roms)?.path.equals(dir.path, true) -> null
            else -> storageOf(roms)?.let { HearthFolder.Games(it.volume, File(roms).path.drop(it.root.path.length).trim('/')) }?.takeIf { it.path.isNotBlank() } ?: now?.games
        }
        if (now != null && now.games == games) return
        writeSafely(file, HearthFolder.write(games, old))
    }

    fun writeSafely(file: File, text: String) {
        val tmp = File(file.path + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) { file.writeText(text); tmp.delete() }
    }

    fun backups(dir: File): File = child(dir, HearthFolder.BACKUPS) ?: File(dir, HearthFolder.BACKUPS)
    fun shared(dir: File): File = child(dir, HearthFolder.SHARED) ?: File(dir, HearthFolder.SHARED)

    // ---------- copying ----------

    /** Copies [from] to [to], which must not exist, and reads the copy again to compare it. True only when it is there and the same; otherwise nothing is left behind. */
    fun copyChecked(from: File, to: File, active: () -> Boolean = { true }): Boolean {
        if (to.exists()) return false
        to.parentFile?.mkdirs()
        val part = File(to.path + ".part")
        try {
            val a = MessageDigest.getInstance("SHA-1")
            val buf = ByteArray(1 shl 18)
            from.inputStream().use { i ->
                part.outputStream().use { o ->
                    while (true) { if (!active()) return false; val n = i.read(buf); if (n < 0) break; a.update(buf, 0, n); o.write(buf, 0, n) }
                    o.fd.sync()
                }
            }
            val b = MessageDigest.getInstance("SHA-1")
            part.inputStream().use { i -> while (true) { if (!active()) return false; val n = i.read(buf); if (n < 0) break; b.update(buf, 0, n) } }
            if (part.length() != from.length() || !a.digest().contentEquals(b.digest())) return false
            val time = from.lastModified()
            if (to.exists() || !part.renameTo(to)) return false
            to.setLastModified(time)
            return true
        } catch (e: java.io.IOException) {
            return false
        } finally {
            if (part.exists()) part.delete()
        }
    }

    /** Hearth's own files from another place ([backups] and [shared], Documents/Hearth holds both) into [dir]: only what is missing there, and the old ones stay. */
    fun bringOwn(dir: File, backups: File, shared: File) {
        val to = backups(dir)
        val wanted = (Backup.inDir(backups) + Backup.inDir(to)).distinctBy { it.name }.sortedByDescending { it.name }.take(Backup.KEEP)
        for (f in wanted) if (f.parentFile != to) copyChecked(f, File(to, f.name))
        // the pictures that belong to them
        val pictures = OwnPictures.dir(dir)
        OwnPictures.dir(OwnPictures.rootOf(File(backups, "x"))).listFiles { f -> f.isFile && f.extension != "part" }.orEmpty().forEach { f -> File(pictures, f.name).let { if (!it.exists()) copyChecked(f, it) } }
        val own = File(shared, HearthFolder.HEARTH_SHARED)
        val mine = File(shared(dir), HearthFolder.HEARTH_SHARED)
        if (own.isFile && !mine.exists()) copyChecked(own, mine)
    }

    class Step(val from: File, val to: File)
    /** What merging would do: [steps] are missing in the kept folder, [there] files are in it already and stay as they are in both places. */
    class Plan(val steps: List<Step>, val there: Int) { val bytes = steps.sumOf { it.from.length() } }

    /** The place of a platform's folder below [roms]: a folder another name of the platform stands for counts too ("Super Nintendo" for "snes"). */
    fun platformIn(roms: File, name: String): File {
        child(roms, name)?.let { return it }
        val def = Catalog.systems.find { d -> d.folders.any { it.equals(name, true) } }
        return def?.let { Scanner.findFolder(roms.path, it) }?.let { File(it) } ?: File(roms, name)
    }

    fun plan(from: File, to: File): Plan {
        if (!from.isDirectory || from.under(to) || to.under(from)) return Plan(emptyList(), 0)
        val steps = ArrayList<Step>()
        var there = 0
        for (top in from.listFiles().orEmpty().sortedBy { it.name.lowercase() }) {
            if (top.name.startsWith(".")) continue
            if (top.isFile) { val t = File(to, top.name); if (t.exists()) there++ else steps += Step(top, t); continue }
            val target = platformIn(to, top.name)
            top.walkTopDown().onEnter { !it.name.startsWith(".") }.filter { it.isFile && !it.name.startsWith(".") && it.extension != "part" }.sortedBy { it.path }.forEach { f ->
                val t = File(target, f.path.drop(top.path.length + 1))
                if (t.exists()) there++ else steps += Step(f, t)
            }
        }
        return Plan(steps, there)
    }

    class Done(val copied: Int, val failed: Int)

    /** Copies one by one; with [move] a file is removed from its old place once its copy is there and checked. Folders stay, also empty ones. */
    fun run(plan: Plan, move: Boolean, active: () -> Boolean = { true }, progress: (Int, Int) -> Unit = { _, _ -> }): Done {
        var ok = 0
        var bad = 0
        for ((i, s) in plan.steps.withIndex()) {
            if (!active()) break
            progress(i + 1, plan.steps.size)
            if (copyChecked(s.from, s.to, active)) { ok++; if (move && s.to.length() == s.from.length()) s.from.delete() } else if (active()) bad++
        }
        return Done(ok, bad)
    }

    // ---------- the library ----------

    /**
     * The library after the kept folder changed from one of [old] to [now]: platforms and games point there. A game's id comes from its path, so
     * what Hearth knows about it (favorite, artwork, times played) is taken over for the new one. The old entries stay, nothing is lost.
     */
    fun follow(d: AppData, old: List<File>, now: File): AppData {
        fun moved(path: String): String? {
            val root = old.firstOrNull { !it.path.equals(now.path, true) && path.startsWith(it.path + "/", true) } ?: return null
            val rest = path.drop(root.path.length + 1)
            val top = rest.substringBefore('/')
            return platformIn(now, top).path + rest.drop(top.length)
        }
        val ids = HashMap<String, String>()
        val meta = HashMap(d.meta)
        val games = d.games.mapValues { (_, l) ->
            l.map { g ->
                val p = moved(g.path)?.takeIf { File(it).exists() } ?: return@map g
                val id = Scanner.gameId(p)
                ids[g.id] = id
                d.meta[g.id]?.let { m -> if (id !in meta) meta[id] = m }
                g.copy(id = id, path = p, built = g.built.map { b -> moved(b.path)?.let { b.copy(path = it) } ?: b })
            }
        }
        return d.copy(
            systems = d.systems.map { s -> moved(s.folder)?.let { s.copy(folder = it) } ?: s },
            games = games, meta = meta,
            settings = d.settings.copy(lastGameId = d.settings.lastGameId?.let { ids[it] ?: it }),
        )
    }

    /** What stands on a card of the question which folder to keep. */
    class Info(val place: Place, val games: File, val platforms: List<String>, val count: Int, val bytes: Long)
    fun info(p: Place): Info {
        val roms = gamesOf(p.dir)
        var n = 0
        val names = ArrayList<String>()
        for (def in Catalog.systems) {
            val folder = Scanner.findFolder(roms.path, def) ?: continue
            val c = Scanner.scan(SystemCfg(id = def.id, name = def.name, folder = folder, extensions = def.exts, emulatorId = def.emulator, catalogId = def.id), true).size
            if (c > 0) { n += c; names += Catalog.shortName(SystemCfg(id = def.id, name = def.name, folder = folder, extensions = def.exts, emulatorId = def.emulator, catalogId = def.id)) }
        }
        val bytes = if (roms.isDirectory) roms.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        return Info(p, roms, names, n, bytes)
    }
}
