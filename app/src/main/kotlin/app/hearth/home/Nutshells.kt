package app.hearth.home

/**
 * Skewer and Peanuts Native write a small .nutshell file for each game they have built. It is one entry with the game's original file (.nup, .nsp or .xci), when
 * both have the same title ID: see [Scanner.scan]. The original is the older one, so its favorite, times played and artwork stay, and the entry
 * remembers the .nutshell ([GameEntry.built]). Here is what happens to what Hearth knows about the two.
 */
object Nutshells {
    /**
     * A platform was read: [found] are its games now. What was known about a .nutshell that is part of another entry now moves over to that one, and when the
     * original file is gone (or back), everything moves to the entry that is left. Each time only once: what was moved is not kept in the old place.
     */
    fun settle(d: AppData, system: String, found: List<GameEntry>, now: Long = System.currentTimeMillis()): AppData {
        val before = d.games[system].orEmpty()
        val known = before.mapTo(HashSet()) { it.id }
        val ids = found.mapTo(HashSet()) { it.id }
        val meta = HashMap(d.meta)
        val went = HashMap<String, String>()
        fun files(g: GameEntry) = g.built.map { it.path } + listOfNotNull(g.path.takeIf { g.madeBy != null })
        val gone = before.filter { it.id !in ids && files(it).isNotEmpty() }
        for (g in found) {
            val mine = files(g)
            if (mine.isEmpty()) continue
            // the .nutshell files that are part of this entry, and the entry that stood for them until now
            val others = (gone.filter { b -> files(b).any { it in mine } }.map { it.id } + mine.map { Scanner.gameId(it) }).distinct().filter { it != g.id && it !in ids }
            for (id in others) {
                val add = meta.remove(id)
                val was = id in known
                if (add == null && !was || id in went) continue
                went[id] = g.id
                val old = meta[g.id]
                // no longer hidden unless both were: one may only have been hidden because the game showed twice
                val hidden = if (old == null && g.id !in known) add?.hidden == true else old?.hidden == true && add?.hidden == true
                if (old == null && add == null) continue
                meta[g.id] = join(old ?: GameMeta(), add ?: GameMeta(), hidden, now)
            }
        }
        val last = d.settings.lastGameId
        return d.copy(
            games = d.games + (system to found), meta = meta,
            settings = if (last != null && last in went) d.settings.copy(lastGameId = went[last]) else d.settings,
        )
    }

    /** What [old] does not have comes from [add]; the times played are added up. A picture the player removed stays removed. */
    private fun join(old: GameMeta, add: GameMeta, hidden: Boolean, now: Long): GameMeta {
        var m = old.copy(
            favorite = old.favorite || add.favorite,
            favoriteAt = if (!old.favorite && add.favorite) maxOf(old.favoriteAt, add.favoriteAt) else old.favoriteAt,
            hidden = hidden, hiddenAt = if (hidden == old.hidden) old.hiddenAt else if (hidden) add.hiddenAt else now,
            emulatorId = old.emulatorId ?: add.emulatorId,
            // a launch method belongs to its emulator
            launchVariant = old.launchVariant ?: add.launchVariant.takeIf { old.emulatorId == null },
            lastPlayed = maxOf(old.lastPlayed, add.lastPlayed), plays = old.plays + add.plays,
            learned = old.learned ?: add.learned, titleOverride = old.titleOverride ?: add.titleOverride,
            released = old.released ?: add.released, genre = old.genre ?: add.genre, developer = old.developer ?: add.developer,
            publisher = old.publisher ?: add.publisher, summary = old.summary ?: add.summary, artTried = old.artTried || add.artTried,
        )
        for (k in Pictures.KINDS) {
            val p = Pictures.of(add, k)
            if (p == null || Pictures.of(old, k) != null || k in old.artRemoved) continue
            val file = java.io.File(p).name
            m = Pictures.put(m, k, p).let { n ->
                n.copy(own = add.own[k]?.let { n.own + (k to it) } ?: n.own, userPicked = n.userPicked || k in add.own, artFrom = add.artFrom[file]?.let { n.artFrom + (file to it) } ?: n.artFrom)
            }
        }
        return m.copy(artRemoved = m.artRemoved + add.artRemoved.filter { Pictures.of(m, it) == null })
    }
}
