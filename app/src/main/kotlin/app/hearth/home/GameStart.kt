package app.hearth.home

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.io.File

/**
 * Which app starts a game, with which file. The same for Hearth's own Play and for a start from Roost, so it needs only the library and [there]: whether an
 * emulator is installed.
 */
class GameStart(private val d: AppData, private val there: (EmulatorDef) -> Boolean) {
    /** What starts a game: the emulator, the file it gets, and whether the platform's own launch command counts ([platform]). */
    class Start(val emu: EmulatorDef?, val path: String, val platform: Boolean)

    private val all by lazy { Catalog.all(d) }
    private fun usual(g: GameEntry) = d.systems.find { it.id == g.systemId }?.emulatorId

    /** The .nutshell files of a game: those its entry stands for, or itself. */
    private fun shellsOf(g: GameEntry): List<Nutshell> = g.built.ifEmpty { if (g.madeBy != null) listOf(Nutshell(g.path, g.madeBy)) else emptyList() }

    /**
     * The app that has the game built, and its file. Of two such apps the platform's emulator counts if it is one of them, else the newer file. An app
     * that is not installed only counts when there is no original file to start instead.
     */
    private fun builtBy(g: GameEntry, file: (Nutshell) -> Boolean = { true }): Pair<EmulatorDef, Nutshell>? {
        val shells = shellsOf(g).filter(file)
        if (shells.isEmpty()) return null
        val known = shells.mapNotNull { s -> all.find { s.madeBy != null && s.madeBy in it.packages }?.let { it to s } }
        val usable = known.filter { there(it.first) }.ifEmpty { if (g.madeBy != null) known else emptyList() }
        val usual = usual(g)
        return usable.filter { it.first.id == usual }.ifEmpty { usable }.maxByOrNull { it.second.time }
    }

    fun makerOf(g: GameEntry): EmulatorDef? = builtBy(g)?.first

    /** The emulator picked for this game, else the app that made its file, else the platform's. */
    fun emulatorFor(g: GameEntry): EmulatorDef? {
        val sys = d.systems.find { it.id == g.systemId } ?: return null
        val id = d.meta[g.id]?.emulatorId ?: makerOf(g)?.id ?: sys.emulatorId
        return all.find { it.id == id }
    }

    /** Looks at the files, so only for a start. A game without a .nutshell starts as always. */
    fun startOf(g: GameEntry): Start {
        val shells = shellsOf(g)
        if (shells.isEmpty()) return Start(emulatorFor(g), g.path, true)
        fun file(s: Nutshell) = File(s.path).isFile
        if (d.meta[g.id]?.emulatorId != null) {
            val emu = emulatorFor(g)
            return Start(emu, shells.filter { it.madeBy in emu?.packages.orEmpty() && file(it) }.maxByOrNull { it.time }?.path ?: g.path, false)
        }
        builtBy(g, ::file)?.let { (e, s) -> return Start(e, s.path, false) }
        val usual = usual(g)
        return Start(all.find { it.id == usual }, g.path, true)
    }

    companion object {
        /** Hearth's look right now, as text, for the apps that continue its Starting screen. */
        fun themeVars(ctx: Context, s: Settings): Map<String, String> {
            val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            val pal = app.hearth.home.ui.palette(s.theme, s.accent, night)
            fun hex(c: Color) = String.format("#%08X", c.toArgb())
            return mapOf(
                "hearth.bg" to hex(pal.bg), "hearth.text" to hex(pal.text), "hearth.sub" to hex(pal.sub),
                "hearth.accent" to hex(pal.accent), "hearth.dark" to pal.dark.toString(),
                // what the kit makes its colours from: "light", "dark" or "amoled" (System is one of the first two by now), and the accent for firePal()
                "hearth.mode" to (if (s.theme == ThemeMode.SYSTEM) (if (pal.dark) ThemeMode.DARK else ThemeMode.LIGHT) else s.theme).name.lowercase(),
                "hearth.accentBase" to hex(app.hearth.home.ui.accentFor(if (pal.dark) ThemeMode.DARK else ThemeMode.LIGHT, app.hearth.home.ui.accentColors[s.accent.coerceIn(0, app.hearth.home.ui.accentColors.lastIndex)])),
                "hearth.volume" to (if (s.uiSounds) s.uiVolume.coerceIn(0, 100) else 0).toString(),
            )
        }

        /** The library after a game that really started: once more played, just now, and the one to continue. */
        fun played(d: AppData, g: GameEntry): AppData {
            val m = d.meta[g.id] ?: GameMeta()
            return d.copy(
                meta = d.meta + (g.id to m.copy(lastPlayed = System.currentTimeMillis(), plays = m.plays + 1)),
                settings = d.settings.copy(lastGameId = g.id, lastSystemId = g.systemId),
            )
        }

        /** Writes a start into the launch log. Only a game that really started counts as played. */
        fun record(store: Store, g: GameEntry, emu: EmulatorDef?, res: LaunchResult) = store.update { cur ->
            val entry = LogEntry(System.currentTimeMillis(), g.title, emu?.name ?: "none", res.ok, res.message, res.command, res.method)
            (if (res.ok) played(cur, g) else cur).copy(log = (cur.log + entry).takeLast(60))
        }

        /** Something around a start that went wrong, for the launch log: [message] word for word. */
        fun note(store: Store, game: String, message: String) = store.update { it.copy(log = (it.log + LogEntry(System.currentTimeMillis(), game, "none", false, message, "")).takeLast(60)) }

        fun appGone(g: GameEntry) = g.title + " is not installed any more"
    }
}
