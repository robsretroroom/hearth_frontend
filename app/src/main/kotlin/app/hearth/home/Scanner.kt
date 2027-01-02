package app.hearth.home

import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.security.MessageDigest

object Scanner {
    private val skipDirs = setOf("media", "images", "downloaded_media", "covers", "screenshots", "manuals", "videos", "saves", "states", "system", "bios")

    fun gameId(path: String): String =
        MessageDigest.getInstance("SHA-1").digest(path.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)

    /** "Sonic the Hedgehog 2 (USA, Europe) [!]" becomes "Sonic the Hedgehog 2". */
    fun clean(name: String): String =
        name.replace(Regex("\\s*[\\(\\[][^\\)\\]]*[\\)\\]]"), "").replace('_', ' ').trim().ifBlank { name }

    /** What is in a folder; null when it can't be read. The tests put their own answer here. */
    internal var list: (File) -> Array<File>? = { it.listFiles() }

    /** The files below [root], [depth] folders deep. What can't be read goes to [unread]. */
    internal fun files(root: File, depth: Int, unread: MutableCollection<File>?, enter: (File) -> Boolean = { true }): List<File> {
        val out = ArrayList<File>()
        fun into(dir: File, left: Int) {
            val kids = list(dir)
            if (kids == null) { unread?.add(dir); return }
            for (f in kids) when {
                f.isDirectory -> if (left > 1 && enter(f)) into(f, left - 1)
                f.isFile -> out += f
                // it was in the list a moment ago and can't be looked at now
                else -> unread?.add(f)
            }
        }
        into(root, depth)
        return out
    }

    /** The games in the folder of [sys]. [unread] gets every folder that could not be read: about the games in it this list says nothing. */
    fun scan(sys: SystemCfg, cleanNames: Boolean, unread: MutableCollection<File>? = null): List<GameEntry> {
        val root = File(sys.folder)
        if (sys.folder.isBlank()) return emptyList()
        if (!root.isDirectory) {
            // it is only gone for good when the folder above can be read and it is not in there
            if (root.parentFile?.let { list(it) }?.none { it.name == root.name } != true) unread?.add(root)
            return emptyList()
        }
        if (sys.catalogId == "pc" || sys.id == "pc") return GameNativeExport.scan(root, unread)
        // a saved system keeps its own copy of the list, so formats added later are merged in from the catalog
        val exts = (sys.extensions + (Catalog.system(sys.catalogId)?.exts ?: emptyList())).map { it.lowercase().trimStart('.') }.toSet()
        val files = files(root, 4, unread) { !it.name.startsWith(".") && it.name.lowercase() !in skipDirs }
            .filter { !it.name.startsWith(".") && it.extension.lowercase() in exts }

        val exclude = HashSet<String>()
        val discCount = HashMap<String, Int>()
        for (m3u in files.filter { it.extension.equals("m3u", true) }) {
            val discs = runCatching { m3u.readLines() }.getOrDefault(emptyList())
                .map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
            discCount[m3u.path] = discs.size.coerceAtLeast(1)
            if (sys.multiDisc) discs.forEach { exclude.add(File(m3u.parentFile, it).path) } else exclude.add(m3u.path)
        }
        val cueStems = files.filter { it.extension.equals("cue", true) }.map { it.parent.orEmpty() + "/" + it.nameWithoutExtension }.toSet()
        for (f in files) {
            val ext = f.extension.lowercase()
            if ((ext == "bin" || ext == "img") && (f.parent.orEmpty() + "/" + f.nameWithoutExtension) in cueStems) exclude.add(f.path)
        }

        // Skewer and Peanuts Native write a small .nutshell file for each game they have built. With the game's original file, or a .nutshell of another
        // app for the same game, it is one entry, and that one remembers the .nutshell files. Only the title ID counts, never the name: an update or
        // an add-on has another one. The ID of an .nsp or .xci is in its name; what is inside can't be read
        val built = HashMap<String, List<Nutshell>>()
        val shells = files.filter { it.extension.equals("nutshell", true) }
        if (shells.isNotEmpty()) {
            val originals = files.mapNotNull { f ->
                when (f.extension.lowercase()) { "nup" -> nupTitle(f); "nsp", "xci" -> titleInName(f); else -> null }?.let { it to f }
            }.groupBy({ it.first }, { it.second })
            for ((id, l) in shells.sortedBy { it.path }.groupBy { entryTitle(it) }) {
                if (id == null) continue
                val own = originals[id]
                if (own == null && l.size == 1) continue
                val mine = l.map { Nutshell(it.path, entryLines(it)?.first, it.lastModified()) }
                for (f in own ?: l.take(1)) built[f.path] = mine
                (if (own == null) l.drop(1) else l).forEach { exclude.add(it.path) }
            }
        }

        return files.filter { it.path !in exclude }.map {
            val stem = it.nameWithoutExtension
            GameEntry(
                id = gameId(it.path), systemId = sys.id,
                title = if (cleanNames) clean(stem) else stem,
                path = it.path, discs = discCount[it.path] ?: 1,
                madeBy = if (it.extension.equals("nutshell", true)) entryLines(it)?.first else null,
                built = built[it.path].orEmpty(),
            )
        }.sortedBy { it.title.lowercase() }
    }

