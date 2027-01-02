package app.hearth.home

import org.robolectric.RobolectricTestRunner
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** There is one library in memory for the whole app, and nobody writes an old one over it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class StoreTest {
    @get:org.junit.Rule(order = -1) val quickClock = QuickClock()
    @get:org.junit.Rule(order = -2) val freshFrames = FreshFrames()
    private val context get() = org.robolectric.RuntimeEnvironment.getApplication()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val file get() = File(context.filesDir, "appdata.json")
    private fun disk() = json.decodeFromString<AppData>(file.readText())
    private fun put(d: AppData) { file.writeText(json.encodeToString(d)); Store.forget() }

    @Before fun fresh() = Store.forget()
    @After fun end() = Store.forget()

    @Test fun everyoneGetsTheSame() {
        put(AppData(meta = mapOf("a" to GameMeta(plays = 3))))
        val s = Store.of(context)
        assertSame(s, Store.of(context.applicationContext))
        assertSame("two ViewModels, one library", AppViewModel(context).store, AppViewModel(context).store)
        assertSame(s, AppViewModel(context).store)
        assertEquals(3, s.state.value.meta["a"]?.plays)
    }

    /** Asked for from many sides at once, as when Roost and Hearth start together. */
    @Test fun askedForAtOnce() {
        put(AppData(meta = mapOf("a" to GameMeta(plays = 3))))
        val got = java.util.Collections.synchronizedList(mutableListOf<Store>())
        val go = java.util.concurrent.CountDownLatch(1)
        val all = (1..16).map { Thread { go.await(); got += Store.of(context) }.apply { start() } }
        go.countDown(); all.forEach { it.join() }
        assertEquals(1, got.distinctBy { System.identityHashCode(it) }.size)
    }

    /** What two sides change in turn is all there, in memory and on the disk. Before, the second Store put its old library over it. */
    @Test fun nobodyWritesAnOldLibrary() {
        put(AppData(meta = (1..50).associate { "g$it" to GameMeta(plays = it) }))
        val a = AppViewModel(context); val b = Store.of(context)
        a.editMeta("g1") { it.copy(favorite = true) }
        b.update { d -> d.copy(meta = d.meta + ("g2" to d.meta["g2"]!!.copy(plays = 99))) }
        assertTrue(b.saveNow())
        a.editMeta("g3") { it.copy(hidden = true) }
        assertTrue(a.store.saveNow())
        val threads = (1..8).map { n -> Thread { repeat(20) { i -> (if (n % 2 == 0) a.store else Store.of(context)).update { d -> d.copy(meta = d.meta + ("$n-$i" to GameMeta())) }; if (i % 5 == 0) Store.of(context).saveNow() } }.apply { start() } }
        threads.forEach { it.join() }; b.saveNow()
        for (d in listOf(a.data.value, disk())) {
            assertTrue(d.meta["g1"]!!.favorite); assertEquals(99, d.meta["g2"]!!.plays); assertTrue(d.meta["g3"]!!.hidden)
            assertEquals(50 + 160, d.meta.size); assertEquals(50, d.meta["g50"]!!.plays)
        }
    }

    /** The file looks as before: what an older Hearth wrote is read, and written back it is the same. */
    @Test fun theFileStaysAsItWas() {
        val d = AppData(settings = Settings(romRoot = "/x", gameStyle = 1), systems = listOf(SystemCfg("snes", "SNES", "/x/snes", listOf("sfc"), "x", catalogId = "snes")), meta = mapOf("a" to GameMeta(plays = 2)))
        put(d); val before = file.readText()
        val s = Store.of(context); s.update { it.copy(meta = it.meta + ("b" to GameMeta())) }; s.saveNow(); s.update { it.copy(meta = it.meta - "b") }; s.saveNow()
        assertEquals(before, file.readText())
    }

    /** The source: only the Store itself makes one. */
    @Test fun nobodyMakesItsOwn() {
        val own = File("src/main/kotlin").walk().filter { it.extension == "kt" && it.name != "Store.kt" }.filter { Regex("""(?<![\w.])Store\(""").containsMatchIn(it.readText()) || "appdata.json" in it.readText() }.map { it.name }.toList()
        assertEquals(emptyList<String>(), own)
    }
}
