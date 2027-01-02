package app.hearth.home

import java.io.File

data class ImportResult(val favorites: Int, val covers: Int, val commands: Int)

/** Reads other frontends' files. Nothing here runs commands. It only turns them into data. */
object Importers {
    private val imageExts = setOf("png", "jpg", "jpeg", "webp")

    /** ES-DE keeps favorites in gamelists/<system>/gamelist.xml and art in downloaded_media/<system>/covers. */
    fun esDe(dir: File, data: AppData, coversDir: File, wantFavs: Boolean, wantCovers: Boolean): Pair<AppData, ImportResult> {
        var meta = data.meta
        var favs = 0
        var covers = 0
        val byName = HashMap<String, GameEntry>()
        data.games.values.flatten().forEach { byName[File(it.path).name.lowercase()] = it }
        if (wantFavs) {
            val lists = File(dir, "gamelists").listFiles { f -> f.isDirectory }.orEmpty()
            val rx = Regex("<game>(.*?)</game>", RegexOption.DOT_MATCHES_ALL)
            for (sys in lists) {
                val xml = runCatching { File(sys, "gamelist.xml").readText() }.getOrNull() ?: continue
                for (m in rx.findAll(xml)) {
                    val body = m.groupValues[1]
                    if (!Regex("<favorite>\\s*true\\s*</favorite>").containsMatchIn(body)) continue
                    val path = Regex("<path>(.*?)</path>").find(body)?.groupValues?.get(1)?.trim() ?: continue
                    val g = byName[File(path).name.lowercase()] ?: continue
                    meta = meta + (g.id to (meta[g.id] ?: GameMeta()).copy(favorite = true))
                    favs++
                }
            }
        }
        if (wantCovers) {
            val sysDirs = File(dir, "downloaded_media").listFiles { f -> f.isDirectory }.orEmpty()
            for (sd in sysDirs) {
                val imgs = File(sd, "covers").listFiles().orEmpty()
                for (img in imgs) {
                    if (img.extension.lowercase() !in imageExts) continue
                    val g = data.games.values.flatten().firstOrNull { File(it.path).nameWithoutExtension.equals(img.nameWithoutExtension, true) } ?: continue
                    val dest = File(coversDir, g.id + "." + img.extension.lowercase())
                    runCatching { img.copyTo(dest, overwrite = true) }.onSuccess {
                        meta = meta + (g.id to (meta[g.id] ?: GameMeta()).let { it.copy(cover = dest.path, own = it.own - "cover") })
                        covers++
                    }
                }
            }
        }
        return data.copy(meta = meta) to ImportResult(favs, covers, 0)
    }

    /** A folder of images named like the games. */
    fun mediaFolder(dir: File, data: AppData, coversDir: File): Pair<AppData, ImportResult> {
        var meta = data.meta
        var covers = 0
        val games = data.games.values.flatten()
        for (img in dir.walkTopDown().maxDepth(3).filter { it.isFile && it.extension.lowercase() in imageExts }) {
            val g = games.firstOrNull {
                File(it.path).nameWithoutExtension.equals(img.nameWithoutExtension, true) || it.title.equals(img.nameWithoutExtension, true)
            } ?: continue
            val dest = File(coversDir, g.id + "." + img.extension.lowercase())
            runCatching { img.copyTo(dest, overwrite = true) }.onSuccess {
                meta = meta + (g.id to (meta[g.id] ?: GameMeta()).let { it.copy(cover = dest.path, own = it.own - "cover") })
                covers++
            }
        }
        return data.copy(meta = meta) to ImportResult(0, covers, 0)
    }

    /** Pegasus keeps one `launch:` command per collection. Each is turned into a custom launch command. */
    fun pegasus(dir: File, data: AppData): Pair<AppData, ImportResult> {
        val file = listOf("metadata.pegasus.txt", "metadata.txt").map { File(dir, it) }.firstOrNull { it.isFile }
            ?: dir.walkTopDown().maxDepth(3).firstOrNull { it.isFile && it.name.startsWith("metadata") && it.extension == "txt" }
            ?: return data to ImportResult(0, 0, 0)
        val lines = runCatching { file.readLines() }.getOrDefault(emptyList())
        var systems = data.systems
        var count = 0
        var name: String? = null
        val launch = StringBuilder()
        fun flush() {
            val n = name
            if (n != null && launch.isNotBlank()) {
                val spec = LaunchEngine.parseCommand(launch.toString().trim())
                val idx = systems.indexOfFirst { it.name.equals(n, true) || it.id.equals(n, true) }
                if (spec != null && idx >= 0) {
                    systems = systems.toMutableList().also { it[idx] = it[idx].copy(customLaunch = spec) }
                    count++
                }
            }
            launch.clear()
        }
        var inLaunch = false
        for (raw in lines) {
            val l = raw.trimEnd()
            when {
                l.startsWith("collection:") -> { flush(); name = l.substringAfter(':').trim(); inLaunch = false }
                l.startsWith("launch:") -> { launch.setLength(0); launch.append(l.substringAfter(':').trim()); inLaunch = true }
                inLaunch && (l.startsWith(" ") || l.startsWith("\t")) -> launch.append(' ').append(l.trim())
                else -> inLaunch = false
            }
        }
        flush()
        return data.copy(systems = systems) to ImportResult(0, 0, count)
    }
}
