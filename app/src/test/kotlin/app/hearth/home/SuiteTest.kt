package app.hearth.home

import app.hearth.home.ui.firelight.HearthFolder
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

/** The one Hearth folder: finding it, making it, bringing old files along and merging two of them. With real files. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SuiteTest {
    @get:org.junit.Rule(order = -1) val quickClock = QuickClock()
    @get:org.junit.Rule(order = -2) val freshFrames = FreshFrames()
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var inner: File
    private lateinit var card: File
    private val before = Suite.storages

    @Before fun setUp() {
        inner = tmp.newFolder("inner"); card = tmp.newFolder("card")
        storages(true)
        // never the real internet: a slow answer from there would fail a test that is fine
        Net.testOnline = true; Net.testAnswer = { throw java.io.IOException("no internet in the tests") }
    }
    @After fun tearDown() { Suite.storages = before; Net.testAnswer = null; Net.testOnline = null }

    private fun storages(cardIn: Boolean) {
        Suite.storages = { listOfNotNull(Suite.Storage("primary", "Internal storage", inner), if (cardIn) Suite.Storage("1234-5678", "SD card", card) else null) }
    }
    private fun file(root: File, path: String, text: String = path): File = File(root, path).apply { parentFile!!.mkdirs(); writeText(text) }
    private fun all(root: File) = root.walkTopDown().filter { it.isFile }.map { it.relativeTo(root).path }.toSortedSet()

    @Test fun markerKeepsUnknownFields() {
        val text = HearthFolder.write(HearthFolder.Games("1234-5678", "/My Games/"), """{"format":1,"later":{"a":1}}""")
        val m = HearthFolder.read(text)!!
        assertEquals(HearthFolder.Games("1234-5678", "My Games"), m.games)
        assertEquals("1234-5678:My Games", m.games!!.documentId)
        assertTrue(text.contains("later"))
        assertNull(HearthFolder.read(HearthFolder.write(null, text))!!.games)
        assertNull(HearthFolder.read("{broken"))
        assertNull(HearthFolder.read("[]"))
    }

    @Test fun findsFoldersWithMarkerOrRoms() {
        assertTrue(Suite.find().isEmpty())
        File(inner, "Hearth").mkdirs()
        assertTrue("an empty folder of that name is not one", Suite.find().isEmpty())
        file(card, "Hearth/suite.json", HearthFolder.write(null))
        assertEquals(listOf(File(card, "Hearth")), Suite.find().map { it.dir })
        File(inner, "Hearth/Roms").mkdirs()
        assertEquals(2, Suite.find().size)
        storages(false)
        assertEquals(1, Suite.find().size)
    }

    @Test fun ensureAddsOnlyWhatIsMissing() {
        val dir = File(inner, "Hearth"); file(dir, "Roms/snes/a.sfc"); file(dir, "Saves/x/y.sav")
        Suite.ensure(dir, dir.path + "/Roms")
        assertTrue(File(dir, "Backups").isDirectory && File(dir, "Shared").isDirectory)
        assertNull(Suite.marker(dir)!!.games)
        assertEquals(sortedSetOf("Roms/snes/a.sfc", "Saves/x/y.sav", "suite.json"), all(dir))
        val time = File(dir, "suite.json").apply { setLastModified(1_000_000L) }.lastModified()
        Suite.ensure(dir, dir.path + "/Roms")
        assertEquals("nothing changed, nothing is written", time, File(dir, "suite.json").lastModified())
    }

    @Test fun ensureLeavesSavesToCauldron() { val dir = File(inner, "Hearth"); Suite.ensure(dir, dir.path + "/Roms"); assertFalse(File(dir, "Saves").exists()) }

    @Test fun ownFolderIsNoted() {
        file(card, "MyGames/snes/a.sfc")
        val dir = File(card, "Hearth")
        Suite.ensure(dir, card.path + "/MyGames")
        assertEquals(HearthFolder.Games("1234-5678", "MyGames"), Suite.marker(dir)!!.games)
        assertEquals(File(card, "MyGames"), Suite.gamesOf(dir))
        assertFalse("no Roms beside it", File(dir, "Roms").exists())
        Suite.ensure(dir, dir.path + "/Roms")
        assertNull("back in Roms", Suite.marker(dir)!!.games)
    }

    @Test fun newerFormatIsNotRewritten() {
        val dir = File(inner, "Hearth"); val text = """{"format":2,"games":{"volume":"primary","path":"X"}}"""
        file(dir, "suite.json", text)
        Suite.ensure(dir, dir.path + "/Roms")
        assertEquals(text, File(dir, "suite.json").readText())
    }

    @Test fun oldFilesAreCopiedAndStay() {
        val old = File(inner, "Documents/Hearth")
        for (i in 10..22) file(old, "hearth-backup-202601$i-120000.json", "b$i")
        file(old, "hearth-shared.json", "s"); file(old, "cauldron-shared.json", "c")
        val dir = File(inner, "Hearth"); Suite.ensure(dir, dir.path + "/Roms")
        file(dir, "Backups/hearth-backup-20260122-120000.json", "mine")
        val was = all(old)
        Suite.bringOwn(dir, old, old)
        assertEquals("the old place is untouched", was, all(old))
        assertEquals("the newest ten", 10, Backup.inDir(File(dir, "Backups")).size)
        assertEquals("never overwritten", "mine", File(dir, "Backups/hearth-backup-20260122-120000.json").readText())
        assertEquals("s", File(dir, "Shared/hearth-shared.json").readText())
        assertFalse("Cauldron's file is Cauldron's", File(dir, "Shared/cauldron-shared.json").exists())
        Suite.bringOwn(dir, old, old)
        assertEquals(10, Backup.inDir(File(dir, "Backups")).size)
    }

    private fun two(): Pair<File, File> {
        val a = File(inner, "Hearth/Roms"); val b = File(card, "Hearth/Roms")
        file(a, "snes/one.sfc"); file(a, "snes/both.sfc", "inner"); file(a, "psx/disc/two.cue"); file(a, "psx/disc/two.bin"); file(a, "bios/x.bin"); file(a, ".hidden/z")
        file(b, "snes/both.sfc", "card")
        return a to b
    }

    @Test fun copyBringsWhatIsMissing() {
        val (a, b) = two(); val was = all(a)
        val p = Suite.plan(a, b)
        assertEquals(4, p.steps.size); assertEquals(1, p.there)
        val r = Suite.run(p, move = false)
        assertEquals(4, r.copied); assertEquals(0, r.failed)
        assertEquals(was, all(a))
        assertEquals(sortedSetOf("bios/x.bin", "psx/disc/two.bin", "psx/disc/two.cue", "snes/both.sfc", "snes/one.sfc"), all(b))
        assertEquals("card", File(b, "snes/both.sfc").readText())
        assertEquals("snes/one.sfc", File(b, "snes/one.sfc").readText())
        assertTrue("a second time there is nothing left", Suite.plan(a, b).steps.isEmpty())
    }

    @Test fun moveKeepsWhatIsInBothAndAllFolders() {
        val (a, b) = two()
        Suite.run(Suite.plan(a, b), move = true)
        assertEquals(sortedSetOf(".hidden/z", "snes/both.sfc"), all(a))
        assertTrue(File(a, "psx/disc").isDirectory)
        assertEquals(5, all(b).size)
    }

    @Test fun stoppingLeavesNoHalfFile() {
        val (a, b) = two(); var n = 0; val was = all(a)
        val r = Suite.run(Suite.plan(a, b), move = false, active = { n < 2 }) { i, _ -> n = i }
        assertTrue(r.copied < 4)
        assertTrue(all(b).none { it.endsWith(".part") })
        assertEquals(was, all(a))
    }

    @Test fun platformUnderAnotherName() {
        val def = Catalog.systems.first { it.folders.size > 1 }
        val a = File(inner, "Hearth/Roms"); val b = File(card, "Hearth/Roms")
        file(a, def.folders[0] + "/g.x"); File(b, def.folders[1]).mkdirs()
        assertEquals(File(b, def.folders[1] + "/g.x"), Suite.plan(a, b).steps.single().to)
    }

    @Test fun libraryFollowsAndKeepsWhatItKnows() {
        val (a, b) = two()
        val ga = File(a, "snes/one.sfc").path; val id = Scanner.gameId(ga)
        val d = AppData(
            settings = Settings(romRoot = a.path, lastGameId = id),
            systems = listOf(SystemCfg("snes", "SNES", a.path + "/snes", listOf("sfc"), "x"), SystemCfg("gb", "GB", "/elsewhere/gb", listOf("gb"), "x")),
            games = mapOf("snes" to listOf(GameEntry(id, "snes", "one", ga))),
            meta = mapOf(id to GameMeta(favorite = true, plays = 7)),
        )
        Suite.run(Suite.plan(a, b), move = false)
        val n = Suite.follow(d, listOf(a), b)
        val gb = File(b, "snes/one.sfc").path
        assertEquals(gb, n.games["snes"]!!.single().path)
        assertEquals(Scanner.gameId(gb), n.games["snes"]!!.single().id)
        assertEquals(7, n.meta[Scanner.gameId(gb)]!!.plays)
        assertNotNull("the old entry stays", n.meta[id])
        assertEquals(b.path + "/snes", n.systems[0].folder); assertEquals("/elsewhere/gb", n.systems[1].folder)
        assertEquals(Scanner.gameId(gb), n.settings.lastGameId)
    }

    @Test fun cardOutIsNoticed() {
        val path = file(card, "Hearth/Roms/snes/a.sfc").parent!!
        assertTrue(Suite.storageThere(path))
        storages(false); card.renameTo(File(tmp.root, "gone"))
        assertFalse(Suite.storageThere(path))
    }

    @Test fun sharedFilesInBothPlaces() {
        val new = File(inner, "Hearth/Shared"); val old = File(inner, "Documents/Hearth")
        file(old, "cauldron-shared.json", """{"format":1,"games":{"snes/a.sfc":{"fav":true,"favAt":50}}}""")
        file(new, "cauldron-shared.json", """{"format":1,"games":{"snes/a.sfc":{"fav":false,"favAt":90},"snes/b.sfc":{"fav":true,"favAt":10}}}""")
        val was = File(old, "cauldron-shared.json").readText()
        val g = { n: String -> GameEntry("id$n", "snes", n, "/x/Hearth/Roms/snes/$n.sfc") }
        val d = AppData(systems = listOf(SystemCfg("snes", "SNES", "/x/Hearth/Roms/snes", listOf("sfc"), "x")), games = mapOf("snes" to listOf(g("a"), g("b"))), meta = mapOf("ida" to GameMeta(favorite = true, favoriteAt = 60)))
        val c = SharedGames.sync(listOf(new, old), d, 100)
        assertFalse("the newer setting counts", c["ida"]!!.favorite); assertTrue(c["idb"]!!.favorite)
        assertTrue(File(new, "hearth-shared.json").isFile && File(old, "hearth-shared.json").isFile)
        assertEquals(was, File(old, "cauldron-shared.json").readText())
    }

    // ---------- the whole way through Hearth ----------

    /** Hearth with [data], allowed to read files, after its start. */
    private fun hearth(data: AppData, text: String? = null, before: () -> Unit = {}): AppViewModel {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("storage")
        Backup.oldDir().deleteRecursively()
        before()
        File(context.filesDir, "appdata.json").writeText(text ?: kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(AppData.serializer(), data))
        org.robolectric.Shadows.shadowOf(context.getSystemService(android.app.AppOpsManager::class.java))
            .setMode("android:manage_external_storage", android.os.Process.myUid(), context.packageName, android.app.AppOpsManager.MODE_ALLOWED)
        Store.forget()
        val vm = AppViewModel(context)
        wait("the start") { vm.appsReadForTest() }
        return vm
    }
    private fun AppViewModel.appsReadForTest() = hasStorageAccess() && (data.value.settings.suiteFolder.isNotBlank() || suiteMissing || suiteQuestion || data.value.settings.romRoot.isBlank())
    private fun wait(what: String, done: () -> Boolean) {
        repeat(400) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20)); if (done()) return; Thread.sleep(10) }
        throw AssertionError("still waiting for $what")
    }
    private fun library(roms: File): AppData {
        val g = File(roms, "snes/one.sfc").path
        return AppData(
            settings = Settings(romRoot = roms.path, firstRunDone = true, tourDone = true, ratioMigrated = true, animations = false, uiSounds = false, autoUpdate = false, autoCover = false, weeklyBackup = false),
            systems = listOf(SystemCfg("snes", "SNES", roms.path + "/snes", listOf("sfc"), "x", catalogId = "snes")),
            games = mapOf("snes" to listOf(GameEntry(Scanner.gameId(g), "snes", "one", g))),
            meta = mapOf(Scanner.gameId(g) to GameMeta(favorite = true, favoriteAt = 5, plays = 7)),
        )
    }

    @Test fun startMakesTheFolder() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val vm = hearth(library(roms))
        assertEquals(File(inner, "Hearth").path, vm.data.value.settings.suiteFolder)
        assertTrue(File(inner, "Hearth/suite.json").isFile && File(inner, "Hearth/Backups").isDirectory)
        assertFalse(vm.suiteQuestion); assertFalse(vm.suiteMissing)
        wait("the shared file") { File(inner, "Hearth/Shared").isDirectory }
        vm.backupNow()
        wait("the backup") { Backup.inDir(File(inner, "Hearth/Backups")).isNotEmpty() }
        assertEquals("the old place gets it too", 1, Backup.inDir(Backup.oldDir()).size)
    }

    @Test fun movingThroughHearth() {
        val (a, b) = two()
        val vm = hearth(library(a))
        assertTrue("two folders: Hearth asks", vm.suiteQuestion)
        assertEquals("until then nothing changes", a.path, vm.data.value.settings.romRoot)
        assertEquals(6, all(a).size)
        vm.keepSuite(File(card, "Hearth"), listOf(File(inner, "Hearth")), AppViewModel.Merge.MOVE)
        wait("moving") { vm.busy == null && vm.data.value.settings.suiteFolder == File(card, "Hearth").path }
        assertEquals(b.path, vm.data.value.settings.romRoot)
        assertFalse(File(a, "snes/one.sfc").exists()); assertTrue(File(b, "snes/one.sfc").isFile)
        assertEquals("in both: the old one stays", "inner", File(a, "snes/both.sfc").readText())
        assertTrue(File(inner, "Hearth/Roms/psx/disc").isDirectory)
        wait("the scan") { vm.data.value.games["snes"].orEmpty().size == 2 }
        val g = vm.data.value.games["snes"]!!.first { it.title == "one" }
        assertEquals(File(b, "snes/one.sfc").path, g.path)
        assertEquals("times played and favorite come along", 7, vm.data.value.meta[g.id]!!.plays)
        assertTrue(vm.data.value.meta[g.id]!!.favorite)
        assertFalse("not asked again", vm.suiteQuestion)
    }

    @Test fun leavingTouchesNothing() {
        val (a, b) = two(); val was = all(a); val card0 = all(b)
        val vm = hearth(library(a))
        vm.keepSuite(File(card, "Hearth"), listOf(File(inner, "Hearth")), AppViewModel.Merge.LEAVE)
        wait("the choice") { vm.busy == null && vm.data.value.settings.romRoot == b.path }
        assertEquals(was, all(a)); assertEquals(card0, all(b))
    }

    @Test fun notNowKeepsTheFolderInUse() {
        val (a, _) = two()
        val vm = hearth(library(a))
        wait("the folder in use") { vm.data.value.settings.suiteFolder.isNotBlank() }
        vm.laterSuite()
        assertEquals(a.path, vm.data.value.settings.romRoot)
        assertEquals(File(inner, "Hearth").path, vm.data.value.settings.suiteFolder)
        assertFalse(vm.suiteQuestion)
    }

    @Test fun ownFolderThroughHearth() {
        val roms = File(card, "MyGames"); file(roms, "snes/one.sfc")
        val vm = hearth(library(roms))
        assertEquals("on the same storage", File(card, "Hearth").path, vm.data.value.settings.suiteFolder)
        assertEquals(HearthFolder.Games("1234-5678", "MyGames"), Suite.marker(File(card, "Hearth"))!!.games)
        assertEquals(roms.path, vm.data.value.settings.romRoot)
        assertFalse(File(inner, "Hearth").exists())
    }

    /** [s] seconds pass. What Hearth says in them, one entry for each time. */
    private fun pass(s: Int, vm: AppViewModel, said: MutableList<String>) {
        var last = vm.toast
        repeat(s * 5) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200)); Thread.sleep(6); if (vm.toast != last) { last = vm.toast; last?.let { said += it } } }
    }
    /** A Hearth whose folder and games are on the card, with one game more on it than in the library, and the card is out. */
    private fun cardLater(out: File): Pair<AppViewModel, AppData> {
        val roms = File(card, "Hearth/Roms"); file(roms, "snes/one.sfc"); file(roms, "snes/two.sfc"); Suite.ensure(File(card, "Hearth"), roms.path)
        val lib = library(roms)
        val vm = hearth(lib.copy(settings = lib.settings.copy(suiteFolder = File(card, "Hearth").path, weeklyBackup = true))) { card.renameTo(out); storages(false) }
        wait("noticing it") { vm.suiteMissing }
        return vm to lib
    }

    /** After the lock screen or a restart Android needs a moment for the card. Hearth says nothing and goes on by itself. */
    @Test fun cardComesLater() {
        val out = File(tmp.root, "out"); val (vm, _) = cardLater(out); val said = mutableListOf<String>()
        pass(5, vm, said)
        assertTrue(vm.suiteMissing); assertFalse(vm.suiteLost); assertEquals(1, vm.data.value.games["snes"]!!.size)
        assertTrue("no backup anywhere while it is out", Backup.inDir(Backup.oldDir()).isEmpty())
        out.renameTo(card); storages(true)
        val hearth = File(card, "Hearth")
        repeat(20) { if (vm.suiteMissing || Backup.inDir(Suite.backups(hearth)).isEmpty()) pass(1, vm, said) }
        assertFalse(vm.suiteMissing); assertFalse(vm.suiteLost)
        assertEquals("the quiet scan", setOf("one", "two"), vm.data.value.games["snes"]!!.map { it.title }.toSet())
        assertTrue("the shared favorites", File(hearth, "Shared/hearth-shared.json").isFile)
        assertEquals("the weekly backup, once", 1, Backup.inDir(Suite.backups(hearth)).size)
        pass(40, vm, said)
        assertEquals("not a word", emptyList<String>(), said)
        assertEquals(1, Backup.inDir(Suite.backups(hearth)).size)
        vm.stopFetch()
    }

    /** It never comes: one message after 30 seconds, no second one, and when it does come much later all is well again. */
    @Test fun cardNeverComes() {
        val out = File(tmp.root, "out"); val (vm, _) = cardLater(out); val said = mutableListOf<String>()
        pass(26, vm, said); assertEquals(emptyList<String>(), said); assertFalse(vm.suiteLost)
        pass(60, vm, said)
        vm.syncShared(); vm.rescan(); pass(60, vm, said)
        assertEquals("$said", 1, said.count { it == "Hearth folder not found. Nothing was deleted" })
        assertTrue(vm.suiteLost); assertEquals(1, vm.data.value.games["snes"]!!.size)
        assertFalse("nothing is made instead", card.exists() || File(inner, "Hearth").exists())
        out.renameTo(card); storages(true)
        repeat(20) { if (vm.suiteMissing || vm.data.value.games["snes"]!!.size < 2) pass(1, vm, said) }
        assertFalse(vm.suiteLost); assertEquals(2, vm.data.value.games["snes"]!!.size)
        vm.stopFetch()
    }

    /** While another app is on the screen the seconds don't count, and nothing is said behind its back. */
    @Test fun cardOutBehindAGame() {
        val (vm, _) = cardLater(File(tmp.root, "out")); val said = mutableListOf<String>()
        vm.hostStopped = true; pass(60, vm, said); assertEquals(emptyList<String>(), said)
        vm.hostStopped = false; androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications(); pass(20, vm, said); assertEquals(emptyList<String>(), said)
        pass(25, vm, said); assertEquals(1, said.size)
    }

    /** The card goes while its folders are read, or one of them can't be read: every game stays. A file that was deleted goes as always. */
    @Test fun aScanLosesNoGames() {
        val roms = File(card, "Hearth/Roms"); val names = listOf("one", "two", "three", "four")
        names.forEachIndexed { i, n -> file(roms, "snes/${if (i % 2 == 0) "a" else "b"}/$n.sfc") }
        val lib = library(roms); val real = Scanner.list
        val d = lib.copy(games = mapOf("snes" to names.mapIndexed { i, n -> File(roms, "snes/${if (i % 2 == 0) "a" else "b"}/$n.sfc").path.let { GameEntry(Scanner.gameId(it), "snes", n, it) } }), meta = emptyMap())
        val vm = hearth(d); val said = mutableListOf<String>()
        fun games() = vm.data.value.games["snes"]!!.map { it.title }.toSet()
        fun scan() { vm.rescan(); pass(1, vm, said); wait("the scan") { vm.busy == null }; pass(1, vm, said) }
        try {
            scan(); assertEquals(names.toSet(), games())
            // one folder can't be read, or the whole platform
            Scanner.list = { f -> if (f.name == "b") null else real(f) }; scan(); assertEquals("a folder", names.toSet(), games())
            Scanner.list = { f -> if (f.name == "snes") null else real(f) }; scan(); assertEquals("the platform", names.toSet(), games())
            // the card goes after the first folder was read
            val out = File(tmp.root, "out"); var gone = false
            Scanner.list = { f -> if (f.name == "b" && !gone) { gone = true; storages(false); card.renameTo(out); null } else real(f) }
            scan(); assertTrue(gone); assertEquals("the card", names.toSet(), games())
            // or without a word: the folders only look empty
            Scanner.list = { f -> if (f.path.startsWith(card.path)) emptyArray() else real(f) }
            scan(); assertEquals("empty folders on a card that is gone", names.toSet(), games())
            Scanner.list = real; out.renameTo(card); storages(true)
            repeat(10) { if (vm.suiteMissing) pass(1, vm, said) }
            scan(); assertEquals(names.toSet(), games())
            File(roms, "snes/a/one.sfc").delete(); scan(); assertEquals("deleted by the player", names.toSet() - "one", games())
            // the platform's folder is not there although the card is: gone only when the folder above says so
            File(roms, "snes").renameTo(File(roms, "x")); Scanner.list = { f -> if (f.name == "Roms") null else real(f) }; scan(); assertEquals(3, games().size)
            Scanner.list = real; scan(); assertEquals(0, games().size)
        } finally { Scanner.list = real; vm.stopFetch() }
    }

    @Test fun cardOutThroughHearth() {
        // Android takes the whole folder of the card away; the paths of the library stay as they were
        val roms = File(tmp.root, "out/Hearth/Roms")
        storages(false)
        val d = library(roms)
        val vm = hearth(d.copy(settings = d.settings.copy(suiteFolder = File(tmp.root, "out/Hearth").path)))
        wait("noticing it") { vm.suiteMissing }
        vm.rescan()
        wait("the scan") { vm.busy == null }
        repeat(20) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20)); Thread.sleep(10) }
        assertEquals("its games stay in the library", 1, vm.data.value.games["snes"]!!.size)
        assertFalse("nothing is made instead", File(inner, "Hearth").exists() || File(tmp.root, "out").exists())
    }

    /** A backup of a Hearth whose games were in [roms]; its pictures are gone. */
    private fun backupOf(roms: File, keys: Boolean = true): File {
        val d = library(roms)
        val id = d.games["snes"]!![0].id
        val gone = File(tmp.root, "gone.img").path
        val data = d.copy(
            settings = d.settings.copy(autoCover = true, steamGridKey = if (keys) "key" else "", suiteFolder = "/somewhere/Hearth"),
            meta = mapOf(id to d.meta[id]!!.copy(cover = gone, hero = gone, logo = gone, wide = gone)),
        )
        return file(tmp.root, "backup.json", kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(AppData.serializer(), data))
    }

    @Test fun restoringInTheSetupGoesOn() {
        val (a, b) = two()
        file(b, "snes/one.sfc")
        // in the setup the SD card was chosen; the backup is from when the games were on internal storage
        val vm = hearth(AppData(settings = library(b).settings.copy(firstRunDone = false, firstRunStep = 1, suiteFolder = File(card, "Hearth").path, suiteAsked = true, suiteChosen = true)))
        vm.restore(backupOf(a))
        wait("the restore") { vm.firstRunStep == 2 }
        wait("the scan") { vm.busy == null && vm.data.value.games["snes"].orEmpty().isNotEmpty() }
        val s = vm.data.value.settings
        assertFalse("the setup is not over", s.firstRunDone)
        assertEquals("still in the setup", Screen.FirstRun, vm.current)
        assertEquals("the chosen folder stays", b.path, s.romRoot)
        assertEquals(File(card, "Hearth").path, s.suiteFolder); assertTrue(s.suiteChosen)
        assertEquals("the key came along, and Hearth knows from where", listOf("steamGridKey"), s.keysFromBackup)
        assertTrue("the artwork is noted for the end", s.artPending)
        val g = vm.data.value.games["snes"]!!.first { it.title == "one" }
        assertEquals(File(b, "snes/one.sfc").path, g.path)
        assertEquals("what the backup knew about the game came along", 7, vm.data.value.meta[g.id]!!.plays)
        assertTrue(vm.busy?.startsWith("Artwork") != true)
        vm.finishFirstRun()
        wait("the search for artwork") { vm.busy?.startsWith("Artwork") == true || vm.busy?.startsWith("Background") == true || vm.toast?.contains("source") == true || vm.toast?.contains("Found") == true || vm.toast?.contains("Artwork") == true }
        assertTrue(vm.data.value.settings.firstRunDone)
        assertTrue(vm.data.value.settings.keysFromBackup.isEmpty())
        vm.stopFetch()
    }

    @Test fun backupsFolderCountsWhenNoneWasChosen() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val vm = hearth(AppData(settings = library(roms).settings.copy(firstRunDone = false, firstRunStep = 1, romRoot = "")))
        vm.restore(backupOf(roms, keys = false))
        wait("the restore") { vm.firstRunStep == 2 }
        assertEquals(roms.path, vm.data.value.settings.romRoot)
        assertTrue("no key in the backup", vm.data.value.settings.keysFromBackup.isEmpty())
        wait("the folder") { vm.data.value.settings.suiteFolder == File(inner, "Hearth").path }
    }

    /** What was set by hand in the setup stays when a backup is restored. Whatever nobody touched comes from the backup, also a letter from an earlier setup. */
    @Test fun setByHandStays() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val d = library(roms)
        val f = file(tmp.root, "own.json", kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(AppData.serializer(), d.copy(settings = d.settings.copy(theme = ThemeMode.LIGHT, accent = 3, nintendoLayout = true, confirmLetter = "B", steamGridKey = "theirs", igdbId = "theirs", gameStyle = 1))))
        val vm = hearth(AppData(settings = d.settings.copy(firstRunDone = false, firstRunStep = 1, romRoot = "")))
        vm.byHand("theme"); vm.set { it.copy(accent = 5) }; vm.saveSteamGridKey("mine"); vm.stopFetch()
        vm.restore(f); wait("the restore") { vm.restores == 1 }
        vm.data.value.settings.let {
            assertEquals("chosen, though it was set already", ThemeMode.DARK, it.theme); assertEquals(5, it.accent); assertEquals("mine", it.steamGridKey)
            assertEquals("not touched", listOf(true, "B", "theirs", 1), listOf(it.nintendoLayout, it.confirmLetter, it.igdbId, it.gameStyle))
            assertEquals("only what came with it", listOf("igdbId"), it.keysFromBackup)
        }
        // learned by hand, with A, which was the setting before too
        vm.learnConfirm(android.view.KeyEvent.KEYCODE_BUTTON_A); vm.dialog = null
        vm.restore(f); wait("the second one") { vm.restores == 2 }
        assertFalse(vm.data.value.settings.nintendoLayout)
        vm.finishFirstRun(); assertTrue(vm.data.value.settings.setByHand.isEmpty())
        // the setup again: what is from before was not set in this one
        vm.runSetupAgain(); vm.restore(f); wait("the third one") { vm.restores == 3 }
        vm.data.value.settings.let { assertEquals(listOf(ThemeMode.LIGHT, 3, true, "B", "theirs"), listOf(it.theme, it.accent, it.nintendoLayout, it.confirmLetter, it.steamGridKey)) }
        vm.stopFetch()
    }

    /** The folder in the backup is not on this device: the step stays open, so it can be chosen. */
    @Test fun restoredWithoutItsFolder() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val vm = hearth(AppData(settings = library(roms).settings.copy(firstRunDone = false, firstRunStep = 1, romRoot = "")))
        vm.restore(backupOf(File(tmp.root, "elsewhere/Roms")))
        wait("the restore") { vm.restoredInSetup && vm.missingRoms != null }
        assertEquals(1, vm.firstRunStep)
    }

    /** New games are looked for, and only they: neither the scan nor an update starts a search through the library. */
    @Test fun onlyNewGamesAreLookedFor() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val lib = library(roms)
        val asked = java.util.Collections.synchronizedList(ArrayList<String>())
        Net.testAnswer = { asked += it; throw java.io.IOException("no answer") }; Net.testOnline = false
        try {
            val vm = hearth(lib.copy(settings = lib.settings.copy(autoCover = true, steamGridKey = "k")))
            wait("the first scan") { vm.busy == null && vm.data.value.games["snes"].orEmpty().size == 1 }
            repeat(20) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)) }
            assertTrue("nothing for the old one: $asked", asked.isEmpty())
            file(roms, "snes/two.sfc")
            vm.rescanSystem("snes")
            wait("the search for the new one") { vm.data.value.settings.artWaiting.isNotEmpty() }
            assertEquals(listOf(Scanner.gameId(File(roms, "snes/two.sfc").path)), vm.data.value.settings.artWaiting)
            assertTrue("$asked", asked.none { "one" in it })
            assertFalse(vm.data.value.settings.artPending)
            vm.stopFetch()
        } finally { Net.testAnswer = null; Net.testOnline = null }
    }

    /** After looking in one platform the message counts new games and those that are gone. */
    @Test fun onePlatformSaysWhatIsGone() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val vm = hearth(library(roms)); wait("the first scan") { vm.busy == null && vm.data.value.games["snes"].orEmpty().size == 1 }
        val name = vm.systemCfg("snes")!!.name
        fun look(want: String) { vm.toast = null; vm.rescanSystem("snes"); wait(want) { vm.toast == name + ": " + want } }
        look("no changes")
        file(roms, "snes/two.sfc"); file(roms, "snes/three.sfc"); look("2 new games")
        File(roms, "snes/two.sfc").delete(); look("1 game gone")
        vm.stopFetch()
    }

    /** The real activity starts and draws, with the switch for the animations built into it. */
    @Test fun theAppStarts() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("storage")
        org.robolectric.Shadows.shadowOf(app.getSystemService(android.app.AppOpsManager::class.java))
            .setMode("android:manage_external_storage", android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_IGNORED)
        val a = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        repeat(20) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)); Thread.sleep(5) }
        val compose = a.get().findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0) as androidx.compose.ui.platform.ComposeView
        assertTrue("something is drawn", compose.hasComposition && compose.childCount > 0)
        a.pause().stop().destroy()
    }

    /** With the real keys: in the window that waits for the confirm button A and B are learned, and Start leaves it without a change, and without opening the menu. */
    @Test fun theConfirmWindowsKeys() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("storage")
        org.robolectric.Shadows.shadowOf(app.getSystemService(android.app.AppOpsManager::class.java))
            .setMode("android:manage_external_storage", android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_IGNORED)
        File(app.filesDir, "appdata.json").writeText(kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(AppData.serializer(), AppData(settings = Settings(firstRunDone = true, tourDone = true, qamTourDone = true, animations = false, uiSounds = false, autoUpdate = false, autoCover = false, weeklyBackup = false, controllerMode = 1))))
        Store.forget()
        val a = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        fun pass() = repeat(15) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)); Thread.sleep(5) }
        pass()
        val vm = androidx.lifecycle.ViewModelProvider(a.get())[AppViewModel::class.java]
        fun key(code: Int) { for (k in listOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP)) a.get().dispatchKeyEvent(android.view.KeyEvent(k, code)); pass() }
        fun ask() { vm.dialog = null; pass(); vm.askConfirmButton(); pass(); assertEquals(AppViewModel.LEARN_CONFIRM_TITLE, (vm.dialog as Dlg.Info).title) }
        val was = vm.data.value.settings
        ask(); key(android.view.KeyEvent.KEYCODE_BUTTON_START); assertNull("Start: closed, and no menu", vm.dialog); assertEquals(was, vm.data.value.settings)
        ask(); key(android.view.KeyEvent.KEYCODE_BUTTON_B); assertEquals(listOf("A", "B"), (vm.dialog as Dlg.Pick).options); assertTrue(vm.data.value.settings.nintendoLayout)
        ask(); key(android.view.KeyEvent.KEYCODE_BUTTON_A); assertEquals(listOf("A", "B"), (vm.dialog as Dlg.Pick).options); assertFalse(vm.data.value.settings.nintendoLayout)
        a.pause().stop().destroy(); Store.forget()
    }

    /** The letter on the confirm button: empty until it was asked for, then handed over beside confirm. */
    @Test fun lettersOnTheButtons() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        fun l(b: Boolean, print: String) = Letters.of(Settings(nintendoLayout = b, confirmLetter = print)).let { x -> listOf("A", "B", "X", "Y").joinToString("") { x.of(it) } }
        assertEquals("never asked: as before", "ABXY", l(false, "")); assertEquals("ABXY", l(true, "")); assertEquals("B", Letters.of(Settings(nintendoLayout = true)).confirms)
        assertEquals("ABXY", l(false, "A")); assertEquals("BAYX", l(true, "B")); assertEquals("print and report differ", "ABXY", l(true, "A")); assertEquals("BAYX", l(false, "B"))
        val vm = hearth(AppData(settings = Settings(firstRunDone = true, tourDone = true, animations = false, uiSounds = false, autoUpdate = false, autoCover = false, weeklyBackup = false)))
        vm.confirmWith("B"); assertTrue(vm.data.value.settings.nintendoLayout); assertEquals("", vm.data.value.settings.confirmLetter)
        vm.learnConfirm(android.view.KeyEvent.KEYCODE_BUTTON_B); (vm.dialog as Dlg.Pick).onPick(0)
        assertEquals("A", vm.data.value.settings.confirmLetter); assertEquals("Confirm button set", vm.toast)
        vm.confirmWith("B"); assertFalse(vm.data.value.settings.nintendoLayout); assertEquals("B", vm.data.value.settings.confirmLetter)
        // before the first save the answer comes from the library itself, while an older state may still be on its way: so it waits for what is saved
        wait("the answer") { context.getSharedPreferences("shared-look", 0).getString("letter", null) == "B" }
        assertEquals("B", ThemeShare.read(context).letter)
        org.robolectric.Robolectric.setupContentProvider(ThemeProvider::class.java).query(ThemeShare.uri(context), null, null, null, null)!!.use { c ->
            c.moveToFirst(); assertEquals("B", c.getString(c.getColumnIndexOrThrow("confirmLetter"))); assertEquals("bottom", c.getString(c.getColumnIndexOrThrow("confirm"))); assertEquals(1, c.getInt(c.getColumnIndexOrThrow("format")))
        }
    }

    @Test fun restoringLaterKeepsTheSetupDone() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val vm = hearth(library(roms))
        vm.restore(backupOf(roms))
        wait("the restore") { vm.data.value.meta.values.any { it.cover == File(tmp.root, "gone.img").path } }
        assertTrue(vm.data.value.settings.firstRunDone)
        assertTrue(vm.current !is Screen.FirstRun)
        vm.stopFetch()
    }

    /** The view has moved to another place, but it is stored as before: what was chosen in 0.2.2 is still on, after an update and out of an older backup. */
    @Test fun theChosenViewStays() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val d = library(roms)
        val views = app.hearth.home.ui.firelight.FireView.values().toList()
        val json = kotlinx.serialization.json.Json { encodeDefaults = true }
        val olds = listOf(Triple(1, true, false), Triple(1, false, true), Triple(0, true, false), Triple(0, false, true), Triple(0, true, true), Triple(0, false, false))
        val want = listOf("Showcase", "Showcase", "Grid", "Cards", "Cards", "List")
        val vm = hearth(d)
        olds.forEachIndexed { i, (style, grid, cards) ->
            val before = d.settings.copy(gameStyle = style, gameGrid = grid, gameCards = cards, gamePageFirst = i % 2 == 0, platformGrid = i % 2 == 0, appsGrid = i % 2 == 1)
            val text = json.encodeToString(AppData.serializer(), d.copy(settings = before))
            // the names 0.2.2 writes
            assertTrue(text, "\"gameStyle\":$style" in text && "\"gameGrid\":$grid" in text && "\"gameCards\":$cards" in text && "\"gamePageFirst\":" in text)
            vm.restore(file(tmp.root, "view$i.json", text)); wait("the restore") { vm.data.value.settings.let { it.gameStyle == style && it.gameGrid == grid && it.gameCards == cards && it.platformGrid == before.platformGrid } }
            val s = vm.data.value.settings
            assertEquals(listOf(style, grid, cards, before.gamePageFirst, before.platformGrid, before.appsGrid), listOf(s.gameStyle, s.gameGrid, s.gameCards, s.gamePageFirst, s.platformGrid, s.appsGrid))
            assertEquals(want[i], app.hearth.home.ui.gameView(s).title)
        }
        // and what is chosen now is stored in the same way
        for (v in views) assertEquals(v, app.hearth.home.ui.gameView(app.hearth.home.ui.withGameView(Settings(), v)))
        assertTrue("Showcase leaves the other view alone", app.hearth.home.ui.withGameView(Settings(gameGrid = true), app.hearth.home.ui.firelight.FireView.Showcase).gameGrid)
        vm.stopFetch()
    }

    /** Hearth 0.2.2 is updated: its data has none of the new settings and one that is gone. Nothing may be lost, and the setup may not start again. */
    @Test fun updatingFrom022KeepsEverything() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val d = library(roms).let { it.copy(settings = it.settings.copy(steamGridKey = "key", accent = 3, theme = ThemeMode.LIGHT, qam = true, platformGrid = true)) }
        val new = setOf("suiteFolder", "suiteAsked", "suiteChosen", "keysFromBackup", "steamGridBad")
        val json = kotlinx.serialization.json.Json { encodeDefaults = true }
        val all = json.encodeToJsonElement(AppData.serializer(), d) as kotlinx.serialization.json.JsonObject
        val settings = (all["settings"] as kotlinx.serialization.json.JsonObject).filterKeys { it !in new } + ("uiSoundStyle" to kotlinx.serialization.json.JsonPrimitive(2))
        val meta = (all["meta"] as kotlinx.serialization.json.JsonObject).mapValues { (_, m) -> kotlinx.serialization.json.JsonObject((m as kotlinx.serialization.json.JsonObject).filterKeys { it != "artFrom" }) }
        val old = kotlinx.serialization.json.JsonObject(all + mapOf("settings" to kotlinx.serialization.json.JsonObject(settings), "meta" to kotlinx.serialization.json.JsonObject(meta))).toString()
        assertTrue("uiSoundStyle" in old && "suiteFolder" !in old)
        val vm = hearth(d, old) { File(Backup.oldDir(), "hearth-backup-20261201-120000.json").apply { parentFile!!.mkdirs(); writeText("{}") } }
        val s = vm.data.value.settings
        assertTrue(s.firstRunDone); assertTrue(vm.current !is Screen.FirstRun)
        assertEquals("key", s.steamGridKey); assertEquals(3, s.accent); assertEquals(ThemeMode.LIGHT, s.theme); assertTrue(s.qam)
        assertEquals(roms.path, s.romRoot)
        val g = vm.data.value.games["snes"]!!.single()
        assertEquals(7, vm.data.value.meta[g.id]!!.plays); assertTrue(vm.data.value.meta[g.id]!!.favorite)
        wait("the old backup in its new place") { File(inner, "Hearth/Backups/hearth-backup-20261201-120000.json").isFile }
        assertTrue("and still in the old one", File(Backup.oldDir(), "hearth-backup-20261201-120000.json").isFile)
    }

    @Test fun updaterKnowsTestVersions() {
        assertTrue(Updater.isNewer("v0.3.0-rc1", "0.2.2"))
        assertTrue(Updater.isNewer("v0.3.0-rc2", "0.3.0-rc1"))
        assertTrue("the finished one follows its test versions", Updater.isNewer("v0.3.0", "0.3.0-rc2"))
        assertFalse(Updater.isNewer("v0.3.0-rc1", "0.3.0")); assertFalse(Updater.isNewer("v0.3.0", "0.3.0"))
        assertFalse(Updater.isNewer("v0.3.0-rc1", "0.3.0-rc1")); assertFalse(Updater.isNewer("v0.2.2", "0.3.0-rc1"))
        assertFalse(Updater.isNewer("latest-debug", "0.2.2"))
    }

    @Test fun otherAppsReadTheFolder() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val vm = hearth(library(roms))
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        wait("the answer") { ThemeShare.read(context).folder.isNotBlank() }
        val provider = org.robolectric.Robolectric.setupContentProvider(ThemeProvider::class.java)
        provider.query(ThemeShare.uri(context), null, null, null, null)!!.use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(File(inner, "Hearth").path, c.getString(c.getColumnIndexOrThrow("folder")))
            assertEquals(vm.data.value.settings.romRoot, c.getString(c.getColumnIndexOrThrow("romRoot")))
            assertEquals(1, c.getInt(c.getColumnIndexOrThrow("format")))
            assertEquals("60 at first", 60, c.getInt(c.getColumnIndexOrThrow("soundVolume")))
        }
        vm.set { it.copy(uiVolume = 35) }
        wait("the new volume") { ThemeShare.read(context).volume == 35 }
        provider.query(ThemeShare.uri(context), null, null, null, null)!!.use { c ->
            assertTrue(c.moveToFirst()); assertEquals(35, c.getInt(c.getColumnIndexOrThrow("soundVolume")))
        }
        fun blur() = provider.query(ThemeShare.uri(context), null, null, null, null)!!.use { c -> c.moveToFirst(); assertEquals(1, c.getInt(c.getColumnIndexOrThrow("format"))); c.getInt(c.getColumnIndexOrThrow("backgroundBlur")) }
        assertEquals("12 at first", 12, blur())
        var heard = 0
        context.contentResolver.registerContentObserver(ThemeShare.uri(context), true, object : android.database.ContentObserver(null) { override fun onChange(self: Boolean) { heard++ } })
        vm.set { it.copy(bgBlur = 27) }
        wait("the new blur") { heard > 0 }; assertEquals(27, blur())
        // right after the update nothing of it is kept yet: the real setting is told all the same
        context.getSharedPreferences("shared-look", 0).edit().remove("blur").commit(); assertEquals(27, blur())
        // "See-through menus" the same way
        fun through() = provider.query(ThemeShare.uri(context), null, null, null, null)!!.use { c -> c.moveToFirst(); assertEquals(1, c.getInt(c.getColumnIndexOrThrow("format"))); c.getInt(c.getColumnIndexOrThrow("seeThrough")) }
        assertEquals("off at first", 0, through()); heard = 0
        vm.set { it.copy(seeThrough = true) }; wait("on is told") { heard > 0 }; assertEquals(1, through())
        context.getSharedPreferences("shared-look", 0).edit().remove("seeThrough").commit(); assertEquals("from Hearth's own data", 1, through())
        heard = 0; vm.set { it.copy(seeThrough = false) }; wait("off is told") { heard > 0 }; assertEquals(0, through())
    }

    /** Cauldron takes the covers' shapes over from Hearth, and hears of a change. */
    @Test fun otherAppsReadTheCoverShapes() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val vm = hearth(library(roms))
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val provider = org.robolectric.Robolectric.setupContentProvider(ThemeProvider::class.java)
        fun answer() = provider.query(ThemeShare.uri(context), null, null, null, null)!!.use { c ->
            assertTrue(c.moveToFirst()); assertEquals("the format stays", 1, c.getInt(c.getColumnIndexOrThrow("format")))
            c.getString(c.getColumnIndexOrThrow("coverShapes")).split(",")
        }
        wait("the systems") { "snes=2:3" in answer() }
        assertEquals("favorites=2:3", answer().last())
        assertEquals(vm.data.value.systems.map { it.id } + "favorites", answer().map { it.substringBefore("=") })
        var told = 0
        context.contentResolver.registerContentObserver(ThemeShare.uri(context), false, object : android.database.ContentObserver(null) { override fun onChange(selfChange: Boolean) { told++ } })
        vm.updateSystem("snes") { it.copy(artRatio = "4:3") }
        wait("the new shape, announced") { "snes=4:3" in answer() && told > 0 }
        vm.set { it.copy(favCoverShape = "16:9") }
        wait("Favorites") { answer().last() == "favorites=16:9" }
        // the note of an older Hearth has no shapes: they come from the app's own data, not empty
        context.getSharedPreferences("shared-look", android.content.Context.MODE_PRIVATE).edit().remove("shapes").commit()
        wait("the saved data") { answer().last().startsWith("favorites=") }
    }

    /** What goes along when Hearth starts a game in Cauldron. An older Cauldron ignores what it does not know. */
    @Test fun cauldronGetsNameLookAndVolume() {
        val x = Catalog.emulators.first { it.id == "cauldron" }.spec!!.extras.associate { it.key to it.value }
        assertEquals("{game.title}", x["title"])
        assertEquals("{hearth.mode}", x["hearthMode"]); assertEquals("{hearth.accentBase}", x["hearthAccentBase"]); assertEquals("{hearth.volume}", x["hearthVolume"])
        for (old in listOf("path", "hearthBg", "hearthText", "hearthSub", "hearthAccent", "hearthDark")) assertTrue(old, old in x)
    }

    /** Skewer gets the game's path and the same words, look and loudness as Cauldron. Peanuts Native stays as it was. */
    @Test fun skewerGetsNameLookAndVolume() {
        val e = Catalog.emulators.first { it.id == "skewer" }
        assertEquals(listOf("app.hearth.skewer"), e.packages); assertEquals("app.hearth.skewer.Launch", e.spec!!.activity)
        assertEquals(
            mapOf("game" to "{file.path}", "title" to "{game.title}", "hearthMode" to "{hearth.mode}", "hearthAccentBase" to "{hearth.accentBase}", "hearthVolume" to "{hearth.volume}"),
            e.spec!!.extras.associate { it.key to it.value },
        )
        assertTrue("never a content link", Catalog.variants(e).none { v -> v.spec?.extras.orEmpty().any { it.value.contains("{file.uri}") } })
        assertEquals("the default for Switch", "peanuts", Catalog.system("switch")!!.emulator)
        assertEquals(1, Catalog.emulators.first { it.id == "peanuts" }.spec!!.extras.size)
    }

    /** Downloaded APKs go once they are installed, broken or a day old; one that waits for the install stays. */
    @Test fun downloadedApksAreCleanedUp() {
        val hour = 3600_000L
        assertTrue("installed", Updater.done(36, 36, 0))
        assertTrue("a newer one is installed", Updater.done(36, 37, 0))
        assertFalse("not installed yet", Updater.done(37, 36, hour))
        assertFalse("an emulator that is not there yet", Updater.done(5, null, hour))
        assertTrue("cancelled", Updater.done(37, 36, 25 * hour))
        assertTrue("not readable", Updater.done(null, null, 0))
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val broken = File(ctx.cacheDir, "update.apk").apply { writeText("half a download") }
        val other = File(ctx.cacheDir, "something else.apk").apply { writeText("not ours") }
        Updater.cleanUp(ctx)
        assertFalse(broken.exists())
        assertTrue(other.exists())
    }

    /** Cauldron opens in place (Android's "grow", from the whole screen), and every start is one of its own. Other apps start as always. */
    @Test fun cauldronStartsInPlaceAndEveryTime() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val shadow = org.robolectric.Shadows.shadowOf(app)
        fun start(pkg: String): org.robolectric.shadows.ShadowActivity.IntentForResult {
            val i = android.content.Intent("app.hearth.cauldron.PLAY").setClassName(pkg, "$pkg.Play").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            LaunchEngine.startQuietly(app, i, pkg)
            return shadow.nextStartedActivityForResult
        }
        val a = start("app.hearth.cauldron"); val b = start("app.hearth.cauldron")
        assertFalse("the second game is not taken for the first", a.intent.filterEquals(b.intent))
        val size = app.resources.displayMetrics
        assertEquals("grow", 2, a.options!!.getInt("android:activity.animType"))
        assertEquals(0, a.options!!.getInt("android:activity.animStartX")); assertEquals(0, a.options!!.getInt("android:activity.animStartY"))
        assertEquals(size.widthPixels, a.options!!.getInt("android:activity.animWidth")); assertEquals(size.heightPixels, a.options!!.getInt("android:activity.animHeight"))
        val sk = start("app.hearth.skewer"); val sk2 = start("app.hearth.skewer")
        assertFalse("each game of Skewer is one of its own too", sk.intent.filterEquals(sk2.intent))
        assertEquals("Skewer grows in place too", 2, sk.options!!.getInt("android:activity.animType"))
        val other = start("com.retroarch")
        assertNull(other.options); assertNull(other.intent.identifier)
    }

    /** Skewer's .nutshell files are games. One that also has a .nup shows once, as the .nup. */
    @Test fun nutshellAndNupShowOnce() {
        val dir = File(tmp.root, "switch").apply { mkdirs() }
        /** The start of a .nup: its header, then the list of packages (title ID and kind: 0 the game, 1 an update, 2 an add-on). */
        fun nup(name: String, vararg packages: Pair<Long, Int>) {
            val b = java.nio.ByteBuffer.allocate(0x80 + 0x30 + 0x40 * packages.size).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            "NUP".forEachIndexed { i, c -> b.put(i, c.code.toByte()) }
            b.put(3, 1.toByte()); b.putShort(4, 0x80.toShort()); b.putInt(0x48, packages.size)
            packages.forEachIndexed { i, (id, kind) -> b.putLong(0xB0 + 0x40 * i, id); b.put(0xB0 + 0x40 * i + 0x18, kind.toByte()) }
            File(dir, name).writeBytes(b.array())
        }
        fun entry(name: String, id: String) = File(dir, "$name.nutshell").writeText("Peanuts Native app.hearth.skewer\n$id\n")
        // told by what is in the .nup, whatever it is called
        nup("my odyssey.nup", 0x0100000000010000L to 0, 0x0100000000010800L to 1, 0x0100000000011001L to 2)
        entry("Super Mario Odyssey [0100000000010000]", "0100000000010000")
        // only an update in the .nup, and an entry somebody renamed
        nup("Zelda.nup", 0x0100F2C0115B6800L to 1); entry("My Zelda", "0100F2C0115B6000")
        // not readable as a .nup: its name tells
        File(dir, "Kirby [01004D300C5AE000][v0].nup").writeText("?"); entry("Kirby [01004D300C5AE000]", "01004D300C5AE000")
        // no .nup of its own: it stays. Another game's .nup does not hide it
        entry("Pokemon Legends Z-A [0100F43008C44000]", "0100F43008C44000")
        // a collection: its first program is the file's, the other game keeps its own entry
        nup("Collection.nup", 0x010090C022978000L to 0, 0x010090C022978003L to 0); entry("Second Game [010090C022978003]", "010090C022978003")
        // nothing to go by: it stays
        File(dir, "Other.nutshell").writeText("something else")
        // a saved platform still has the old list of formats
        val sys = SystemCfg(id = "switch", name = "Nintendo Switch", folder = dir.path, extensions = listOf("nsp", "nup"), emulatorId = "peanuts", catalogId = "switch")
        val found = Scanner.scan(sys, true)
        assertEquals(
            listOf("Collection.nup", "Kirby [01004D300C5AE000][v0].nup", "my odyssey.nup", "Other.nutshell", "Pokemon Legends Z-A [0100F43008C44000].nutshell", "Second Game [010090C022978003].nutshell", "Zelda.nup"),
            found.map { File(it.path).name },
        )
        assertTrue("the title has no bracket", found.any { it.title == "Pokemon Legends Z-A" })
        assertEquals("who wrote it", listOf(null, null, null, null, "app.hearth.skewer", "app.hearth.skewer", null), found.map { it.madeBy })
    }

    private val maker = mapOf<String, String>("skewer" to "app.hearth.skewer", "peanuts" to "dev.nxnative.android.peanuts")
    private fun shell(dir: File, name: String, id: String, by: String = "skewer", time: Long = 1_000_000L) = File(dir, "$name.nutshell").apply { writeText("Peanuts Native " + maker[by] + "\n$id\n"); setLastModified(time) }
    private fun switchIn(dir: File) = SystemCfg(id = "switch", name = "Nintendo Switch", folder = dir.path, extensions = listOf("nsp"), emulatorId = "peanuts", catalogId = "switch")

    /** With an .nsp or .xci it is one entry too, when the title ID in its name is the same. An update, an add-on or a name alone never counts. */
    @Test fun nutshellAndNspShowOnce() {
        val dir = File(tmp.root, "switch").apply { mkdirs() }
        fun game(name: String) = File(dir, name).writeText("?")
        game("Zelda [0100F2C0115B6000].nsp"); val z = shell(dir, "Zelda [0100F2C0115B6000]", "0100F2C0115B6000")
        game("Odyssey [0100000000010000][v0].xci"); val o = shell(dir, "Odyssey", "0100000000010000")
        // only an update and an add-on are here: the .nutshell stands alone
        game("Kirby [01004D300C5AE800][v65536].nsp"); game("Kirby DLC [01004D300C5AF001].nsp"); shell(dir, "Kirby [01004D300C5AE000]", "01004D300C5AE000")
        // no ID in the name
        game("Pikmin.nsp"); shell(dir, "Pikmin [0100B7C00933A000]", "0100B7C00933A000")
        val found = Scanner.scan(switchIn(dir), true).associateBy { File(it.path).name }
        assertEquals(sortedSetOf("Zelda [0100F2C0115B6000].nsp", "Odyssey [0100000000010000][v0].xci", "Kirby [01004D300C5AE800][v65536].nsp", "Kirby DLC [01004D300C5AF001].nsp", "Kirby [01004D300C5AE000].nutshell", "Pikmin.nsp", "Pikmin [0100B7C00933A000].nutshell"), found.keys.toSortedSet())
        assertEquals(listOf(z.path), found.getValue("Zelda [0100F2C0115B6000].nsp").built.map { it.path })
        assertEquals(listOf(o.path), found.getValue("Odyssey [0100000000010000][v0].xci").built.map { it.path })
        assertTrue(found.filterKeys { "Zelda" !in it && "Odyssey" !in it }.values.all { it.built.isEmpty() })
        // two apps built the same game, with nothing else there: one entry
        shell(dir, "Pikmin again [0100B7C00933A000]", "0100B7C00933A000", "peanuts")
        val two = Scanner.scan(switchIn(dir), true).filter { "0100B7C00933A000" in it.path }
        assertEquals(1, two.size); assertEquals(2, two[0].built.size)
    }

    /** What is known about the two becomes one, once. It goes to the .nutshell when the original file is gone, and back when it returns. */
    @Test fun nutshellAndOriginalAreSettledOnce() {
        val dir = File(tmp.root, "switch").apply { mkdirs() }
        val nsp = File(dir, "Zelda [0100F2C0115B6000].nsp").apply { writeText("?") }; val nut = shell(dir, "Zelda [0100F2C0115B6000]", "0100F2C0115B6000")
        val a = Scanner.gameId(nsp.path); val b = Scanner.gameId(nut.path)
        fun entry(f: File, by: String? = null) = GameEntry(Scanner.gameId(f.path), "switch", "Zelda", f.path, madeBy = by)
        fun data(old: GameMeta?, add: GameMeta?) = AppData(settings = Settings(lastGameId = b), games = mapOf("switch" to listOf(entry(nsp), entry(nut, "app.hearth.skewer"))), meta = listOfNotNull(old?.let { a to it }, add?.let { b to it }).toMap())
        fun scan(d: AppData) = Nutshells.settle(d, "switch", Scanner.scan(switchIn(dir), true), 77)
        val old = GameMeta(plays = 3, lastPlayed = 10, cover = "/c1", artRemoved = setOf("logo"))
        val add = GameMeta(plays = 4, lastPlayed = 20, favorite = true, favoriteAt = 5, cover = "/c2", hero = "/h2", logo = "/l2", own = mapOf("hero" to "x.png", "cover" to "y.png"), userPicked = true, titleOverride = "Mine", hidden = true, hiddenAt = 6)
        val one = scan(data(old, add))
        assertEquals(listOf(a), one.games.getValue("switch").map { it.id }); assertEquals(setOf(a), one.meta.keys)
        val m = one.meta.getValue(a)
        assertEquals(7, m.plays); assertEquals(20, m.lastPlayed); assertTrue(m.favorite); assertEquals("Mine", m.titleOverride)
        assertEquals("its own cover stays, the missing background comes, the removed logo doesn't", listOf("/c1", "/h2", null), listOf(m.cover, m.hero, m.logo))
        assertEquals("whose picture it is comes along", mapOf("hero" to "x.png"), m.own)
        assertFalse("only one was hidden", m.hidden); assertEquals("Continue still finds it", a, one.settings.lastGameId)
        // nothing is added up twice, and what is hidden later stays hidden
        val later = one.copy(meta = mapOf(a to m.copy(hidden = true)))
        assertEquals(later, scan(later))
        assertFalse("the older one was hidden, the other in sight", scan(data(GameMeta(hidden = true), null)).meta.getValue(a).hidden)
        assertTrue("both were hidden", scan(data(GameMeta(hidden = true), GameMeta(hidden = true))).meta.getValue(a).hidden)
        // the original goes, and comes back
        nsp.delete()
        val alone = scan(later)
        assertEquals(listOf(b), alone.games.getValue("switch").map { it.id }); assertEquals(mapOf(b to later.meta.getValue(a)), alone.meta); assertEquals(b, alone.settings.lastGameId)
        nsp.writeText("?")
        val back = scan(alone.copy(meta = mapOf(b to alone.meta.getValue(b).copy(plays = 8))))
        assertEquals(mapOf(a to later.meta.getValue(a).copy(plays = 8)), back.meta)
        // a game that was only a .nutshell without anything known, and gets its original: nothing is made up
        nut.delete(); assertEquals(back.meta, scan(back).meta)
    }

    /** What starts it: the emulator picked for the game, the app that made it, then the platform with its own command and the original file. */
    @Test fun oneEntryStartsWhereItWasMade() {
        val dir = File(tmp.root, "switch").apply { mkdirs() }
        val nsp = File(dir, "Z [0100F2C0115B6000].nsp").apply { writeText("?") }; val nut = shell(dir, "Z", "0100F2C0115B6000", "skewer", 2_000_000L)
        val sys = switchIn(dir).copy(customLaunch = LaunchSpec("some.app"))
        val g = Scanner.scan(sys, true).single()
        val pm = org.robolectric.Shadows.shadowOf(org.robolectric.RuntimeEnvironment.getApplication().packageManager)
        fun install(vararg apps: String) { maker.values.forEach { runCatching { pm.removePackage(it) } }; for (who in apps) pm.installPackage(android.content.pm.PackageInfo().apply { packageName = maker.getValue(who); applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = maker.getValue(who); name = who } }) }
        install("skewer", "peanuts")
        val vm = hearth(AppData(settings = library(dir).settings.copy(romRoot = ""), systems = listOf(sys), games = mapOf("switch" to listOf(g))))
        fun apps() { vm.emuChecked = false; vm.refreshApps(); wait("the apps") { vm.emuChecked } }
        fun start(e: GameEntry = g) = vm.startOf(e).let { Triple(it.emu?.id, File(it.path).extension, it.platform) }
        apps()
        assertEquals(Triple("skewer", "nutshell", false), start())
        vm.setGameEmulator(g, "peanuts"); assertEquals("picked, with the file it can read", Triple("peanuts", "nsp", false), start())
        vm.setGameEmulator(g, "skewer"); assertEquals(Triple("skewer", "nutshell", false), start())
        vm.setGameEmulator(g, null)
        // two apps made it: the platform's counts, and without it the newer one
        val p = shell(dir, "Z too", "0100F2C0115B6000", "peanuts", 1_000_000L); val both = Scanner.scan(sys, true).single()
        assertEquals(p.path, vm.startOf(both).path); assertEquals("peanuts", vm.startOf(both).emu?.id)
        vm.updateSystem("switch") { it.copy(emulatorId = "eden") }; assertEquals(nut.path, vm.startOf(both).path)
        vm.updateSystem("switch") { it.copy(emulatorId = "peanuts") }
        // Skewer is not installed any more, then its file is gone
        install("peanuts"); apps()
        assertEquals(Triple("peanuts", "nsp", true), start()); assertNull(vm.makerOf(g))
        install("skewer", "peanuts"); apps(); nut.delete()
        assertEquals(Triple("peanuts", "nsp", true), start())
        // a game without any .nutshell is as ever: the platform's command comes first
        assertTrue(vm.startOf(g.copy(built = emptyList())).platform)
        assertEquals("alone", Triple("skewer", "nutshell", false), start(GameEntry("x", "switch", "x", shell(dir, "Y", "0100F2C0115B7000").path, madeBy = maker["skewer"])))
        assertTrue(nsp.isFile)
    }

    /** While the SD card with the Hearth folder is out nothing is written to Documents/Hearth, and a change goes to both places afterwards with its own time. */
    @Test fun nothingIsWrittenWhileTheCardIsOut() {
        val roms = File(inner, "Games"); file(roms, "snes/one.sfc")
        val hearth = File(card, "Hearth"); Suite.ensure(hearth, "")
        val lib = library(roms); val id = lib.games["snes"]!![0].id
        val out = File(tmp.root, "out")
        val vm = hearth(lib.copy(settings = lib.settings.copy(suiteFolder = hearth.path, weeklyBackup = true), meta = emptyMap())) { card.renameTo(out); storages(false) }
        wait("the start") { vm.suiteMissing }
        assertTrue(vm.suiteAway())
        vm.backupNow(); wait("the message") { vm.toast == "Hearth folder not found" }
        val before = System.currentTimeMillis()
        vm.toggleFavorite(vm.gameById(id)!!)
        val at = vm.data.value.meta.getValue(id).favoriteAt
        repeat(30) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20)); Thread.sleep(5) }
        assertTrue(at >= before)
        assertTrue("nothing in Documents/Hearth: " + all(Backup.oldDir()), all(Backup.oldDir()).isEmpty())
        assertFalse("no folder of its own either", card.exists())
        // the card is back
        out.renameTo(card); storages(true)
        vm.syncShared()
        val files = listOf(File(hearth, "Shared/hearth-shared.json"), File(Backup.oldDir(), "hearth-shared.json"))
        wait("both files") { files.all { it.isFile } }
        for (f in files) assertTrue(f.readText(), "\"favAt\":$at" in f.readText())
        assertFalse(vm.suiteAway())
    }

    /** "Paste": a key replaces the old one without any gaps, a command goes in at the caret on one line. */
    @Test fun whatIsPasted() {
        fun p(kind: TextKind, clip: String, was: app.hearth.home.ui.firelight.FireLines = app.hearth.home.ui.firelight.FireLines("old")) = app.hearth.home.ui.pasted(was, clip, kind).text
        assertEquals("abc123", p(TextKind.KEY, " abc\u00A0 1\r\n23\n"))
        assertEquals("my pass", p(TextKind.LOGIN, " my pass\n"))
        assertEquals("oldnew name", p(TextKind.LINE, "new\n name"))
        assertEquals("am start -n a/.B -e ROM x", p(TextKind.COMMAND, "start -n a/.B \\\n  -e\nROM", app.hearth.home.ui.firelight.FireLines("am  x", 3)))
    }

    /** A .nutshell file starts in the app that wrote it, whatever the platform uses. An emulator picked for the game itself comes first. */
    @Test fun nutshellStartsInTheAppThatWroteIt() {
        val dir = File(tmp.root, "switch").path
        fun game(id: String, by: String?) = GameEntry(id, "switch", id, "$dir/$id.nutshell", madeBy = by)
        val skewer = game("a", "app.hearth.skewer"); val peanuts = game("b", "dev.nxnative.android.peanuts"); val unknown = game("c", "some.other.app"); val plain = game("d", null); val picked = game("e", "app.hearth.skewer")
        val vm = hearth(AppData(
            settings = library(File(dir)).settings.copy(romRoot = ""),
            systems = listOf(SystemCfg("switch", "Nintendo Switch", dir, listOf("nup"), "peanuts", catalogId = "switch")),
            games = mapOf("switch" to listOf(skewer, peanuts, unknown, plain, picked)),
            meta = mapOf("e" to GameMeta(emulatorId = "peanuts")),
        ))
        assertEquals(listOf("skewer", "peanuts", "peanuts", "peanuts", "peanuts"), listOf(skewer, peanuts, unknown, plain, picked).map { vm.emulatorFor(it)?.id })
    }

    /** By itself Hearth looks for a new version at most once a day. */
    @Test fun updateOnceADay() {
        val h = 3600_000L
        assertTrue("never looked", Updater.due(0, 1000 * h)); assertFalse(Updater.due(1000 * h, 1023 * h)); assertTrue(Updater.due(1000 * h, 1024 * h))
        assertTrue("the clock was set back", Updater.due(1000 * h, 900 * h))
    }

    /** The update dialog shows the first three points of the newest version, one line each, and the warning before them. */
    @Test fun changelogFitsTheDialog() {
        val log = File("../CHANGELOG.md").readText()
        val text = log.split(Regex("(?m)^## "))[1]
        val notes = app.hearth.home.ui.firelight.fireUpdateNotes(text.substringAfter('\n'))
        assertEquals(3, notes.lines.size)
        notes.lines.forEach { assertTrue("too long for one line: $it", it.length <= 54) }
        assertTrue(notes.warning.orEmpty().startsWith("Make a backup first"))
        val read = app.hearth.home.ui.firelight.fireUpdateNotes(Updater.changes(log, "0.3.0-rc15")!!, 20).lines
        assertTrue("$read", read.any { it.startsWith("Switch: Hearth finds the .nutshell files") })
        assertTrue("the installed version is in it", Updater.changes(log, Regex("\"VERSION_NAME\"\\) \\?: \"([^\"]+)").find(File("build.gradle.kts").readText())!!.groupValues[1]) != null)
        assertEquals("nothing is made up", null, Updater.changes(log, "0.0.1"))
    }

    @Test fun tourSaysWhatATapDoes() {
        val select = "Tap a game to select it, tap it again to play"; val play = "Tap a game to play it"; val open = "Tap a game to open it"
        fun says(s: Settings, upright: Boolean = false) = app.hearth.home.ui.tapSays(s, upright)
        assertEquals(select, says(Settings())); assertEquals(select, says(Settings(gameGrid = true))); assertEquals(play, says(Settings(gameCards = true)))
        assertEquals(open, says(Settings(gameStyle = 1, gamePageFirst = true))); assertEquals(play, says(Settings(gameStyle = 1, gamePageFirst = false)))
        assertEquals(play, says(Settings(gameStyle = 1, gamePageFirst = true), upright = true))
    }

    /** The setup opened again from Settings: nothing changes by opening it, and B on its first step goes back. */
    @Test fun setupAgain() {
        val roms = File(inner, "Hearth/Roms"); file(roms, "snes/one.sfc")
        val vm = hearth(library(roms)); val before = vm.data.value
        vm.open(Screen.Settings); vm.runSetupAgain()
        assertEquals(Screen.FirstRun, vm.current); vm.firstRunStep = 1
        vm.back(); assertEquals(Screen.FirstRun, vm.current); assertEquals(0, vm.firstRunStep)
        vm.back(); assertEquals(Screen.Settings, vm.current)
        assertEquals(before.games, vm.data.value.games); assertEquals(before.meta, vm.data.value.meta); assertEquals(before.settings, vm.data.value.settings)
        assertTrue(vm.data.value.settings.firstRunDone)
    }

    /** Back at once from Cauldron says nothing; from another emulator it says what to do, also when Cauldron was used in between. */
    @Test fun backSoonFromCauldronIsQuiet() {
        val vm = hearth(AppData()); fun emu(id: String) = vm.allEmulators().first { it.id == id }
        vm.gameStarted(emu("cauldron")); vm.cameBack(); assertNull(vm.toast)
        vm.gameStarted(emu("peanuts")); vm.gameStarted(emu("cauldron")); vm.cameBack(); assertNull(vm.toast)
        vm.gameStarted(emu("peanuts")); vm.cameBack(); assertTrue(vm.toast.orEmpty().startsWith("Didn't it work?"))
    }

    /** A download tells how far it is, and says nothing about it when the server names no size. */
    @Test fun downloadsTellHowFarTheyAre() {
        val body = ByteArray(300_000) { it.toByte() }
        fun fetch(length: Boolean): List<Float?> {
            val server = java.net.ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"))
            val answer = kotlin.concurrent.thread {
                server.accept().use { s ->
                    val r = s.getInputStream().bufferedReader()
                    while (!r.readLine().isNullOrEmpty()) { /* the request's lines */ }
                    val o = s.getOutputStream()
                    o.write(("HTTP/1.1 200 OK\r\n" + (if (length) "Content-Length: " + body.size + "\r\n" else "") + "Connection: close\r\n\r\n").toByteArray())
                    o.write(body); o.flush()
                }
            }
            val heard = mutableListOf<Float?>()
            val dest = File.createTempFile("download", ".bin")
            Net.testAnswer = null
            Net.download("http://127.0.0.1:" + server.localPort + "/a.apk", dest) { heard += it }
            answer.join(5000); server.close()
            assertTrue("the whole file arrived", dest.readBytes().contentEquals(body)); dest.delete()
            return heard
        }
        val known = fetch(true)
        assertEquals(0f, known.first()); assertEquals(1f, known.last())
        assertTrue("it only grows", known.filterNotNull().zipWithNext().all { (a, b) -> b > a })
        assertEquals("no size, no number", listOf<Float?>(null), fetch(false))
    }

    /** Android's start screen has the background of the theme chosen in Hearth. */
    @Test fun startScreenFollowsTheTheme() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        fun bg(mode: ThemeMode): Int {
            val a = android.view.ContextThemeWrapper(context, app.hearth.home.ui.startTheme(mode)).obtainStyledAttributes(intArrayOf(android.R.attr.windowSplashScreenBackground))
            return a.getColor(0, 0).also { a.recycle() }
        }
        assertEquals(0xFF140B08.toInt(), bg(ThemeMode.DARK))
        assertEquals(0xFF000000.toInt(), bg(ThemeMode.AMOLED))
        assertEquals(0xFFF4EBE1.toInt(), bg(ThemeMode.LIGHT))
        assertTrue("by day or by night", bg(ThemeMode.SYSTEM) in listOf(0xFFF4EBE1.toInt(), 0xFF140B08.toInt()))
    }

    private fun release(tag: String, vararg apks: String = arrayOf("Hearth-$tag.apk", "Hearth-${tag}_QAM.apk"), pre: Boolean = '-' in tag, draft: Boolean = false, repo: String = "r/r") =
        """{"tag_name":"$tag","prerelease":$pre,"draft":$draft,"assets":[${apks.joinToString(",") { """{"name":"$it","size":5,"browser_download_url":"https://github.com/$repo/releases/download/$tag/$it"}""" }}]}"""

    /** The order GitHub really answers in: for the releases of one day rc9, rc8, rc7, rc10. The check has to find rc10, and later the finished version. */
    @Test fun theNewestReleaseIsFoundInAnyOrder() {
        fun of(vararg r: String) = r.map { kotlinx.serialization.json.Json.parseToJsonElement(it) as kotlinx.serialization.json.JsonObject }
        fun tag(r: kotlinx.serialization.json.JsonObject?) = (r?.get("tag_name") as? kotlinx.serialization.json.JsonPrimitive)?.content
        fun newest(vararg tags: String) = tag(Updater.newest(of(*tags.map { release(it) }.toTypedArray())))
        assertEquals("one day", "v0.3.0-rc10", newest("v0.3.0-rc9", "v0.3.0-rc8", "v0.3.0-rc7", "v0.3.0-rc10", "v0.2.2"))
        // as GitHub answered on 30 December 2026
        assertEquals("v0.3.0-rc23", newest("v0.3.0-rc23", "v0.3.0-rc22", "v0.3.0-rc13", "v0.3.0-rc12", "v0.3.0-rc9", "v0.3.0-rc8", "v0.3.0-rc11", "v0.3.0-rc10", "v0.3.0-rc7", "v0.3.0-rc1", "v0.2.2", "latest-debug", "v0.2.1"))
        assertEquals("a test version finds the finished one", "v0.3.0", newest("v0.3.0-rc9", "v0.3.0-rc10", "v0.3.0"))
        assertEquals("v0.3.1-rc1", newest("v0.3.0", "v0.3.1-rc1", "latest-debug"))
        assertNull(newest("latest-debug"))
        assertEquals("without an APK it is passed over", "v0.3.0-rc9", tag(Updater.newest(of(release("v0.3.0-rc10", "notes.txt"), release("v0.3.0-rc9")))))
        assertEquals("only the APK of the other edition", "v0.3.0-rc9", tag(Updater.newest(of(release("v0.3.0-rc10", if (BuildConfig.QAM) "Hearth.apk" else "Hearth_QAM.apk"), release("v0.3.0-rc9")))))
        assertEquals("a draft", "v0.3.0-rc9", tag(Updater.newest(of(release("v0.3.0-rc10", draft = true), release("v0.3.0-rc9")))))
        assertEquals("test versions off", "v0.2.2", tag(Updater.newest(of(release("v0.3.0-rc10"), release("v0.2.2"), release("v0.2.1")), tests = false)))
        assertTrue(Updater.isNewer("v0.3.0-rc10", "0.3.0-rc9")); assertTrue(Updater.isNewer("v0.3.0", "0.3.0-rc10"))
        for (old in listOf("v0.3.0-rc9", "v0.3.0-rc10", "v0.2.2")) assertFalse("never an older one: $old", Updater.isNewer(old, "0.3.0-rc10"))
        assertFalse(Updater.isNewer("v0.3.0-rc99", "0.3.0"))
    }

    /** "Include pre-releases" is on at first with a test version installed; what the player sets counts from then on, whatever is installed. */
    @Test fun testVersionsAreOnForATestVersion() {
        assertTrue(Updater.testVersions(on = false, set = false, installed = "0.3.0-rc24")); assertFalse(Updater.testVersions(false, false, "0.3.0")); assertFalse(Updater.testVersions(false, false, "0.3.0-debug"))
        assertFalse("switched off", Updater.testVersions(false, true, "0.3.0-rc24")); assertTrue("switched on", Updater.testVersions(true, true, "0.3.0")); assertTrue("on from before", Updater.testVersions(true, false, "0.3.0"))
        val vm = hearth(AppData(settings = Settings(firstRunDone = true, tourDone = true, animations = false, uiSounds = false, autoUpdate = false, weeklyBackup = false)))
        val test = Updater.isTest(BuildConfig.VERSION_NAME)
        assertEquals(test, vm.testVersions())
        vm.setTestVersions(false); assertFalse(vm.testVersions()); assertFalse(AppViewModel(org.robolectric.RuntimeEnvironment.getApplication()).testVersions())
        vm.setTestVersions(true); assertTrue(vm.testVersions()); assertTrue(vm.data.value.settings.prerelease)
    }

    /** Cauldron and Skewer: the highest version. Every other project: the first release with an APK, as always. */
    @Test fun installingTakesTheHighestVersionOfOurOwn() {
        fun first(repo: String, prefix: String?, name: String): String {
            Net.testAnswer = { _ -> ("[" + listOf(release("v0.3.0-rc11", "notes.txt", repo = repo), release("v0.3.0-rc9", "$name-9.apk", repo = repo), release("v0.3.0-rc8", "$name-8.apk", repo = repo),
                release("latest-debug", "$name-debug.apk", repo = repo), release("v0.3.0-rc10", "$name-10.apk", repo = repo)).joinToString(",") + "]").toByteArray() }
            return Installer.release(repo, prefix).tag
        }
        assertEquals("v0.3.0-rc10", first("robsretroroom/cauldron_emulator", "Cauldron", "Cauldron")); assertEquals("v0.3.0-rc10", first("robsretroroom/skewer_native", "Skewer", "Skewer"))
        assertEquals("v0.3.0-rc9", first("flyinghead/flycast", null, "flycast"))
    }

    /** The Hearth folder is on the internal storage and only the games are on the card: when it comes back Hearth notices by itself, says nothing, and nothing is lost. */
    @Test fun cardWithOnlyTheGamesComesBack() {
        val roms = File(card, "Games"); file(roms, "snes/one.sfc"); file(roms, "snes/two.sfc"); Suite.ensure(File(inner, "Hearth"), roms.path)
        val out = File(tmp.root, "out"); val lib = library(roms)
        val vm = hearth(lib.copy(settings = lib.settings.copy(suiteFolder = File(inner, "Hearth").path))) { card.renameTo(out); storages(false) }
        val said = mutableListOf<String>()
        pass(50, vm, said); vm.rescan(); pass(3, vm, said); said.remove("Scan finished")
        assertFalse(vm.suiteMissing); assertEquals(listOf("one"), vm.data.value.games["snes"]!!.map { it.title }); assertEquals(7, vm.data.value.meta.values.single().plays)
        vm.hostStopped = true; out.renameTo(card); storages(true); pass(20, vm, said)
        assertEquals("not behind a game", 1, vm.data.value.games["snes"]!!.size)
        vm.hostStopped = false; androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        repeat(20) { if (vm.data.value.games["snes"]!!.size < 2) pass(1, vm, said) }
        assertEquals(setOf("one", "two"), vm.data.value.games["snes"]!!.map { it.title }.toSet())
        assertTrue("favorites and times played stay", vm.data.value.meta.values.any { it.favorite && it.plays == 7 })
        assertEquals("not a word", emptyList<String>(), said)
        vm.stopFetch()
    }

    /** The Starting picture stays while a slow app opens, and goes when nothing opens or the app closes itself. */
    @Test fun startingStaysUntilTheGameHasTheScreen() {
        fun took(vararg steps: Pair<Long, Pair<Boolean, Boolean>>): Long = kotlinx.coroutines.runBlocking {
            val host = kotlinx.coroutines.flow.MutableStateFlow(false to true)
            val play = launch { for ((ms, v) in steps) { kotlinx.coroutines.delay(ms); host.value = v } }
            val t = System.nanoTime()
            untilTakenOver(host, quick = 300)
            ((System.nanoTime() - t) / 1_000_000).also { play.cancel() }
        }
        assertTrue("nothing opened", took() in 250..700)
        assertTrue("a slow start is waited for", took(20L to (false to false), 700L to (true to false)) in 650..1300)
        assertTrue("the app closed itself", took(20L to (false to false), 200L to (false to true)) in 150..650)
        assertTrue("see-through first, in front for a moment, then the game", took(20L to (false to false), 200L to (false to true), 100L to (false to false), 600L to (true to false)) in 850..1500)
        assertTrue("Cauldron asks something over it, then Cancel", took(20L to (false to false), 1500L to (false to true)) in 1450..2300)
    }
}
