package app.hearth.home

import app.hearth.home.ui.firelight.HearthFolder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File

/**
 * Favorites and hidden games shared with Cauldron, format v1 (agreed by both apps).
 * Hearth writes hearth-shared.json and reads cauldron-shared.json, both in the Hearth folder under Shared (see [Suite]); it never touches the other file.
 * For a few versions it also writes and reads the old place, Documents/Hearth, so a Cauldron that is not updated yet keeps working.
 * Key of a game: the path after the last folder called "Roms" (ignoring case), or the full path when there is none.
 * Times are in milliseconds. For each game the favorite and the hidden setting are merged separately, and the newer time wins.
 * Nothing is ever removed from the file: an unfavorited game stays with "fav": false and a new time. Entries Hearth cannot match
 * to a game (and fields it does not know) are kept, so the other app's data is never lost.
 */
object SharedGames {
    private const val OWN = HearthFolder.HEARTH_SHARED
    private const val OTHER = HearthFolder.CAULDRON_SHARED
    private val json = Json { ignoreUnknownKeys = true }

    /** One game's record in the file. [extra] holds every field this version does not know. */
    private class Rec(var fav: Boolean? = null, var favAt: Long = 0, var hidden: Boolean? = null, var hiddenAt: Long = 0, var extra: JsonObject = JsonObject(emptyMap()), var key: String = "")

    fun keyOf(path: String): String {
        val p = path.replace('\\', '/')
        val parts = p.split('/')
        val i = parts.indexOfLast { it.equals("Roms", true) }
        return if (i >= 0 && i < parts.size - 1) parts.drop(i + 1).joinToString("/") else p
    }

    private fun readGames(f: File): Map<String, Rec>? {
        if (!f.isFile) return null
        val root = runCatching { json.parseToJsonElement(f.readText()).jsonObject }.getOrNull() ?: return null   // half-written or broken: ignore
        if (root["format"]?.jsonPrimitive?.intOrNull != 1) return null                                          // unknown version: ignore
        val games = root["games"] as? JsonObject ?: return emptyMap()
        val out = LinkedHashMap<String, Rec>()
        for ((k, v) in games) {
            val o = v as? JsonObject ?: continue
            val known = setOf("fav", "favAt", "hidden", "hiddenAt")
            out[k.lowercase()] = Rec(
                fav = o["fav"]?.jsonPrimitive?.booleanOrNull, favAt = o["favAt"]?.jsonPrimitive?.longOrNull ?: 0,
                hidden = o["hidden"]?.jsonPrimitive?.booleanOrNull, hiddenAt = o["hiddenAt"]?.jsonPrimitive?.longOrNull ?: 0,
                extra = JsonObject(o.filterKeys { it !in known }), key = k,
            )
        }
        return out
    }

    /** Both files into one: for each game and each setting the newer time wins (a setting that is missing counts as never set). */
    private fun union(a: Map<String, Rec>?, b: Map<String, Rec>?): MutableMap<String, Rec> {
        val out = LinkedHashMap<String, Rec>()
        for (src in listOf(a, b)) for ((k, r) in src.orEmpty()) {
            val cur = out[k]
            if (cur == null) { out[k] = Rec(r.fav, r.favAt, r.hidden, r.hiddenAt, r.extra, r.key); continue }
            if (r.fav != null && (cur.fav == null || r.favAt > cur.favAt)) { cur.fav = r.fav; cur.favAt = r.favAt }
            if (r.hidden != null && (cur.hidden == null || r.hiddenAt > cur.hiddenAt)) { cur.hidden = r.hidden; cur.hiddenAt = r.hiddenAt }
            if (cur.extra.isEmpty() && r.extra.isNotEmpty()) cur.extra = r.extra
        }
        return out
    }

