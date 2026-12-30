package app.hearth.home

import app.hearth.home.ui.firelight.HearthFolder
import android.os.Environment
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Backups are plain JSON files in the Hearth folder, under Backups (see [Suite]). Until there is one they are in Documents/Hearth, and for a few
 * versions new ones are written there as well: an older Hearth and an older Cauldron look for them there. API keys are only included when the player allows it.
 * The pictures the player chose or uploaded lie beside them as files, see [OwnPictures].
 */
object Backup {
    const val KEEP = 10
    private val PREFIX = HearthFolder.backupPrefix("hearth")
    /**
     * The settings that belong to this device and never come from a backup: where folders are and what is allowed here, how far the setup is, and what a
     * search has still to do. Every other setting is in the backup; a test fails when a new one is in neither.
     */
    val DEVICE = setOf("suiteFolder", "suiteAsked", "suiteChosen", "rootGranted", "firstRunDone", "firstRunStep", "setByHand", "artPending", "artWaiting", "keysFromBackup", "steamGridBad", "lastBackup", "ownMarked")
    /** Only in the backup when the player allows it ("Include API keys"). */
    val KEYS = setOf("steamGridKey", "gamesDbKey", "igdbId", "igdbSecret", "ssUser", "ssPass", "ssDevId", "ssDevPass")

    /** The old place, for backups and the shared file. */
    fun oldDir(): File = File(Environment.getExternalStoragePublicDirectory(HearthFolder.OLD_PARENT), HearthFolder.NAME)

    fun inDir(dir: File): List<File> = dir.listFiles { f -> f.isFile && f.name.startsWith(PREFIX) && f.extension == "json" }.orEmpty().sortedByDescending { it.name }

    /** [missing]: so many of the player's own pictures could not be copied. */
    class Written(val file: File, val missing: Int)

    /**
     * [suite] is the Hearth folder, or null when there is none at all. While its SD card is out this is not called: nothing is written anywhere else then.
     * The pictures first, so the backup never names one that is not there.
     */
    fun write(store: Store, includeKeys: Boolean, suite: File?, now: Long = System.currentTimeMillis()): Written {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
        val own = OwnPictures.save(store.state.value, suite ?: oldDir())
        store.update { OwnPictures.note(it, own.data) }
        val text = store.exportJson(includeKeys, own.data)
        val dirs = listOfNotNull(suite?.let { Suite.backups(it) }, oldDir())
        var first: File? = null
        var why: Throwable? = null
        for (d in dirs) runCatching {
            d.mkdirs()
            val f = File(d, "$PREFIX$stamp.json")
            Suite.writeSafely(f, text)
            // keep the newest ten. The one just written is always one of them, also when a wrong clock gave the others later dates
            inDir(d).filter { it != f }.drop(KEEP - 1).forEach { it.delete() }
            f
        }.onSuccess { if (first == null) first = it }.onFailure { if (why == null) why = it }
        val file = first ?: throw (why ?: java.io.IOException("No place to save it"))
        // what only a backup named that is gone now
        runCatching { OwnPictures.sweep(listOfNotNull(suite, oldDir()), suite?.let { inDir(Suite.backups(it)) }.orEmpty() + inDir(oldDir())) }
        return Written(file, own.missing)
    }

    /** "12 December 2026", from the file's name. */
    fun day(f: File): String = f.name.removePrefix(PREFIX).take(8).let { d ->
        runCatching { SimpleDateFormat("d MMMM yyyy", Locale.US).format(SimpleDateFormat("yyyyMMdd", Locale.US).apply { isLenient = false }.parse(d)!!) }.getOrDefault(f.name)
    }

    fun list(suite: File?): List<File> =
        (suite?.let { inDir(Suite.backups(it)) }.orEmpty() + inDir(oldDir())).distinctBy { it.name }.sortedByDescending { it.name }

