package app.hearth.home

import java.io.File

/**
 * Reads the marker files that GameNative's frontend export writes: one small file per installed game,
 * named "<Game title>.<store>" (for example "Half-Life 2.steam"; custom games end in ".pcgame"), one folder per store.
 * Only the name pattern and the "file holds the game id" part are documented, so the reader is forgiving.
 * Exporting again after an install or uninstall and scanning again keeps the list in step.
 */
object GameNativeExport {
    private val sources = mapOf(
        "steam" to "STEAM", "epic" to "EPIC", "gog" to "GOG", "amazon" to "AMAZON", "custom" to "CUSTOM_GAME",
        // GameNative writes custom games as "<title>.pcgame"
        "pcgame" to "CUSTOM_GAME",
    )

    fun scan(root: File, unread: MutableCollection<File>? = null): List<GameEntry> {
        val out = ArrayList<GameEntry>()
        for (f in Scanner.files(root, 3, unread).filter { !it.name.startsWith(".") }) {
            val src = sources[f.extension.lowercase()] ?: continue
            val id = parseId(runCatching { f.useLines { it.take(40).joinToString("\n") } }.getOrDefault(""))
            out.add(GameEntry(Scanner.gameId(f.path), "pc", f.nameWithoutExtension, f.path, 1, "$src|$id"))
        }
        return out.sortedBy { it.title.lowercase() }
    }

    /** Finds the game id in the file text. Accepts a bare id, "app_id=123", "STEAM_123" or a link ending in the id. */
    fun parseId(text: String): String {
        val t = text.trim()
        if (t.isEmpty()) return ""
        val keyed = Regex("(?i)\\b(?:app_?id|game_?id|id)\\b\\s*[=:]\\s*[\"']?([A-Za-z0-9_.-]+)").find(t)?.groupValues?.get(1)
        var c = keyed ?: t.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return ""
        if (c.contains("://")) c = c.trimEnd('/').substringAfterLast('/').substringBefore('?')
        Regex("^[A-Za-z]+_(\\d+)$").find(c)?.let { return it.groupValues[1] }
        return c.substringBefore(' ')
    }
}
