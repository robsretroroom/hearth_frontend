package app.hearth.home

import android.content.Intent
import android.view.KeyEvent
import androidx.lifecycle.ViewModelProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** What a crash leaves, the page that tells it, and the buttons whose press began in another app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CrashTest {
    @get:Rule(order = -2) val freshFrames = FreshFrames()
    @get:Rule(order = -1) val quickClock = QuickClock()
    private val app get() = org.robolectric.RuntimeEnvironment.getApplication()
    private val library get() = File(app.filesDir, "appdata.json")
    private val note get() = File(app.filesDir, "crash.txt")
    private val look get() = File(app.dataDir, "shared_prefs/shared-look.xml")
    private val usual = Thread.getDefaultUncaughtExceptionHandler()
    private var handedOn = 0

    @Before fun setUp() {
        Store.forget(); Crash.told(app); handedOn = 0
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("storage")
        shadowOf(app.getSystemService(android.app.AppOpsManager::class.java)).setMode("android:manage_external_storage", android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_IGNORED)
        Net.testOnline = false; Net.testAnswer = { throw java.io.IOException("no internet in the tests") }
        // what Android does with a crash, here it is only counted
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> handedOn++ }
        Crash.watch(app)
    }
    @After fun tearDown() { Thread.setDefaultUncaughtExceptionHandler(usual); Crash.told(app); Store.forget(); Net.testAnswer = null; Net.testOnline = null }

    private fun crash(e: Throwable = IllegalStateException("something")) { Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(Thread.currentThread(), e) }
    private fun pass(n: Int = 15) = repeat(n) { shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)); Thread.sleep(5) }
    private fun data(s: Settings = Settings()) = AppData(settings = s.copy(firstRunDone = true, tourDone = true, qamTourDone = true, tipArtDone = true, tipEmuDone = true, ratioMigrated = true, animations = false, uiSounds = false, autoUpdate = false, autoCover = false, weeklyBackup = false, openAt = 0))
    private fun put(d: AppData) { library.writeText(kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(AppData.serializer(), d)); Store.forget() }
    private fun open() = Robolectric.buildActivity(MainActivity::class.java).setup().also { pass() }
    private fun MainActivity.key(code: Int, vararg actions: Int = intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP), flags: Int = 0) {
        for (k in actions) dispatchKeyEvent(KeyEvent(0, 0, k, code, 0, 0, 0, 0, flags)); pass()
    }
    /** Whether Hearth itself is loaded: nobody made its view model otherwise. */
    private fun MainActivity.loaded(): Boolean = ViewModelProvider(this, object : ViewModelProvider.Factory {
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T = throw NoSuchElementException()
    }).let { p -> runCatching { p[AppViewModel::class.java] }.isSuccess }
    private val b = KeyEvent.KEYCODE_BUTTON_B
    private val a = KeyEvent.KEYCODE_BUTTON_A

    @Test fun aCrashLeavesOnlyItsDetails() {
        put(data()); Store.of(app); pass()
        fun all() = app.filesDir.walk().filter { it.isFile }.associate { it.name to it.readText() } + app.dataDir.walk().filter { it.isFile }.associate { it.path to it.lastModified() }.mapValues { "" }
        val before = all(); crash()
        assertEquals("handed on to Android", 1, handedOn)
        val after = all(); assertEquals(setOf("crash.txt", note.path), after.keys - before.keys); assertEquals("everything else is as it was", before, after - "crash.txt" - note.path)
        val text = Crash.waiting(app)!!.details
        assertTrue(text, text.startsWith("Hearth " + BuildConfig.VERSION_NAME) && "java.lang.IllegalStateException: something" in text && "CrashTest" in text)
    }

    @Test fun noKeysAndNoAddresses() {
        put(data(Settings(steamGridKey = "abcSECRETkey", ssUser = "paulsname", ssPass = "hunter2"))); Store.of(app)
        crash(RuntimeException("GET https://api.screenscraper.fr/api2/jeu.php?ssid=paulsname&sspassword=hunter2 failed", java.io.IOException("Unable to resolve host \"www.steamgriddb.com\", key=abcSECRETkey, Authorization: Bearer 0123456789abcdef0123, user paulsname, api.igdb.com/v4/games?x=1")))
        val t = Crash.waiting(app)!!.details
        for (w in listOf("http", "screenscraper", "steamgriddb", "igdb.com", "abcSECRETkey", "hunter2", "paulsname", "0123456789abcdef")) assertFalse("$w in $t", w in t)
        assertTrue(t, "java.lang.RuntimeException" in t && "Caused by: java.io.IOException" in t && "app.hearth.home.CrashTest" in t)
        assertEquals("what a file held stays out", "Unexpected JSON token at offset 12", Crash.clean("Unexpected JSON token at offset 12JSON input: {\"steamGridKey\":\"x\"}"))
        assertEquals("a class is no address", "java.io.File at app.hearth.home.Store", Crash.clean("java.io.File at app.hearth.home.Store"))
        assertEquals("\"password\":(left out)", Crash.clean("\"password\":\"a b\""))
    }

    /** With a broken settings file and a broken library, both untouched. Dark, the default accent and A. */
    @Test fun nothingThatCouldBeBroken() {
        library.writeText("{\"settings\":{\"theme\":"); look.parentFile!!.mkdirs(); look.writeText("<map><string name=\"theme"); Store.forget()
        crash()
        val l = Crash.look(app); assertEquals(listOf(ThemeMode.DARK, Settings().accent, false, ""), listOf(l.theme, l.accent, l.swapped, l.letter))
        val c = open(); assertFalse("nothing is loaded", c.get().loaded()); assertEquals("{\"settings\":{\"theme\":", library.readText())
        assertEquals("the library is not touched", setOf("appdata.json", "crash.txt"), app.filesDir.listFiles()!!.filter { it.isFile }.map { it.name }.toSet())
        c.pause().stop().destroy()
    }

    @Test fun eachPartOfTheLookOnItsOwn() {
        fun set(f: android.content.SharedPreferences.Editor.() -> Unit) { ThemeShare.prefs(app).edit().clear().apply(f).commit() }
        fun l() = Crash.look(app).let { listOf(it.theme, it.accent, it.swapped, it.letter) }
        set { putString("theme", "LIGHT"); putInt("accent", 6); putBoolean("swapped", true); putString("letter", "B") }; assertEquals(listOf(ThemeMode.LIGHT, 6, true, "B"), l())
        set { putInt("theme", 3); putInt("accent", 6) }; assertEquals(listOf(ThemeMode.DARK, 6, false, ""), l())
        set { putString("theme", "AMOLED"); putString("accent", "red"); putBoolean("swapped", true); putString("letter", "B") }; assertEquals(listOf(ThemeMode.AMOLED, Settings().accent, true, "B"), l())
        set { putInt("accent", 99); putString("swapped", "x"); putString("letter", "B") }; assertEquals("the button and its letter together", listOf(ThemeMode.DARK, Settings().accent, false, ""), l())
        set { }; assertEquals(listOf(ThemeMode.DARK, Settings().accent, false, ""), l())
    }

    /** Once for each crash, and only for a crash: without the file, as after an update, "Force stop" or when Android ended Hearth, Hearth opens as always. */
    @Test fun onceForEachCrash() {
        put(data()); val first = open(); assertTrue("no crash, no page", first.get().loaded()); first.pause().stop().destroy(); Store.forget()
        crash(); val c = open(); assertFalse(c.get().loaded()); assertNotNull(Crash.waiting(app))
        pass(200); assertFalse("it waits", c.get().loaded())
        // Home pressed again, and away and back: the page stays
        c.newIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)); c.pause().stop().start().resume(); pass(); assertFalse(c.get().loaded())
        c.get().key(b); assertTrue("B goes on", c.get().loaded()); assertNull(Crash.waiting(app)); c.pause().stop().destroy(); Store.forget()
        val again = open(); assertTrue("told once", again.get().loaded()); again.pause().stop().destroy()
    }

    /** "Continue" with A, and a crash right after it: the page is back, and again it waits. */
    @Test fun aCrashAfterContinue() {
        put(data()); crash(IllegalStateException("one"))
        for (n in listOf("one", "two", "three")) {
            val c = open(); assertFalse(c.get().loaded()); assertTrue(n in Crash.waiting(app)!!.details)
            c.get().key(a); assertTrue("A on Continue", c.get().loaded()); assertNull(Crash.waiting(app))
            crash(IllegalStateException(mapOf("one" to "two", "two" to "three").getOrDefault(n, "four"))); c.pause().stop().destroy(); Store.forget()
        }
        assertTrue("four" in Crash.waiting(app)!!.details)
    }

    /** The page itself crashed: the next one is drawn by Android alone, and does the same. */
    @Test fun aCrashOnThePage() {
        put(data()); crash(); val c = open(); assertTrue(Crash.onPage)
        // a new process: the first crash's file is there, and now the page crashes
        Crash.told(app); Crash.onPage = true; crash(IllegalStateException("the page")); c.pause().stop().destroy()
        assertTrue(Crash.waiting(app)!!.plain)
        val d = open(); val box = (d.get().findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0) as android.widget.LinearLayout)
        val words = (0 until box.childCount).map { (box.getChildAt(it) as android.widget.TextView).text.toString() }
        assertEquals(listOf("Hearth stopped", "Something went wrong the last time. Your games and settings are safe.", "Continue", "Copy details"), words)
        box.getChildAt(3).performClick(); assertTrue("the page" in clip()); assertFalse(d.get().loaded())
        box.getChildAt(2).performClick(); pass(); assertTrue(d.get().loaded()); assertNull(Crash.waiting(app)); d.pause().stop().destroy()
    }
    private fun clip() = app.getSystemService(android.content.ClipboardManager::class.java).primaryClip!!.getItemAt(0).text.toString()

    /** While the page is open the other apps get their answers, and a game starts for Roost. */
    @Test fun neverInTheWay() {
        val rom = File(app.filesDir, "chrono.sfc").apply { writeText("x") }; shadowOf(app.packageManager).installPackage(android.content.pm.PackageInfo().apply { packageName = "app.hearth.cauldron"; applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = "app.hearth.cauldron"; name = packageName } })
        put(data(Settings(theme = ThemeMode.AMOLED, accent = 3)).copy(systems = listOf(SystemCfg("snes", "SNES", app.filesDir.path, listOf("sfc"), "cauldron", catalogId = "snes")), games = mapOf("snes" to listOf(GameEntry("chrono", "snes", "Chrono Trigger", rom.path)))))
        crash(); val c = open(); assertFalse(c.get().loaded())
        val p = Robolectric.setupContentProvider(ThemeProvider::class.java, app.packageName + ".theme")
        p.query(android.net.Uri.parse("content://" + app.packageName + ".theme/current"), null, null, null, null)!!.use { q -> assertTrue(q.moveToFirst()); assertEquals("amoled", q.getString(q.getColumnIndexOrThrow("mode"))) }
        Roost.again(); Roost.help.value = null; generateSequence { shadowOf(app).nextStartedActivity }.toList()
        val r = Robolectric.buildActivity(RoostStartActivity::class.java, Intent().setData(android.net.Uri.fromParts("game", "chrono", null))).create()
        for (i in 1..300) { if (r.get().isFinishing) break; pass(1); Thread.sleep(5) }
        val started = generateSequence { shadowOf(app).nextStartedActivity }.toList()
        assertEquals("$started", listOf("app.hearth.cauldron"), started.map { it.`package` ?: it.component?.packageName })
        assertFalse("the page is still there", c.get().loaded()); assertNotNull(Crash.waiting(app)); c.pause().stop().destroy()
    }

    /** "Copy details" puts them into the clipboard, and nowhere else. */
    @Test fun copyDetails() {
        put(data()); crash(); val c = open()
        c.get().key(KeyEvent.KEYCODE_DPAD_RIGHT); c.get().key(a); assertEquals(Crash.waiting(app)!!.details, clip()); assertFalse(c.get().loaded())
        c.pause().stop().destroy()
    }

    // ---- a press counts only where it began

    @Test fun aPressThatBeganElsewhere() {
        put(data()); val c = open(); val vm = ViewModelProvider(c.get())[AppViewModel::class.java]
        fun on(s: Screen) { vm.open(s); pass() }
        on(Screen.Apps); val apps = vm.current
        c.get().key(b, KeyEvent.ACTION_UP); assertEquals("up without down: an app was closed with it", apps, vm.current)
        c.get().key(b); assertTrue("a whole press goes back", vm.current != apps)
        on(Screen.Apps); c.get().key(b, KeyEvent.ACTION_DOWN); c.pause(); pass(); c.resume(); pass(); c.get().key(b, KeyEvent.ACTION_UP); assertEquals("down here, away, and up: forgotten", Screen.Apps, vm.current)
        c.get().key(b, KeyEvent.ACTION_DOWN); c.get().key(b, KeyEvent.ACTION_UP, flags = KeyEvent.FLAG_CANCELED); assertEquals("Android took it back", Screen.Apps, vm.current)
        // A: the same
        val was = vm.current; c.get().key(a, KeyEvent.ACTION_DOWN); c.pause(); pass(); c.resume(); pass(); c.get().key(a, KeyEvent.ACTION_UP); assertEquals(was, vm.current); assertNull(vm.dialog)
        // over the quick menu, in a window and on a platform
        vm.dialog = Dlg.About; pass(); c.get().key(b, KeyEvent.ACTION_UP); assertEquals(Dlg.About, vm.dialog); c.get().key(b); assertNull(vm.dialog)
        vm.qam = true; val open = vm.qam; c.get().dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, b)); assertEquals("the quick menu on its way", open, vm.qam)
        c.pause().stop().destroy()
    }
}