    /**
     * Restores everything except API keys, which stay as they are on this device unless the backup has them, and what belongs to the device ([DEVICE]).
     * The player's own pictures come back first, from beside the backup or from [suites]; of all others a backup only knows where they were, so the search
     * for them is noted (artPending). During the setup the setup goes on, and the folder of the games chosen in it stays: what the backup knows about the
     * games moves over to it. Reads files, so call it off the main thread.
     * [setup]: the setup is open, for the first time or again. It goes on afterwards and keeps the folder chosen in it. Returns how many of the player's
     * pictures are not there any more.
     */
    fun restore(store: Store, file: File, covers: File, suites: List<File>, setup: Boolean = !store.state.value.settings.firstRunDone): Int {
        // a backup from before the pictures were marked: the ones it names that are still here count
        val read = store.parse(file.readText()).let { if (it.settings.ownMarked) it else OwnPictures.markOld(it) }
        val back = OwnPictures.bring(read, (listOf(OwnPictures.rootOf(file)) + suites + oldDir()).distinct().map { OwnPictures.dir(it) }, covers)
        val incoming = read.copy(meta = read.meta + back.links.groupBy { it.game }.mapValues { (id, l) -> l.fold(read.meta.getValue(id), OwnPictures::put) })
        val cur = store.state.value.settings
        // what was set by hand in this setup stays; whatever nobody touched comes from the backup
        val hand = if (setup) cur.setByHand else emptySet()
        val s = incoming.settings.let { s ->
            fun <T> own(name: String, get: (Settings) -> T): T = get(if (name in hand) cur else s)
            s.copy(
                theme = own("theme") { it.theme }, accent = own("accent") { it.accent }, qam = own("qam") { it.qam },
                nintendoLayout = own("confirm") { it.nintendoLayout }, confirmLetter = own("confirm") { it.confirmLetter },
                steamGridKey = own("steamGridKey") { it.steamGridKey }, gamesDbKey = own("gamesDbKey") { it.gamesDbKey },
                igdbId = own("igdbId") { it.igdbId }, igdbSecret = own("igdbSecret") { it.igdbSecret },
                ssUser = own("ssUser") { it.ssUser }, ssPass = own("ssPass") { it.ssPass }, ssDevId = own("ssDevId") { it.ssDevId }, ssDevPass = own("ssDevPass") { it.ssDevPass },
            )
        }
        val merged = s.copy(
            steamGridKey = s.steamGridKey.ifBlank { cur.steamGridKey },
            gamesDbKey = s.gamesDbKey.ifBlank { cur.gamesDbKey },
            igdbId = s.igdbId.ifBlank { cur.igdbId },
            igdbSecret = s.igdbSecret.ifBlank { cur.igdbSecret },
            ssUser = s.ssUser.ifBlank { cur.ssUser },
            ssPass = s.ssPass.ifBlank { cur.ssPass },
            ssDevId = s.ssDevId.ifBlank { cur.ssDevId },
            ssDevPass = s.ssDevPass.ifBlank { cur.ssDevPass },
            // where the Hearth folder is belongs to this device, not to the backup
            suiteFolder = cur.suiteFolder, suiteAsked = cur.suiteAsked, suiteChosen = cur.suiteChosen,
            // the same goes for the setup: a backup says it is done, but here it may still be running
            firstRunDone = cur.firstRunDone, firstRunStep = cur.firstRunStep, setByHand = cur.setByHand,
            ownMarked = cur.ownMarked, rootGranted = cur.rootGranted, lastBackup = cur.lastBackup,
            // a background that is not here and did not come back is none
            bgImage = back.background ?: s.bgImage?.takeIf { Pictures.there(it) },
            artPending = s.autoCover, artWaiting = emptyList(),
            steamGridBad = if (s.steamGridKey.isBlank() || s.steamGridKey == cur.steamGridKey) cur.steamGridBad else false,
            keysFromBackup = if (!setup) emptyList() else keysIn(s) - hand,
        )
        val chosen = cur.romRoot.takeIf { setup && it.isNotBlank() }
        if (chosen == null) { store.replace(incoming.copy(settings = merged)); return back.missing }
        val moved = if (s.romRoot.isBlank() || File(s.romRoot).path == File(chosen).path) incoming.copy(settings = merged)
        else Suite.follow(incoming.copy(settings = merged), listOf(File(s.romRoot)), File(chosen))
        store.replace(moved.copy(settings = moved.settings.copy(romRoot = chosen)))
        return back.missing
    }

    private fun keysIn(s: Settings): List<String> = listOf(
        "steamGridKey" to s.steamGridKey, "gamesDbKey" to s.gamesDbKey, "igdbId" to s.igdbId, "igdbSecret" to s.igdbSecret,
        "ssDevId" to s.ssDevId, "ssDevPass" to s.ssDevPass, "ssUser" to s.ssUser, "ssPass" to s.ssPass,
    ).filter { it.second.isNotBlank() }.map { it.first }

    /** Whether anything in the backup is different from the newest one there. What belongs to this device doesn't count. */
    private fun changed(store: Store, includeKeys: Boolean, suite: File?): Boolean {
        val newest = list(suite).firstOrNull() ?: return true
        fun plain(d: AppData) = store.json.encodeToJsonElement(AppData.serializer(), d).jsonObject.let { o -> o + ("settings" to JsonObject(o.getValue("settings").jsonObject - DEVICE)) }
        return runCatching { plain(store.parse(newest.readText())) != plain(store.parse(store.exportJson(includeKeys))) }.getOrDefault(true)
    }

    /**
     * The backup before an update: by the rules of the weekly one, but always due, and also with "Weekly backup" off. Null when nothing changed since the
     * newest one. Throws when it could not be saved.
     */
    fun beforeUpdate(store: Store, suite: File?, now: Long = System.currentTimeMillis()): Written? {
        val s = store.state.value.settings
        if (!changed(store, s.backupKeys, suite)) return null
        return write(store, s.backupKeys, suite, now).also { store.update { it.copy(settings = it.settings.copy(lastBackup = now)) } }
    }

    /**
     * Null: none was due, nothing changed since the newest one, or it failed. When nothing changed the date of the last one stays, so the next change is saved
     * at the next start. A last backup in the future (the clock was wrong) counts as due. [away]: the SD card with the Hearth folder is out, so it waits.
     */
    fun maybeWeekly(store: Store, suite: File?, away: Boolean = false, now: Long = System.currentTimeMillis()): Written? {
        val s = store.state.value.settings
        if (!s.weeklyBackup || !s.firstRunDone) return null
        val week = 7L * 24 * 3600 * 1000
        if (away || now - s.lastBackup in 0 until week || !changed(store, s.backupKeys, suite)) return null
        return runCatching {
            write(store, s.backupKeys, suite, now).also { store.update { it.copy(settings = it.settings.copy(lastBackup = now)) } }
        }.getOrNull()
    }
}