    private val titleId = Regex("\\[([0-9A-Fa-f]{16})]")

    /** The title ID in a file's name, the last bracket of 16 hex digits. */
    private fun titleInName(f: File): Long? = titleId.findAll(f.nameWithoutExtension).lastOrNull()?.groupValues?.get(1)?.toULongOrNull(16)?.toLong()

    /** The two lines of a .nutshell file: the package of the app that wrote it, and the title ID. Null for a file that is something else. */
    private fun entryLines(f: File): Pair<String, String>? = runCatching {
        if (f.length() > 512) return@runCatching null
        val lines = f.readLines().map { it.trim() }
        if (lines.size < 2 || !lines[0].startsWith("Peanuts Native ")) null else lines[0].removePrefix("Peanuts Native ").trim() to lines[1]
    }.getOrNull()

    /** The title ID of a .nutshell file: in its name, or in its second line when the file was renamed. */
    private fun entryTitle(f: File): Long? = titleInName(f) ?: entryLines(f)?.second?.takeIf { it.length == 16 }?.toULongOrNull(16)?.toLong()

    /**
     * The title ID of a .nup, from the list of packages at its start; from its name when the file can't be read. An update's ID is the
     * game's plus 0x800. A collection holds several games: the first one is the file's own, the others keep their .nutshell files.
     */
    private fun nupTitle(f: File): Long? = (runCatching {
        java.io.RandomAccessFile(f, "r").use { r ->
            fun read(at: Long, n: Int) = java.nio.ByteBuffer.wrap(ByteArray(n).also { r.seek(at); r.readFully(it) }).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            val top = read(0, 0x80)
            if (top.get(0) != 'N'.code.toByte() || top.get(1) != 'U'.code.toByte() || top.get(2) != 'P'.code.toByte()) return@use null
            val count = top.getInt(0x48).coerceIn(0, 4096)
            val list = read((top.getShort(4).toInt() and 0xFFFF).toLong() + 0x30, count * 0x40)
            (0 until count).filter { list.get(it * 0x40 + 0x18).toInt() in 0..1 }.map { list.getLong(it * 0x40) }.minOrNull()
        }
    }.getOrNull() ?: titleInName(f))?.let { it and 0x800L.inv() }

    /** A plain-text account of what the scan sees, for when games do not show up. */
    fun report(sys: SystemCfg): String {
        val root = File(sys.folder)
        val def = Catalog.system(sys.catalogId)
        val exts = (sys.extensions + (def?.exts ?: emptyList())).map { it.lowercase().trimStart('.') }.toSet()
        val sb = StringBuilder()
        sb.append("Folder: ").append(sys.folder.ifBlank { "not set" }).append('\n')
        if (sys.folder.isBlank() || !root.exists()) return sb.append("The folder does not exist from Hearth's point of view. Check that Hearth has access to all files and choose the folder again.").toString()
        if (!root.isDirectory) return sb.append("That path is not a folder.").toString()
        val top = root.listFiles()
        sb.append("Readable: ").append(if (top != null) "yes, " + top.size + " items at the top level" else "no (Hearth is not allowed to list it)").append('\n')
        sb.append("Looking for: ").append(exts.sorted().joinToString(", ")).append('\n')
        var dirs = 0; var skipped = 0; var files = 0; var matched = 0
        val seen = HashMap<String, Int>()
        val samples = ArrayList<String>()
        root.walkTopDown().maxDepth(4)
            .onEnter {
                if (it == root) true
                else if (it.name.startsWith(".") || it.name.lowercase() in skipDirs) { skipped++; false }
                else { dirs++; true }
            }
            .forEach {
                if (it.isFile) {
                    files++
                    val e = it.extension.lowercase()
                    seen[e] = (seen[e] ?: 0) + 1
                    if (e in exts) { matched++; if (samples.size < 3) samples.add(it.relativeTo(root).path) }
                }
            }
        sb.append("Subfolders scanned: ").append(dirs).append(", skipped: ").append(skipped).append('\n')
        sb.append("Files seen: ").append(files).append(", matching: ").append(matched).append('\n')
        if (seen.isNotEmpty()) sb.append("File types seen: ").append(seen.entries.sortedByDescending { it.value }.take(8).joinToString(", ") { (if (it.key.isEmpty()) "(none)" else it.key) + " x" + it.value }).append('\n')
        if (samples.isNotEmpty()) sb.append("For example: ").append(samples.joinToString("; ")).append('\n')
        return sb.toString().trim()
    }

    /** Turns a folder chosen in the system picker into a real path. Works for internal storage and SD cards. */
    fun treeUriToPath(uri: Uri): String? {
        val id = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull() ?: return null
        val vol = id.substringBefore(':')
        val rel = id.substringAfter(':', "")
        val base = if (vol == "primary") "/storage/emulated/0" else "/storage/$vol"
        return if (rel.isEmpty()) base else "$base/$rel"
    }

    /** Looks for a system's folder under the ROM root. */
    fun findFolder(root: String, def: SystemDef): String? {
        val r = File(root)
        if (root.isBlank() || !r.isDirectory) return null
        val kids = r.listFiles { f -> f.isDirectory }.orEmpty()
        for (name in def.folders) kids.firstOrNull { it.name.equals(name, true) }?.let { return it.path }
        return null
    }
}
