package app.hearth.home

import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

/** Pictures are never lost (FIRELIGHT.md): stopped while writing, broken files, lost entries, no internet, two searches at once, removed ones. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PicturesTest {
    @get:org.junit.Rule(order = -1) val quickClock = QuickClock()
    @get:org.junit.Rule(order = -2) val freshFrames = FreshFrames()
    @get:Rule val tmp = TemporaryFolder()
    private val context get() = org.robolectric.RuntimeEnvironment.getApplication()
    private val covers get() = File(context.filesDir, "covers").apply { mkdirs() }
    private val dataFile get() = File(context.filesDir, "appdata.json")
    private val before = Suite.storages
    private val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) + ByteArray(40) { 7 }
    private lateinit var roms: File
    private lateinit var id: String
    /** The web addresses that were asked. */
    private val asked = java.util.Collections.synchronizedList(ArrayList<String>())

    @Before fun setUp() {
        val inner = tmp.newFolder("inner")
        Suite.storages = { listOf(Suite.Storage("primary", "Internal storage", inner)) }
        roms = File(inner, "Hearth/Roms")
        File(roms, "snes/one.sfc").apply { parentFile!!.mkdirs(); writeText("x") }
        id = Scanner.gameId(File(roms, "snes/one.sfc").path)
        Net.testOnline = true
        Net.testAnswer = { asked += it; throw IOException("offline") }
    }
    @After fun tearDown() { Suite.storages = before; Net.testAnswer = null; Net.testOnline = null }

    private fun picture(kind: String, time: Int, bytes: ByteArray = png, game: String = id) = File(covers, "$game-$kind-$time.img").apply { writeBytes(bytes) }
    private fun library(m: GameMeta?, auto: Boolean = false) = AppData(
        settings = Settings(romRoot = roms.path, firstRunDone = true, tourDone = true, ratioMigrated = true, animations = false, uiSounds = false, autoUpdate = false, autoCover = auto, weeklyBackup = false, steamGridKey = "key"),
        systems = listOf(SystemCfg("snes", "SNES", roms.path + "/snes", listOf("sfc"), "x", catalogId = "snes")),
        games = mapOf("snes" to listOf(GameEntry(id, "snes", "one", File(roms, "snes/one.sfc").path))),
        meta = if (m == null) emptyMap() else mapOf(id to m),
    )
    private val json = kotlinx.serialization.json.Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private fun text(d: AppData) = json.encodeToString(AppData.serializer(), d)
    private fun saved() = json.decodeFromString(AppData.serializer(), dataFile.readText())
    private fun wait(what: String, seconds: Long = 0, done: () -> Boolean) {
        repeat(500) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(if (seconds > 0) java.time.Duration.ofSeconds(seconds) else java.time.Duration.ofMillis(20))
            if (done()) return
            Thread.sleep(10)
        }
        throw AssertionError("still waiting for $what")
    }
    private fun pass(ms: Long = 1500) { var t = 0L; wait("time to pass") { t += 20; t >= ms } }
    private fun hearth(d: AppData): AppViewModel {
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("storage")
        dataFile.writeText(text(d))
        org.robolectric.Shadows.shadowOf(context.getSystemService(android.app.AppOpsManager::class.java))
            .setMode("android:manage_external_storage", android.os.Process.myUid(), context.packageName, android.app.AppOpsManager.MODE_ALLOWED)
        Store.forget()
        val vm = AppViewModel(context)
        wait("the start") { vm.data.value.settings.suiteFolder.isNotBlank() }
        pass(600)
        return vm
    }
    /** SteamGridDB with one picture of every kind. */
    private fun source(url: String): ByteArray {
        asked += url
        return when {
            url.endsWith(".png") -> png
            "autocomplete" in url -> """{"data":[{"id":7}]}""".toByteArray()
            "/heroes/" in url -> """{"data":[{"url":"https://x.test/hero.png","score":1}]}""".toByteArray()
            "/logos/" in url -> """{"data":[{"url":"https://x.test/logo.png","score":1}]}""".toByteArray()
            "/grids/" in url -> """{"data":[{"url":"https://x.test/grid.png","score":1}]}""".toByteArray()
            else -> throw IOException("HTTP 404")
        }
    }
    private fun AppViewModel.meta() = data.value.meta[id]
    private val game get() = library(null).games["snes"]!!.first()

    // ---- the library file

    @Test fun brokenLibraryFileUsesTheCopy() {
        File(dataFile.path + ".last").writeText(text(library(GameMeta(plays = 7))))
        for (bad in listOf("", "{\"settings\":{\"rom", "\u0000\u0000\u0000")) {
            dataFile.writeText(bad)
            val s = Store(context)
            assertEquals("not an empty library: '$bad'", 7, s.state.value.meta[id]?.plays)
            assertTrue(s.trouble.isNotBlank())
        }
        assertTrue("the broken one is kept", File(dataFile.path + ".broken").exists())
    }

    @Test fun stoppedWhileSaving() {
        // killed while the new file was being written: the old one counts
        dataFile.writeText(text(library(GameMeta(plays = 3))))
        File(dataFile.path + ".tmp").writeText("{\"sett")
        assertEquals(3, Store(context).state.value.meta[id]?.plays)
        // killed between the two renames: the new file is whole, only its name is not
        dataFile.renameTo(File(dataFile.path + ".last"))
        File(dataFile.path + ".tmp").writeText(text(library(GameMeta(plays = 4))))
        assertEquals(4, Store(context).state.value.meta[id]?.plays)
    }

    @Test fun manySavesAtOnceKeepTheLast() {
        dataFile.writeText(text(library(GameMeta())))
        val s = Store(context)
        val threads = (1..8).map { n -> Thread { repeat(10) { s.update { d -> d.copy(meta = d.meta + ("$n-$it" to GameMeta(plays = 1))) }; assertTrue(s.saveNow()) } }.apply { start() } }
        threads.forEach { it.join() }
        assertEquals(81, saved().meta.size)
        assertFalse(File(dataFile.path + ".tmp").exists())
    }

    // ---- what is noted and what is there

    @Test fun lostEntriesAreLinkedAgain() {
        picture("wide", 100); val wide = picture("wide", 200); val hero = picture("hero", 150)
        picture("logo", 100); picture("hero", 100, game = "another")
        val r = Pictures.check(library(GameMeta(hero = File(covers, "$id-hero-1.img").path, artRemoved = setOf("logo"))), covers)
        assertEquals("the newest one, and never one that was removed or belongs to another game",
            setOf("wide" to wide.path, "hero" to hero.path), r.links.map { it.kind to it.to }.toSet())
        assertTrue(r.lost.isEmpty())
    }

    @Test fun emptyFilesAreNoPictures() {
        val a = picture("hero", 1, ByteArray(0)); val b = picture("wide", 1, ByteArray(500)); val c = picture("cover", 1)
        val r = Pictures.check(library(GameMeta(hero = a.path, wide = b.path, cover = c.path)), covers)
        assertEquals(listOf(id to "hero", id to "wide"), r.lost)
        assertFalse(a.exists() || b.exists()); assertTrue(c.exists())
    }

    @Test fun startLinksWithoutInternet() {
        Net.testOnline = false
        val hero = picture("hero", 100); val cover = picture("cover", 90)
        val vm = hearth(library(GameMeta(cover = cover.path, plays = 2)))
        wait("the link") { vm.meta()?.hero == hero.path }
        assertEquals(cover.path, vm.meta()?.cover); assertEquals(2, vm.meta()?.plays)
        assertTrue(asked.isEmpty())
        assertTrue(vm.pictureLog.last(9).toString(), vm.pictureLog.last(9).any { "linked again hero of one" in it })
    }

    // ---- fetching again

    @Test fun whatIsGoneComesBackOnceThereIsInternet() {
        Net.testOnline = false
        Net.testAnswer = ::source
        val cover = picture("cover", 1)
        val vm = hearth(library(GameMeta(cover = cover.path, hero = File(covers, "$id-hero-1.img").path, wide = File(covers, "$id-wide-1.img").path, logo = null), auto = true))
        pass()
        assertTrue("it waits", asked.isEmpty())
        Net.testOnline = true
        wait("the pictures", 2) { Pictures.there(vm.meta()?.hero) && Pictures.there(vm.meta()?.wide) }
        assertEquals("what was there stays", cover.path, vm.meta()?.cover)
        assertTrue(cover.exists())
        assertTrue("no address in the log", vm.pictureLog.last(50).none { "http" in it })
    }

    @Test fun switchedOffFetchesNothing() {
        Net.testAnswer = ::source
        hearth(library(GameMeta(hero = File(covers, "$id-hero-1.img").path)))
        pass()
        assertTrue(asked.toString(), asked.isEmpty())
    }

    @Test fun noAnswerIsNotNothing() {
        val gone = File(covers, "$id-hero-1.img").path
        val vm = hearth(library(GameMeta(cover = picture("cover", 1).path, hero = gone), auto = true))
        wait("the first try", 2) { asked.isNotEmpty() }
        assertEquals("the entry stays, so it is looked for again", gone, vm.meta()?.hero)
        assertFalse(vm.meta()!!.artTried)
        Net.testAnswer = ::source
        wait("the next try", 5) { Pictures.there(vm.meta()?.hero) }
    }

    @Test fun nothingFoundIsAnAnswer() {
        Net.testAnswer = { asked += it; """{"data":[]}""".toByteArray() }
        val vm = hearth(library(GameMeta(cover = picture("cover", 1).path, hero = File(covers, "$id-hero-1.img").path), auto = true))
        wait("the answer", 2) { vm.meta()?.hero == null }
    }

    // ---- replacing and removing

    @Test fun oldFileGoesOnlyAfterTheNewOneIsSaved() {
        val old = picture("hero", 1); val new = picture("hero", 2)
        val vm = hearth(library(GameMeta(hero = old.path)))
        vm.useArt(game, "hero", new.path)
        assertTrue("still there: nothing is saved yet", old.exists())
        wait("the old file to go") { !old.exists() }
        assertEquals(new.path, saved().meta[id]?.hero)
    }

    @Test fun errorPageIsNoPicture() {
        val old = picture("hero", 1)
        Net.testAnswer = { if (it.endsWith(".png")) "<html>sorry, try later</html>".toByteArray() else source(it) }
        val vm = hearth(library(GameMeta(hero = old.path)))
        var done = false
        kotlinx.coroutines.MainScope().launchIt { vm.fetchArt(game); done = true }
        wait("the search") { done }
        assertEquals(old.path, vm.meta()?.hero); assertTrue(old.exists())
        assertEquals("nothing half is left", listOf(old.name), covers.list()!!.toList())
    }

    @Test fun twoSearchesAtOnce() {
        Net.testAnswer = { Thread.sleep(20); source(it) }
        val vm = hearth(library(GameMeta(cover = picture("cover", 1).path)))
        var done = 0
        val scope = kotlinx.coroutines.MainScope()
        repeat(3) { scope.launchIt { vm.fetchArt(game, onlyMissing = true); done++ } }
        vm.ensureArt(game)
        wait("all of them") { done == 3 }
        assertEquals("one download is enough", 1, asked.count { it.endsWith("hero.png") })
        for (k in listOf("hero", "logo", "wide")) assertTrue(k, Pictures.there(Pictures.of(vm.meta(), k)))
    }

    @Test fun chosenWhileSearchingStays() {
        val mine = picture("hero", 5)
        Net.testAnswer = { Thread.sleep(150); source(it) }
        val vm = hearth(library(GameMeta(cover = picture("cover", 1).path, wide = picture("wide", 1).path, logo = picture("logo", 1).path, artRemoved = setOf("hero"))))
        var done = false
        kotlinx.coroutines.MainScope().launchIt { vm.fetchArt(game); done = true }
        wait("the search to start") { asked.isNotEmpty() }
        vm.useArt(game, "hero", mine.path)
        wait("the search") { done }
        pass()
        assertEquals(mine.path, vm.meta()?.hero); assertTrue(mine.exists())
    }

    @Test fun removedStaysRemoved() {
        Net.testAnswer = ::source
        val hero = picture("hero", 1)
        val vm = hearth(library(GameMeta(cover = picture("cover", 1).path, hero = hero.path, wide = picture("wide", 1).path, logo = picture("logo", 1).path), auto = true))
        vm.clearArt(game, "hero")
        wait("the file to go") { !hero.exists() }
        vm.ensureArt(game); pass()
        assertNull(vm.meta()?.hero); assertTrue(asked.toString(), asked.isEmpty())
        // even when a file of it turns up again
        picture("hero", 9)
        assertTrue(Pictures.check(vm.data.value, covers).links.isEmpty())
        // until the player picks one
        vm.useArt(game, "hero", File(covers, "$id-hero-9.img").path)
        assertNotEquals(null, vm.meta()?.hero); assertFalse("hero" in vm.meta()!!.artRemoved)
    }

    private fun kotlinx.coroutines.CoroutineScope.launchIt(f: suspend () -> Unit) { launch { f() } }

    // ---- the player's own pictures in the backup

    private val suite get() = File(roms.parentFile!!.path)
    private val kept get() = File(suite, "Backups/Artwork/hearth")
    private fun keptPictures() = kept.listFiles().orEmpty().filter { !it.name.startsWith(".") }
    private fun own(n: Int) = png + byteArrayOf(n.toByte())
    /** As after a new installation: what Hearth had in its own storage is gone. */
    private fun reinstall() { covers.deleteRecursively(); listOf("", ".last", ".tmp").forEach { File(dataFile.path + it).delete() } }
    /** Moves the newest backup back in time, so the next one does not get the same name. */
    private fun older(day: Int) = listOf(File(suite, "Backups"), Backup.oldDir()).forEach { d -> Backup.inDir(d).firstOrNull { !it.name.contains("-2020") }?.let { it.renameTo(File(d, "hearth-backup-202001$day-120000.json")) } }
    private fun fresh() = AppData(settings = library(null).settings.copy(firstRunDone = false, firstRunStep = 1, romRoot = "", suiteFolder = suite.path, steamGridKey = ""))

    @Test fun ownPicturesComeBack() {
        Backup.oldDir().deleteRecursively()
        val found = picture("hero", 1); val cover = picture("cover", 2, own(1)); val logo = picture("logo", 2, own(1)); val wide = picture("wide", 2, own(2))
        val vm = hearth(library(GameMeta(hero = found.path)))
        vm.useArt(game, "cover", cover.path, "https://x.test/a.png"); vm.useArt(game, "logo", logo.path); vm.useArt(game, "wide", wide.path)
        vm.backupNow()
        wait("the backup") { Backup.inDir(File(suite, "Backups")).isNotEmpty() && vm.meta()!!.own.values.none { it.isBlank() } }
        assertEquals("each only once, and not the one Hearth found", 2, keptPictures().size)
        assertEquals("the old place names them, but has no second copy", false, File(Backup.oldDir(), "Backups/Artwork").exists())
        assertTrue(File(kept, ".nomedia").exists())
        assertTrue("only a name, never an address", "x.test" !in Backup.inDir(File(suite, "Backups")).first().readText())
        val times = keptPictures().associate { it.name to it.lastModified() }
        older(1); vm.backupNow()
        wait("the second backup") { Backup.inDir(File(suite, "Backups")).size == 2 }
        assertEquals("nothing is copied again", times, keptPictures().associate { it.name to it.lastModified() })

        reinstall()
        Net.testAnswer = ::source
        dataFile.writeText(text(fresh()))
        val s = Store(context)
        val file = Backup.list(suite).first()
        assertEquals("all are there", 0, Backup.restore(s, file, covers, emptyList(), setup = false))
        val m = s.state.value.meta[id]!!
        assertTrue(File(m.cover!!).readBytes().contentEquals(own(1)) && File(m.logo!!).readBytes().contentEquals(own(1)) && File(m.wide!!).readBytes().contentEquals(own(2)))
        assertFalse("the one Hearth found is searched for", Pictures.there(m.hero)); assertTrue(asked.isEmpty())
        assertTrue(m.userPicked); assertEquals(setOf("cover", "logo", "wide"), m.own.keys)
        assertEquals("the window still knows where it came from", m.artFrom.keys, setOf(File(m.cover!!).name))
        s.update { it.copy(settings = it.settings.copy(firstRunDone = true, autoCover = true, steamGridKey = "key")) }
        val vm2 = hearth(s.state.value)
        wait("the search for the missing one", 2) { Pictures.there(vm2.meta()?.hero) }
        assertEquals("the player's own stay", listOf(m.cover, m.logo, m.wide), vm2.meta()!!.let { listOf(it.cover, it.logo, it.wide) })
        vm2.stopFetch()
    }

    @Test fun pictureGoesWithTheLastBackupThatNamesIt() {
        Backup.oldDir().deleteRecursively()
        val vm = hearth(library(GameMeta()))
        fun backup(day: Int, bytes: Int) {
            val f = picture("cover", day, own(bytes)); vm.useArt(game, "cover", f.path)
            Backup.write(vm.store, false, suite); older(day)
        }
        backup(10, 1); backup(11, 2)
        assertEquals("an older backup still names the first", 2, keptPictures().size)
        listOf(File(suite, "Backups"), Backup.oldDir()).forEach { File(it, "hearth-backup-20200110-120000.json").delete() }
        backup(12, 3)
        assertEquals(2, keptPictures().size)
        assertTrue(keptPictures().none { it.readBytes().contentEquals(own(1)) })
        File(suite, "Backups/hearth-backup-20200111-120000.json").let { it.delete(); it.mkdirs() }
        vm.clearArt(game, "cover")
        Backup.write(vm.store, false, suite)
        assertTrue("those the backups name stay", keptPictures().any { it.readBytes().contentEquals(own(3)) })
    }

    private fun names(dir: File) = Backup.inDir(dir).map { it.name.removePrefix("hearth-backup-").take(8) }

    /** The clock was wrong once: ten backups say they are from later. The one written now stays all the same, in both places, with the picture only it names. */
    @Test fun theNewestBackupStaysWithAWrongClock() {
        Backup.oldDir().deleteRecursively()
        val vm = hearth(library(GameMeta()))
        val both = listOf(File(suite, "Backups"), Backup.oldDir())
        val text = vm.store.exportJson(false)
        for (d in both) { d.mkdirs(); for (i in 10..19) File(d, "hearth-backup-209901$i-120000.json").writeText(text) }
        vm.useArt(game, "cover", picture("cover", 1, own(9)).path)
        val w = Backup.write(vm.store, false, suite)
        for (d in both) {
            assertEquals(10, Backup.inDir(d).size)
            assertTrue("it is there in $d", File(d, w.file.name).isFile)
            assertEquals("the oldest of the others went", (19 downTo 11).map { "209901$it" }, names(d).take(9))
        }
        assertEquals(1, keptPictures().size)
        val again = Backup.write(vm.store, false, suite, System.currentTimeMillis() + 60_000)
        for (d in both) assertTrue(File(d, again.file.name).isFile)
        assertEquals("the pictures it names stay too", 1, keptPictures().size)
    }

    /** Before an update, by the rules of the weekly one, but always due and also with the weekly one off. */
    @Test fun backupBeforeAnUpdate() {
        Backup.oldDir().deleteRecursively()
        val now = System.currentTimeMillis(); val s = Store(context).apply { replace(library(GameMeta(plays = 1))) }
        val dir = File(tmp.root, "update/Hearth"); Suite.ensure(dir, "")
        fun all() = Backup.inDir(File(dir, "Backups")).size
        assertFalse("the weekly one is off", s.state.value.settings.weeklyBackup)
        org.junit.Assert.assertNotNull("the first", Backup.beforeUpdate(s, dir, now)); assertEquals("it counts for the weekly one", now, s.state.value.settings.lastBackup)
        assertNull("nothing changed", Backup.beforeUpdate(s, dir, now + 5000)); assertEquals(1, all()); assertEquals(now, s.state.value.settings.lastBackup)
        for (i in 1..12) { s.update { it.copy(meta = mapOf(id to GameMeta(plays = 1 + i))) }; org.junit.Assert.assertNotNull("changed", Backup.beforeUpdate(s, dir, now + i * 5000L)) }
        assertEquals("among the ten", 10, all())
        // without a Hearth folder: where "Back up now" saves
        s.update { it.copy(meta = mapOf(id to GameMeta(plays = 99))) }
        val w = Backup.beforeUpdate(s, null, now + 90_000)!!
        assertEquals(Backup.oldDir(), w.file.parentFile)
    }

    /** The whole way: the download is there, then the backup, then Android's window. Without a backup Hearth asks first, and "Not now" installs nothing. */
    @Test fun anUpdateWaitsForItsBackup() {
        val vm = hearth(library(GameMeta(plays = 1)))
        val suite = vm.suiteDir()!!; val dirs = listOf(File(suite, "Backups"), Backup.oldDir())
        val main = org.robolectric.Shadows.shadowOf(context)
        fun windows() = generateSequence { main.nextStartedActivity }.toList().filter { it.type == "application/vnd.android.package-archive" }
        fun files() = Backup.inDir(dirs[0]).size
        val here = "a".repeat(64)
        vm.mayInstall = { true }; vm.set { it.copy(weeklyBackup = false) }
        Updater.testDownload = { File(context.cacheDir, "update.apk").apply { writeText(here) } }
        fun update() { vm.update = UpdateInfo("9.9", "x", "y", "", prerelease = false, newer = true); vm.installUpdate(); wait("the update") { vm.download == null && vm.busy == null } }
        try {
            windows(); update()
            assertEquals("silent, and then Android's window", 1, windows().size); assertNull(vm.dialog); assertNull(vm.toast); assertEquals(1, files())
            update(); assertEquals("nothing changed", 1, files()); assertEquals(1, windows().size)
            // it fails: files stand where its folders were
            vm.editMeta(id) { it.copy(plays = 5) }
            for (d in dirs) { d.deleteRecursively(); d.writeText("no folder") }
            update()
            val ask = vm.dialog as Dlg.Confirm
            assertEquals("Update anyway" to "Not now", ask.yes to ask.no); assertTrue("the focus is on Not now", ask.careful); assertTrue("not installed yet", windows().isEmpty())
            vm.dialog = null; pass(300); assertTrue("Not now", windows().isEmpty())
            update(); (vm.dialog as Dlg.Confirm).let { vm.dialog = null; it.action() }; assertEquals("Update anyway", 1, windows().size)
            // the folder is not there
            for (d in dirs) d.delete()
            suite.renameTo(File(suite.parentFile, "away")); assertTrue(vm.suiteAway())
            update(); assertTrue((vm.dialog as Dlg.Confirm).message.contains("SD card")); assertTrue(windows().isEmpty()); assertFalse("nothing is written elsewhere", Backup.oldDir().exists())
            // a download that fails makes no backup and asks nothing
            vm.dialog = null; Updater.testDownload = { throw IOException("offline") }
            update(); assertNull(vm.dialog); assertTrue("what to do, not the raw error: " + vm.toast, "Check the internet" in vm.toast!! && "offline" !in vm.toast!!); assertEquals(false, vm.toastOk); assertTrue(windows().isEmpty())
            assertTrue("that is in the log", "offline" in vm.diagnostics())
        } finally { Updater.testDownload = null }
    }

    /** While the update loads, its row only says how far it is: no window, and no second download. */
    @Test fun anUpdateLoadsOnce() {
        val vm = hearth(library(GameMeta(plays = 1))); vm.mayInstall = { true }
        val started = java.util.concurrent.atomic.AtomicInteger(); val go = java.util.concurrent.CountDownLatch(1)
        Updater.testDownload = { started.incrementAndGet(); go.await(20, java.util.concurrent.TimeUnit.SECONDS); File(context.cacheDir, "update.apk").apply { writeText("x") } }
        try {
            vm.update = UpdateInfo("9.9", "x", "y", "", prerelease = false, newer = true)
            vm.pressUpdate(); assertEquals(Dlg.Update, vm.dialog); vm.dialog = null
            vm.installUpdate(); wait("the download") { started.get() == 1 }
            vm.download = vm.download!!.copy(progress = 0.52f)
            repeat(3) { vm.pressUpdate(); assertNull(vm.dialog); assertEquals("Still downloading, 52%", vm.toast); assertNull("it only explains", vm.toastOk) }
            vm.installUpdate(); pass(300); assertEquals("no second one", 1, started.get()); assertNull(vm.dialog)
            go.countDown(); wait("the end") { vm.download == null && vm.busy == null }; assertEquals(1, started.get())
        } finally { go.countDown(); Updater.testDownload = null }
    }

    /** Android asks once whether Hearth may install apps. Back from there with a yes, the update goes on by itself, also in a Hearth that had to start anew; with a no it doesn't. */
    @Test fun anUpdateGoesOnOnceAllowed() {
        val vm = hearth(library(GameMeta(plays = 1)))
        val main = org.robolectric.Shadows.shadowOf(context); var allowed = false; var loads = 0
        vm.mayInstall = { allowed }
        fun sent() = generateSequence { main.nextStartedActivity }.toList()
        Updater.testDownload = { loads++; File(context.cacheDir, "update.apk").apply { writeText("x") } }
        try {
            vm.update = UpdateInfo("9.9", "x", "y", "", prerelease = false, newer = true); sent()
            fun ask() { vm.installUpdate(); val w = vm.dialog as Dlg.Confirm; assertEquals("Continue" to "Not now", w.yes to w.no); vm.dialog = null; w.action(); assertEquals(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, sent().single().action) }
            vm.checkUpdateIfDue(); pass(200); assertEquals("nothing waits", 0, loads)
            ask(); vm.checkUpdateIfDue(); pass(300); assertEquals("not allowed", 0, loads)
            allowed = true; vm.checkUpdateIfDue(); pass(300); assertEquals("it does not wait for ever", 0, loads)
            allowed = false; ask(); allowed = true; vm.checkUpdateIfDue(); wait("the update") { loads == 1 && vm.download == null && vm.busy == null }
            assertEquals("Android's window", 1, sent().count { it.type == "application/vnd.android.package-archive" })
            vm.checkUpdateIfDue(); pass(300); assertEquals("only once", 1, loads)
        } finally { Updater.testDownload = null }
    }

    /** Once a week, and only when something changed. A last backup in the future counts as due, and with the SD card out it waits. */
    @Test fun weeklyBackupOnlyWhenSomethingChanged() {
        Backup.oldDir().deleteRecursively()
        val day = 24L * 3600 * 1000; val now = System.currentTimeMillis()
        val s = Store(context).apply { replace(library(GameMeta(plays = 1)).let { it.copy(settings = it.settings.copy(weeklyBackup = true)) }) }
        val dir = File(tmp.root, "weekly/Hearth"); Suite.ensure(dir, "")
        fun weekly(at: Long, away: Boolean = false) = Backup.maybeWeekly(s, dir, away, at)
        fun last() = s.state.value.settings.lastBackup
        assertNull("the card is out", weekly(now, true))
        assertTrue("the first", weekly(now) != null); assertEquals(now, last())
        assertNull("nothing changed", weekly(now + 8 * day)); assertEquals("the date stays", now, last())
        // what belongs to this device is no change
        s.update { it.copy(settings = it.settings.copy(suiteFolder = "/x", artPending = true, rootGranted = true)) }
        assertNull(weekly(now + 9 * day))
        s.update { it.copy(meta = mapOf(id to GameMeta(plays = 2))) }
        assertNull("not due yet", weekly(now + 2 * day))
        assertTrue("changed", weekly(now + 9 * day) != null)
        s.update { it.copy(meta = mapOf(id to GameMeta(plays = 3)), settings = it.settings.copy(lastBackup = now + 900 * day)) }
        assertTrue("from the future", weekly(now + 10 * day) != null); assertEquals(now + 10 * day, last())
        assertEquals(3, Backup.inDir(File(dir, "Backups")).size)
        Backup.write(s, false, dir, now + 11 * day)
        assertEquals("by hand always", 4, Backup.inDir(File(dir, "Backups")).size)
    }

    @Test fun backupSaysWhatItCouldNotCopy() {
        Backup.oldDir().deleteRecursively()
        val cover = picture("cover", 1, own(1))
        val vm = hearth(library(GameMeta()))
        vm.useArt(game, "cover", cover.path)
        cover.delete()
        vm.backupNow()
        wait("the backup") { vm.toast?.contains("could not be copied") == true }
        assertTrue(vm.toast!!, vm.toast!!.startsWith("Saved hearth-backup-") && "1 picture of yours" in vm.toast!!)
        assertEquals(1, Backup.inDir(File(suite, "Backups")).size)
        val s = Store(context)
        assertEquals("and so does the restore", 1, Backup.restore(s, Backup.list(suite).first(), covers, emptyList(), setup = false))
    }

    @Test fun withoutAHearthFolder() {
        Backup.oldDir().deleteRecursively()
        val vm = hearth(library(GameMeta()))
        vm.useArt(game, "cover", picture("cover", 1, own(1)).path)
        val w = Backup.write(vm.store, false, null)
        assertEquals(Backup.oldDir(), w.file.parentFile); assertEquals(0, w.missing)
        val dir = File(Backup.oldDir(), "Backups/Artwork/hearth")
        assertEquals(1, dir.listFiles()!!.count { !it.name.startsWith(".") })
        // a Hearth folder that comes later gets them with the backups
        val new = File(tmp.root, "later/Hearth"); Suite.ensure(new, "")
        Suite.bringOwn(new, Backup.oldDir(), Backup.oldDir())
        assertEquals(1, File(new, "Backups/Artwork/hearth").listFiles()!!.count { !it.name.startsWith(".") })
    }

    @Test fun oldBackupWithoutPictures() {
        val all = json.encodeToJsonElement(AppData.serializer(), library(GameMeta(plays = 5, userPicked = true, cover = "/gone.img"))) as kotlinx.serialization.json.JsonObject
        val meta = (all["meta"] as kotlinx.serialization.json.JsonObject).mapValues { (_, m) -> kotlinx.serialization.json.JsonObject((m as kotlinx.serialization.json.JsonObject).filterKeys { it != "own" }) }
        val settings = kotlinx.serialization.json.JsonObject((all["settings"] as kotlinx.serialization.json.JsonObject).filterKeys { it != "bgSaved" })
        val f = File(tmp.root, "old.json").apply { writeText(kotlinx.serialization.json.JsonObject(all + mapOf("meta" to kotlinx.serialization.json.JsonObject(meta), "settings" to settings)).toString()) }
        dataFile.writeText(text(fresh()))
        val s = Store(context)
        assertEquals(0, Backup.restore(s, f, covers, emptyList(), setup = false))
        assertEquals(5, s.state.value.meta[id]!!.plays)
    }

    @Test fun ownPictureComesBackAtTheStart() {
        Backup.oldDir().deleteRecursively()
        val cover = picture("cover", 1, own(1))
        val vm = hearth(library(GameMeta()))
        vm.useArt(game, "cover", cover.path)
        Backup.write(vm.store, false, suite); vm.store.saveNow()
        val d = vm.data.value
        cover.delete()
        val vm2 = hearth(d)
        assertTrue(File(vm2.meta()!!.cover!!).readBytes().contentEquals(own(1)))
    }

    /** From before rc20: all four of a game with pictures of the player's count, the ones that are there, and only once. */
    @Test fun oldChoicesAreMarkedOnce() {
        val cover = picture("cover", 1, own(1)); val hero = picture("hero", 1, own(2))
        val d = library(GameMeta(userPicked = true, cover = cover.path, hero = hero.path, logo = File(covers, "$id-logo-1.img").path))
        val another = picture("cover", 1, own(3), game = "another")
        val vm = hearth(d.copy(meta = d.meta + ("another" to GameMeta(cover = another.path))))
        wait("the mark") { vm.data.value.settings.ownMarked }
        assertEquals("the ones that are there", setOf("cover", "hero"), vm.meta()!!.own.keys)
        assertTrue("none of the player's in this game", vm.data.value.meta["another"]!!.own.isEmpty())
        Net.testAnswer = ::source
        var done = false
        kotlinx.coroutines.MainScope().launchIt { vm.fetchArt(game, onlyMissing = true); done = true }
        wait("the search") { done }
        assertTrue(Pictures.there(vm.meta()!!.wide)); assertEquals("what the search brings is not theirs", setOf("cover", "hero"), vm.meta()!!.own.keys)
        vm.store.saveNow()
        val vm2 = hearth(vm.data.value)
        assertEquals("nor at the next start", setOf("cover", "hero"), vm2.meta()!!.own.keys)
    }

    /** An imported cover is not the player's until they pick it in the window, also when it is in use already. */
    @Test fun importedCoverCountsOncePicked() {
        val from = File(tmp.root, "images/snes").apply { mkdirs() }
        File(from, "one.png").writeBytes(own(4))
        val vm = hearth(library(GameMeta()))
        vm.importFrom("media", from.parentFile!!.path)
        wait("the import") { Pictures.there(vm.meta()?.cover) }
        assertTrue(vm.meta()!!.own.isEmpty())
        assertEquals("not in the backup", 0, OwnPictures.save(vm.data.value, suite).let { keptPictures().size })
        vm.keepArt(game, "cover")
        assertEquals(setOf("cover"), vm.meta()!!.own.keys); assertTrue(vm.meta()!!.userPicked)
        OwnPictures.save(vm.data.value, suite); assertEquals(1, keptPictures().size)
    }

    @Test fun ownBackgroundComesBack() {
        Backup.oldDir().deleteRecursively()
        val bg = File(context.filesDir, "background-1.img").apply { writeBytes(own(9)) }
        val vm = hearth(library(null).let { it.copy(settings = it.settings.copy(bgImage = bg.path)) })
        val w = Backup.write(vm.store, false, suite)
        bg.delete(); reinstall()
        dataFile.writeText(text(fresh()))
        val s = Store(context)
        assertEquals(0, Backup.restore(s, w.file, covers, emptyList(), setup = false))
        assertTrue(File(s.state.value.settings.bgImage!!).readBytes().contentEquals(own(9)))
    }

    /** First the backup, then the folder of the games: what Hearth knows about them moves over, their own pictures too. */
    @Test fun restoredThenTheFolderIsChosen() {
        Backup.oldDir().deleteRecursively()
        val vm = hearth(library(GameMeta()))
        vm.useArt(game, "cover", picture("cover", 1, own(1)).path); vm.toggleFavorite(game)
        val w = Backup.write(vm.store, false, suite)
        val text = w.file.readText().replace(roms.path, "/storage/0000-0000/Hearth/Roms").replace(id, Scanner.gameId("/storage/0000-0000/Hearth/Roms/snes/one.sfc"))
        w.file.writeText(text)
        reinstall()
        val vm2 = hearth(fresh())
        vm2.restore(w.file)
        wait("the restore") { vm2.restoredInSetup && vm2.missingRoms != null }
        vm2.useRoms(roms.path)
        wait("the scan") { vm2.data.value.games["snes"].orEmpty().any { it.id == id } && vm2.busy == null }
        val m = vm2.meta()!!
        assertTrue(m.favorite); assertTrue(File(m.cover!!).readBytes().contentEquals(own(1)))
    }

    /** Every setting is in the backup, or named as one that belongs to this device. A new one that is in neither fails here. */
    @Test fun everySettingIsInTheBackup() {
        Backup.oldDir().deleteRecursively()
        val base = json.encodeToJsonElement(Settings.serializer(), Settings()) as kotlinx.serialization.json.JsonObject
        val d = Settings.serializer().descriptor
        val other = kotlinx.serialization.json.JsonObject(base.keys.associateWith { k ->
            val e = d.getElementDescriptor(d.getElementIndex(k)); val was = base.getValue(k)
            when (e.kind) {
                kotlinx.serialization.descriptors.PrimitiveKind.BOOLEAN -> kotlinx.serialization.json.JsonPrimitive(was.toString() != "true")
                kotlinx.serialization.descriptors.PrimitiveKind.INT, kotlinx.serialization.descriptors.PrimitiveKind.LONG -> kotlinx.serialization.json.JsonPrimitive(was.toString().toLong() + 1)
                kotlinx.serialization.descriptors.SerialKind.ENUM -> kotlinx.serialization.json.JsonPrimitive((0 until e.elementsCount).map { e.getElementName(it) }.first { "\"$it\"" != was.toString() })
                kotlinx.serialization.descriptors.StructureKind.LIST -> kotlinx.serialization.json.JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive("x")))
                else -> kotlinx.serialization.json.JsonPrimitive("x-$k")
            }
        })
        val bg = File(context.filesDir, "background-5.img").apply { writeBytes(own(5)) }
        val there = json.decodeFromJsonElement(Settings.serializer(), other).copy(bgImage = bg.path)
        dataFile.writeText(text(AppData(settings = there)))
        for (keys in listOf(true, false)) {
            val w = Backup.write(Store(context), keys, null)
            val here = Store(context).apply { replace(AppData()) }
            Backup.restore(here, w.file, covers, emptyList(), setup = false)
            val got = json.encodeToJsonElement(Settings.serializer(), here.state.value.settings) as kotlinx.serialization.json.JsonObject
            val want = json.encodeToJsonElement(Settings.serializer(), there) as kotlinx.serialization.json.JsonObject
            assertTrue("the lists name only what exists", base.keys.containsAll(Backup.DEVICE + Backup.KEYS))
            val lost = base.keys.filter { got[it] != want[it] } - Backup.DEVICE - (if (keys) emptySet() else Backup.KEYS) - "bgSaved"
            assertEquals("not in the backup, and not in Backup.DEVICE", emptyList<String>(), lost)
            // a search is noted for afterwards, the rest of the device's own stays as it was here
            for (k in Backup.DEVICE - "artPending") assertEquals(k, base[k], got[k])
            File(w.file.path).delete()
        }
    }
}