    /**
     * Reads the other app's file, applies what is newer to [data], and rewrites Hearth's own file. Returns the changed favorite and hidden
     * settings (game id to new meta) for the caller to store; empty when nothing changed. Safe to call often: it only writes when something differs.
     */
    fun sync(dirs: List<File>, data: AppData, now: Long = System.currentTimeMillis(), /** Only read, once: the same files of another Hearth folder. */ alsoRead: List<File> = emptyList()): Map<String, GameMeta> {
        var merged: MutableMap<String, Rec> = LinkedHashMap()
        for (d in dirs + alsoRead) for (n in listOf(OWN, OTHER)) readGames(File(d, n))?.let { merged = union(merged, it) }

        // Hearth's games that Cauldron can play: real files on platforms Cauldron supports
        val cauldronSystems = Catalog.emulators.find { it.id == "cauldron" }?.systems.orEmpty().toSet()
        val byKey = HashMap<String, Pair<GameEntry, String>>()   // lower-case key to (game, key as Hearth writes it)
        for (cfg in data.systems) {
            if ((cfg.catalogId ?: cfg.id) !in cauldronSystems) continue
            for (g in data.games[cfg.id].orEmpty()) {
                if (g.path.startsWith("app:") || g.path.startsWith("manual:") || !g.path.startsWith("/")) continue
                val k = keyOf(g.path)
                byKey[k.lowercase()] = g to k
            }
        }

        // 1. apply what is newer in the merged view to Hearth's games
        val changed = LinkedHashMap<String, GameMeta>()
        for ((lk, r) in merged) {
            val (g, _) = byKey[lk] ?: continue
            val m = data.meta[g.id] ?: GameMeta()
            var n = m
            val ownFavAt = if (!m.favorite && m.favoriteAt == 0L) -1L else m.favoriteAt
            if (r.fav != null && r.favAt > ownFavAt && (r.fav != m.favorite)) n = n.copy(favorite = r.fav!!, favoriteAt = r.favAt)
            else if (r.fav != null && r.favAt > ownFavAt) n = n.copy(favoriteAt = r.favAt)
            val ownHidAt = if (!m.hidden && m.hiddenAt == 0L) -1L else m.hiddenAt
            if (r.hidden != null && r.hiddenAt > ownHidAt && (r.hidden != m.hidden)) n = n.copy(hidden = r.hidden!!, hiddenAt = r.hiddenAt)
            else if (r.hidden != null && r.hiddenAt > ownHidAt) n = n.copy(hiddenAt = r.hiddenAt)
            if (n != m) changed[g.id] = n
        }

        // 2. Hearth's own state goes into the merged view (it is the newest or equal for games it knows)
        for ((lk, pair) in byKey) {
            val (g, k) = pair
            val m = changed[g.id] ?: data.meta[g.id] ?: GameMeta()
            val r = merged[lk]
            if (r == null && !m.favorite && !m.hidden && m.favoriteAt == 0L && m.hiddenAt == 0L) continue
            val rec = r ?: Rec(key = k).also { merged[lk] = it }
            rec.key = k
            if (m.favorite || m.favoriteAt > 0L) { rec.fav = m.favorite; rec.favAt = m.favoriteAt }
            if (m.hidden || m.hiddenAt > 0L) { rec.hidden = m.hidden; rec.hiddenAt = m.hiddenAt }
        }

        // 3. write, only when the games differ from what the file holds now
        val games = buildJsonObject {
            for ((_, r) in merged) {
                put(r.key, buildJsonObject {
                    r.fav?.let { put("fav", it); put("favAt", r.favAt) }
                    r.hidden?.let { put("hidden", it); put("hiddenAt", r.hiddenAt) }
                    for ((ek, ev) in r.extra) put(ek, ev)
                })
            }
        }
        for (dir in dirs) {
        val before = (File(dir, OWN).takeIf { it.isFile }?.let { runCatching { json.parseToJsonElement(it.readText()).jsonObject["games"] }.getOrNull() }) as? JsonObject
        if (before != games) runCatching {
            dir.mkdirs()
            val root = buildJsonObject {
                put("format", 1); put("app", "hearth"); put("writtenAt", now)
                put("romRoot", data.settings.romRoot)
                put("games", games)
            }
            Suite.writeSafely(File(dir, OWN), root.toString())
        }
        }
        return changed
    }
}
