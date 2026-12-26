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

/** Pictures are never lost (docs/FIRELIGHT.md): stopped while writing, broken files, lost entries, no internet, two searches at once, removed ones. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PicturesTest {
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
}
