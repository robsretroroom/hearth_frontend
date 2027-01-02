package app.hearth.home

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.content.pm.SigningInfo
import android.net.Uri
import android.os.Bundle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileNotFoundException

/** What Roost, the lockscreen, gets from Hearth, and how a game starts for it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class RoostTest {
    @get:org.junit.Rule(order = -1) val quickClock = QuickClock()
    @get:org.junit.Rule(order = -2) val freshFrames = FreshFrames()
    @get:Rule val tmp = TemporaryFolder()
    private val context get() = org.robolectric.RuntimeEnvironment.getApplication()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val saved get() = File(context.filesDir, "appdata.json")
    private val roostKey = Signature("0a0b0c")
    private val before = Suite.storages
    private lateinit var provider: RoostProvider

    @Before fun setUp() {
        Store.forget(); Roost.again(); Roost.help.value = null
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("storage"); access(false)
        Suite.storages = { listOf(Suite.Storage("primary", "Internal storage", tmp.root)) }
        Net.testOnline = false; Net.testAnswer = { throw java.io.IOException("no internet in the tests") }
        Roost.trusted = java.security.MessageDigest.getInstance("SHA-256").digest(roostKey.toByteArray()).joinToString("") { "%02x".format(it) }
        install("app.hearth.roost", roostKey); install("app.hearth.cauldron"); install("app.hearth.skewer"); install("com.retroarch.aarch64")
        provider = Robolectric.setupContentProvider(RoostProvider::class.java, context.packageName + ".roost")
        ask("app.hearth.roost")
    }
    private val open = mutableListOf<AppViewModel>()
    /** Hearth's screens, open. */
    private fun hearth() = AppViewModel(context).also { vm -> open += vm; vm.refreshApps(); wait("the apps") { vm.emuChecked && !vm.splash } }
    private fun close() { open.forEach { it.viewModelScope.cancel() }; open.clear() }

    @After fun tearDown() { close(); Store.forget(); Roost.trusted = Roost.KEY; Roost.again(); Roost.help.value = null; Suite.storages = before; Net.testAnswer = null; Net.testOnline = null }

    private fun install(pkg: String, key: Signature = Signature("ffff"), version: String? = null) = shadowOf(context.packageManager).installPackage(PackageInfo().apply {
        packageName = pkg; versionName = version
        applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = pkg; name = pkg }
        signingInfo = org.robolectric.shadow.api.Shadow.newInstanceOf(SigningInfo::class.java).also { shadowOf(it).setSignatures(arrayOf(key)) }
    })
    private fun ask(pkg: String?) = shadowOf(provider as android.content.ContentProvider).setCallingPackage(pkg)
    private fun last(): Bundle? = provider.call("last", null, null)
    private fun file(name: String, text: String = name) = File(tmp.root, name).apply { parentFile!!.mkdirs(); writeText(text) }
    private fun wait(what: String, done: () -> Boolean) {
        repeat(500) { shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20)); androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications(); if (done()) return; Thread.sleep(10) }
        throw AssertionError("still waiting for $what")
    }

    private fun library(change: (AppData) -> AppData = { it }): AppData {
        fun g(id: String, sys: String, title: String, ext: String, more: (GameEntry) -> GameEntry = { it }) = more(GameEntry(id, sys, title, file("$sys/$id.$ext").path))
        return change(AppData(
            settings = Settings(theme = ThemeMode.AMOLED, accent = 3, uiVolume = 35, firstRunDone = true, tourDone = true, qamTourDone = true, tipArtDone = true, tipEmuDone = true, ratioMigrated = true, animations = false, uiSounds = true, autoUpdate = false, autoCover = false, weeklyBackup = false,
                lastGameId = "chrono", lastSystemId = "snes"),
            systems = listOf(SystemCfg("snes", "Super Nintendo", File(tmp.root, "snes").path, listOf("sfc"), "cauldron", catalogId = "snes"), SystemCfg("switch", "Switch", File(tmp.root, "switch").path, listOf("nsp"), "skewer", catalogId = "switch"),
                SystemCfg("dos", "DOS", File(tmp.root, "dos").path, listOf("zip"), "retroarch"), SystemCfg("android", "Android", "", emptyList(), "", catalogId = "android")),
            games = mapOf("snes" to listOf(g("chrono", "snes", "chrono_trigger_us", "sfc"), g("metroid", "snes", "Super Metroid", "sfc"), g("secret", "snes", "Secret", "sfc")), "switch" to listOf(g("kart", "switch", "Kart", "nsp"))),
            meta = mapOf(
                "chrono" to GameMeta(titleOverride = "Chrono Trigger", plays = 4, lastPlayed = 1000, cover = file("pics/c.png", "the cover").path, hero = file("pics/h.png", "the artwork").path),
                "secret" to GameMeta(hidden = true, plays = 2, cover = file("pics/s.png").path), "kart" to GameMeta(plays = 1, cover = file("pics/k.png").path), "metroid" to GameMeta(favorite = true),
            ),
        ))
    }
    private fun put(d: AppData) { saved.writeText(json.encodeToString(d)); Store.forget(); Roost.again() }
    private fun disk() = json.decodeFromString<AppData>(saved.readText())
    private fun read(address: String?) = java.io.FileInputStream(provider.openFile(Uri.parse(address), "r")!!.fileDescriptor).readBytes().decodeToString()

    /** Presses "play" and gives back what was started, in order. */
    private fun press(b: Bundle): List<Intent> = send(shadowOf(b.getParcelable("play", android.app.PendingIntent::class.java)!!).savedIntent)
    private fun send(i: Intent): List<Intent> {
        val c = Robolectric.buildActivity(RoostStartActivity::class.java, i).create()
        wait("the small screen to go") { c.get().isFinishing }
        return started()
    }
    private fun started(): List<Intent> = generateSequence { shadowOf(context).nextStartedActivity }.toList()
    private fun Intent.texts() = extras?.keySet().orEmpty().associateWith { getStringExtra(it) }

    @Test fun theGamePlayedLast() {
        put(library()); val b = last()!!
        assertEquals(1, b.getInt("format")); assertEquals("chrono", b.getString("id")); assertEquals("the name shown on the card", "Chrono Trigger", b.getString("title"))
        assertEquals("Super Nintendo", b.getString("system")); assertEquals(1000L, b.getLong("lastPlayed"))
        assertTrue(b.getString("cover")!!.startsWith("content://" + context.packageName + ".roost/"))
        assertEquals("the cover", read(b.getString("cover"))); assertEquals("the artwork", read(b.getString("art")))
        assertEquals(setOf("app.hearth.cauldron", "app.hearth.skewer", "com.retroarch.aarch64"), b.getStringArrayList("packages")!!.toSet())
        val p = shadowOf(b.getParcelable("play", android.app.PendingIntent::class.java)!!)
        assertTrue("fixed", p.isImmutable); assertTrue(p.isActivity)
        assertEquals(ComponentName(context, RoostStartActivity::class.java), p.savedIntent.component)
        assertThrows(FileNotFoundException::class.java) { provider.openFile(Uri.parse(b.getString("cover")), "w") }
        assertNull(provider.call("all", null, null)); assertNull(provider.query(Roost.uri(context), null, null, null, null))
    }

    @Test fun whatIsMissingIsLeftOut() {
        put(library { d -> d.copy(meta = d.meta + ("chrono" to d.meta["chrono"]!!.copy(cover = "/gone.png", hero = null))) }); val b = last()!!
        assertFalse(b.containsKey("cover")); assertFalse(b.containsKey("art")); assertEquals("chrono", b.getString("id"))
        assertThrows(FileNotFoundException::class.java) { read(Roost.base(context).toString() + "/cover/chrono") }
        val i = press(b).single()
        assertEquals("roost", i.getStringExtra("hearthStart")); assertFalse(i.hasExtra("hearthCover")); assertFalse(i.hasExtra("hearthArt")); assertNull(i.clipData)
    }

    @Test fun hiddenOrNoGame() {
        put(library { d -> d.copy(settings = d.settings.copy(lastGameId = "secret")) }); assertTrue(last()!!.isEmpty)
        assertThrows("nor its cover", FileNotFoundException::class.java) { read(Roost.base(context).toString() + "/cover/secret") }
        put(library { d -> d.copy(settings = d.settings.copy(lastGameId = null)) }); assertTrue(last()!!.isEmpty)
        put(library { d -> d.copy(settings = d.settings.copy(lastGameId = "gone")) }); assertTrue(last()!!.isEmpty)
        put(AppData()); assertTrue(last()!!.isEmpty)
        // an emulator or an app that only a hidden game uses says nothing either
        install("com.hidden.app")
        put(library { d -> d.copy(games = d.games + ("android" to listOf(GameEntry("x", "android", "X", "app:com.hidden.app", 1, "com.hidden.app"))), meta = d.meta + ("x" to GameMeta(hidden = true))) })
        assertFalse("com.hidden.app" in last()!!.getStringArrayList("packages")!!)
    }

    @Test fun nobodyElseGetsAnything() {
        put(library()); val cover = last()!!.getString("cover")
        fun nothing(who: String) { assertNull(who, last()); assertThrows(who, FileNotFoundException::class.java) { read(cover) }; assertNull(provider.query(Uri.parse(cover), null, null, null, null)); assertNull(provider.getType(Uri.parse(cover))) }
        ask("com.other"); nothing("another app"); ask(null); nothing("nobody"); ask("app.hearth.cauldron"); nothing("not even the family"); ask(context.packageName); nothing("nor Hearth itself")
        ask("app.hearth.roost"); assertNotNull(last())
        Roost.trusted = Roost.KEY; nothing("the right name with another key")
        assertEquals("1ba226a2d2ddcc031c37c0dad70242ca5e18ee1cb13c9f6706a1316522666a03", Roost.KEY)
        shadowOf(context.packageManager).removePackage("app.hearth.roost"); nothing("not installed")
    }

    /** Android starts only the provider: it reads the disk and writes nothing. */
    @Test fun hearthIsNotRunning() {
        put(library()); val text = saved.readText(); val files = context.filesDir.list()!!.toSet()
        assertEquals("chrono", last()!!.getString("id")); read(last()!!.getString("cover")); Thread.sleep(700)
        assertEquals(text, saved.readText()); assertEquals(files, context.filesDir.list()!!.toSet())
        val i = press(last()!!).single()
        assertEquals("app.hearth.cauldron", i.component!!.packageName)
        assertEquals("on the disk at once", 5, disk().meta["chrono"]!!.plays)
    }

    /** The same start as Hearth's own Play, with Roost's three words on top. Only for Cauldron and Skewer, and only from Roost. */
    @Test fun theSameStartAsHearths() {
        for ((id, pkg) in listOf("chrono" to "app.hearth.cauldron", "kart" to "app.hearth.skewer")) {
            put(library { d -> d.copy(settings = d.settings.copy(lastGameId = id)) })
            val vm = hearth()
            started()
            vm.play(vm.gameById(id)!!); var own: Intent? = null
            wait("Hearth's start") { own = own ?: shadowOf(context).nextStartedActivity; own != null }
            for (k in listOf("hearthStart", "hearthCover", "hearthArt")) assertFalse("$id: $k only from Roost", own!!.hasExtra(k))
            assertNull(own!!.clipData); assertEquals(0, own!!.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
            put(library { d -> d.copy(settings = d.settings.copy(lastGameId = id)) })
            val i = press(last()!!).single()
            val plus = i.texts() - own!!.texts().keys
            assertEquals(own!!.component, i.component); assertEquals(own!!.action, i.action); assertEquals(own!!.texts(), i.texts() - plus.keys)
            assertEquals(pkg, i.component!!.packageName); assertEquals("35", i.getStringExtra("hearthVolume")); assertEquals("amoled", i.getStringExtra("hearthMode")); assertTrue(i.getStringExtra("hearthAccentBase")!!.startsWith("#"))
            assertEquals(if (id == "chrono") "Chrono Trigger" else "Kart", i.getStringExtra("title"))
            assertEquals("roost", i.getStringExtra("hearthStart"))
            val m = Store.of(context).state.value.meta[id]!!
            val pictures = listOfNotNull(m.cover?.let { "hearthCover" to it }, m.hero?.let { "hearthArt" to it })
            assertEquals((pictures.map { it.first } + "hearthStart").toSet(), plus.keys)
            for ((k, path) in pictures) assertEquals(Uri.fromFile(File(path)).path, "/" + Uri.parse(i.getStringExtra(k)).pathSegments.drop(1).joinToString("/"))
            assertEquals(pictures.map { i.getStringExtra(it.first) }, (0 until i.clipData!!.itemCount).map { n -> i.clipData!!.getItemAt(n).uri.toString() })
            assertNotEquals(0, i.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION); assertEquals("never to write", 0, i.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
    }

    /** Another emulator gets nothing new, but opens without a slide. */
    @Test fun otherEmulatorsGetNothingNew() {
        put(library { d -> d.copy(systems = d.systems.map { if (it.id == "snes") it.copy(emulatorId = "retroarch") else it }) })
        val c = Robolectric.buildActivity(RoostStartActivity::class.java, shadowOf(last()!!.getParcelable("play", android.app.PendingIntent::class.java)!!).savedIntent).create()
        wait("the start") { c.get().isFinishing }
        val s = shadowOf(context).nextStartedActivityForResult
        assertEquals("com.retroarch.aarch64", s.intent.component?.packageName ?: s.intent.`package`)
        for (k in listOf("hearthStart", "hearthCover", "hearthArt")) assertFalse(s.intent.hasExtra(k))
        assertNotNull("no slide", s.options); assertNull(s.intent.identifier)
    }

    /** Hearth is open in the background, and something changes in it right before and right after Roost's start: it is all there, on the disk too. */
    @Test fun nothingIsLostWithHearthOpen() {
        put(library()); val vm = hearth(); vm.hostStopped = true
        started(); val b = last()!!
        vm.editMeta("metroid") { it.copy(plays = 11) }; vm.setHidden(vm.gameById("kart")!!, true)
        val i = press(b).single()
        vm.editMeta("chrono") { it.copy(favorite = true) }; vm.set { it.copy(accent = 7) }
        assertEquals("app.hearth.cauldron", i.component!!.packageName)
        vm.store.saveNow()
        for (d in listOf(vm.data.value, Store.of(context).state.value, disk())) {
            assertEquals(5, d.meta["chrono"]!!.plays); assertTrue(d.meta["chrono"]!!.lastPlayed > 1000); assertTrue(d.meta["chrono"]!!.favorite); assertEquals("Chrono Trigger", d.meta["chrono"]!!.titleOverride)
            assertEquals(11, d.meta["metroid"]!!.plays); assertTrue(d.meta["metroid"]!!.favorite); assertTrue(d.meta["kart"]!!.hidden); assertEquals(7, d.settings.accent)
            assertEquals(4, d.games.values.sumOf { it.size }); assertEquals(1, d.log.size); assertTrue(d.log.single().ok)
        }
        assertNull("no help, no picture in Hearth", vm.dialog); assertNull(vm.launching)
    }

    /** Whatever was played since: the game on the lockscreen starts. */
    @Test fun exactlyTheGameThatWasShown() {
        put(library()); val b = last()!!
        Store.of(context).update { GameStart.played(it, it.games["switch"]!!.single()) }
        assertEquals("kart", last()!!.getString("id"))
        val i = press(b).single()
        assertEquals("app.hearth.cauldron", i.component!!.packageName); assertTrue(i.getStringExtra("path")!!.endsWith("chrono.sfc"))
        assertEquals("chrono", Store.of(context).state.value.settings.lastGameId)
        // both fixed intents stay their own
        assertNotEquals(b.getParcelable("play", android.app.PendingIntent::class.java), shadowOf(context).let { put(library { d -> d.copy(settings = d.settings.copy(lastGameId = "kart")) }); last()!!.getParcelable("play", android.app.PendingIntent::class.java) })
    }

    @Test fun aStartCountsOnce() {
        put(library()); val i = shadowOf(last()!!.getParcelable("play", android.app.PendingIntent::class.java)!!).savedIntent
        val a = Robolectric.buildActivity(RoostStartActivity::class.java, i).create(); val two = Robolectric.buildActivity(RoostStartActivity::class.java, i).create()
        wait("both to go") { a.get().isFinishing && two.get().isFinishing }
        // made again by Android
        Robolectric.buildActivity(RoostStartActivity::class.java, i).create(Bundle()).get().let { assertTrue(it.isFinishing) }
        assertEquals(1, started().size); assertEquals(5, disk().meta["chrono"]!!.plays); assertEquals(1, disk().log.size)
    }

    /** The emulator is gone, the file is gone, the game is gone: nothing counts, and Hearth opens and says it. */
    @Test fun aFailedStartDoesNotCount() {
        fun help(change: () -> Unit, log: Int, check: (AppViewModel) -> Unit) {
            put(library()); val b = last()!!; change()
            val s = press(b)
            assertEquals("Hearth opens, nothing else", listOf(ComponentName(context, MainActivity::class.java)), s.map { it.component })
            val d = Store.of(context).state.value
            assertEquals(4, d.meta["chrono"]!!.plays); assertEquals(1000L, d.meta["chrono"]!!.lastPlayed); assertEquals(log, d.log.size); assertTrue(d.log.none { it.ok })
            val vm = hearth(); wait("the help") { vm.dialog != null || vm.toast != null }; check(vm); assertNull("said once", Roost.help.value); close()
        }
        access(true); help({ File(tmp.root, "snes/chrono.sfc").delete() }, 1) { isGone(it) }; access(false)
        help({ shadowOf(context.packageManager).removePackage("app.hearth.cauldron") }, 1) { assertEquals(NoStart.NOT_INSTALLED.words, (it.dialog as Dlg.LaunchHelp).message); assertEquals("The emulator is not installed.", it.data.value.log.single().message) }
        help({ Store.of(context).update { d -> d.copy(games = d.games - "snes") } }, 0) { assertEquals("This game is not in your library any more", it.toast) }
    }

    /** Hearth, open and done with its start: the file access it gets afterwards makes it scan nothing. */
    private fun settled() = hearth().also { var n = 0; wait("its start to end") { ++n > 40 } }
    /** Whether Hearth may look at files. */
    private fun access(on: Boolean) = shadowOf(context.getSystemService(android.app.AppOpsManager::class.java)).setMode("android:manage_external_storage", android.os.Process.myUid(), context.packageName, if (on) android.app.AppOpsManager.MODE_ALLOWED else android.app.AppOpsManager.MODE_IGNORED)
    private fun isGone(vm: AppViewModel) {
        val w = vm.dialog as Dlg.Info
        assertEquals("The file of this game was not found. If it is on an SD card, check that the card is in.", w.body); assertTrue(w.bad)
    }

    /** "Play" looks whether the file is there, from Hearth and from Roost alike; a start that needs no file goes on, and without file access every start does. */
    @Test fun theFileIsLookedForFirst() {
        val main = ComponentName("app.hearth.cauldron", "app.hearth.cauldron.Main")
        shadowOf(context.packageManager).addActivityIfNotPresent(main)
        shadowOf(context.packageManager).addIntentFilterForActivity(main, android.content.IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        class Case(val name: String, val file: Boolean, val allowed: Boolean, val method: String?, val starts: Boolean)
        val cases = listOf(
            Case("the file is there", true, true, null, true), Case("the file is gone", false, true, null, false),
            Case("a shortcut without its file", false, true, "shortcut", true), Case("only the app, without the file", false, true, "open", true),
            Case("no file access", false, false, null, true),
        )
        val heard = java.util.Collections.synchronizedList(ArrayList<app.hearth.home.ui.firelight.FireSound>())
        try {
            for (c in cases) for (roost in listOf(false, true)) {
                val what = c.name + if (roost) ", from Roost" else ", from Hearth"
                access(false)
                put(library { d -> d.copy(meta = d.meta + ("chrono" to d.meta["chrono"]!!.copy(launchVariant = c.method))) })
                val rom = File(tmp.root, "snes/chrono.sfc"); if (!c.file) assertTrue(rom.delete())
                val vm = if (roost) null else settled()
                started(); heard.clear(); Sounds.heard = { heard += it }
                val b = if (roost) last()!! else null
                access(c.allowed)
                var shown = false
                val s = if (roost) press(b!!) else {
                    vm!!.play(vm.gameById("chrono")!!); if (c.starts) vm.play(vm.gameById("chrono")!!) // twice in a row is one start
                    wait(what) { shown = shown || vm.launching != null; vm.hostStopped = vm.launching != null; vm.data.value.log.isNotEmpty() }
                    started()
                }
                val d = Store.of(context).state.value
                assertTrue("$what: it stays in the library", d.games["snes"]!!.any { it.id == "chrono" }); assertEquals(what + d.log, 1, d.log.size)
                if (c.starts) {
                    assertEquals("$what: $s", listOf("app.hearth.cauldron"), s.map { it.component!!.packageName })
                    if (c.method != "shortcut") assertEquals(what, 5, d.meta["chrono"]!!.plays)
                    if (!roost) { assertTrue("$what: the Starting picture", shown); assertTrue("$what: $heard", app.hearth.home.ui.firelight.FireSound.Launch in heard); assertFalse(what, (vm!!.dialog as? Dlg.Info)?.body == LaunchEngine.FILE_GONE) }
                } else {
                    assertEquals("$what: no emulator", if (roost) listOf(ComponentName(context, MainActivity::class.java)) else emptyList(), s.map { it.component })
                    assertEquals(what, 4, d.meta["chrono"]!!.plays); assertEquals(1000L, d.meta["chrono"]!!.lastPlayed); assertFalse(d.log.single().ok)
                    access(false); val v = vm ?: hearth(); wait("$what: the window") { v.dialog != null }; isGone(v)
                    assertFalse("$what: no Starting picture", shown); assertFalse("$what: $heard", app.hearth.home.ui.firelight.FireSound.Launch in heard)
                }
                close()
            }
        } finally { Sounds.heard = null; access(false) }
    }

    /** What the window says is Hearth's own, for every reason it can tell apart; Android's words stand in the launch log, as they came. */
    @Test fun neverAndroidsWords() {
        val main = ComponentName("app.hearth.cauldron", "app.hearth.cauldron.Main")
        val raw = "Permission Denial: starting Intent { cmp=x/.Y } from ProcessRecord{1a2b}"
        /** The first [bad] starts end with [why]. */
        class Refuses(val bad: Int, val why: () -> RuntimeException) : android.content.ContextWrapper(context) {
            var n = 0
            override fun startActivity(i: Intent?) { if (n++ < bad) throw why() }
            override fun startActivity(i: Intent?, o: Bundle?) = startActivity(i)
        }
        put(library()); val d = Store.of(context).state.value; val g = d.games["snes"]!!.first { it.id == "chrono" }; val sys = d.systems.first { it.id == "snes" }; val emu = Catalog.all(d).first { it.id == "cauldron" }
        fun start(ctx: android.content.Context, e: EmulatorDef? = emu, s: SystemCfg = sys, m: GameMeta? = null, method: String? = null, from: FromRoost? = null) = LaunchEngine.launch(ctx, g, s, Catalog.system("snes"), e, m, method, from)
        fun check(what: String, r: LaunchResult, why: NoStart, log: String) {
            assertFalse(what, r.ok); assertEquals(what, why, r.why); assertEquals(what, why.words, r.says); assertTrue("$what, the log: ${r.message}", log in r.message)
            for (x in listOf("Permission", "Intent", "Exception", "ProcessRecord", "{", "Activity")) assertFalse("$what: $x", x in r.says)
        }
        check("no emulator", start(context, null), NoStart.NO_EMULATOR, "not installed")
        check("nothing opens it", start(Refuses(9) { SecurityException(raw) }), NoStart.NOT_OPENED, raw)
        shadowOf(context.packageManager).addActivityIfNotPresent(main)
        shadowOf(context.packageManager).addIntentFilterForActivity(main, android.content.IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        for (roost in listOf(null, FromRoost(null, null))) {
            check("not allowed", start(Refuses(1) { SecurityException(raw) }, from = roost), NoStart.METHOD, raw)
            check("no such screen", start(Refuses(1) { android.content.ActivityNotFoundException(raw) }, from = roost), NoStart.METHOD, "")
            check("something else", start(Refuses(1) { IllegalStateException(raw) }, from = roost), NoStart.APP_ONLY, raw)
            check("not even the app", start(Refuses(9) { IllegalStateException(raw) }, from = roost), NoStart.NOT_OPENED, raw)
            check("not the home app", start(Refuses(0) { IllegalStateException(raw) }, method = "shortcut", from = roost), NoStart.NOT_HOME, "Hearth is not the home app")
        }
        check("the command's app", start(Refuses(9) { android.content.ActivityNotFoundException(raw) }, s = sys.copy(customLaunch = LaunchSpec(packageName = "com.never.there"))), NoStart.COMMAND_APP, "")
        check("not there", start(context, EmulatorDef(id = "none", name = "None", packages = listOf("com.never.there"))), NoStart.NOT_INSTALLED, "The emulator is not installed.")
        for (w in NoStart.entries) { assertTrue(w.words, w.words.endsWith(".") && w.words.length <= 110) }
        // a shortcut that can't be read: the same
        assertFalse(":" in PinShortcutActivity.UNREAD); GameStart.note(Store.of(context), "Chrono", "Could not read the shortcut: $raw"); assertEquals("Could not read the shortcut: $raw", Store.of(context).state.value.log.last().message)
    }

    /** The press that starts a game has one sound, as before: the one of the start, or the one of the window. Many times, because the file is found at once or a moment later. */
    @Test fun oneSoundForAStart() {
        val heard = ArrayList<app.hearth.home.ui.firelight.FireSound>()
        try {
            for (there in listOf(true, false)) repeat(8) {
                put(library()); val vm = settled(); access(true)
                if (!there) assertTrue(File(tmp.root, "snes/chrono.sfc").delete())
                heard.clear(); Sounds.heard = { s -> heard += s }
                Sounds.tap(app.hearth.home.ui.firelight.FireSound.Select) { vm.play(vm.gameById("chrono")!!) }
                wait("the start") { vm.launching != null || vm.dialog != null }
                assertEquals(listOf(if (there) app.hearth.home.ui.firelight.FireSound.Launch else app.hearth.home.ui.firelight.FireSound.Notify), heard.toList())
                Sounds.heard = null; access(false); close()
            }
        } finally { Sounds.heard = null; access(false) }
    }

    @Test fun androidGames() {
        install("com.game"); val main = ComponentName("com.game", "com.game.Main")
        shadowOf(context.packageManager).addActivityIfNotPresent(main)
        shadowOf(context.packageManager).addIntentFilterForActivity(main, android.content.IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        put(library { d -> d.copy(settings = d.settings.copy(lastGameId = "app"), games = d.games + ("android" to listOf(GameEntry("app", "android", "A Game", "app:com.game", 1, "com.game")))) })
        val b = last()!!; assertTrue("com.game" in b.getStringArrayList("packages")!!)
        assertEquals(main, press(b).single().component); assertEquals(1, disk().meta["app"]!!.plays)
        fun app(pkg: String) = library { d -> d.copy(settings = d.settings.copy(lastGameId = "app"), games = d.games + ("android" to listOf(GameEntry("app", "android", "A Game", "app:$pkg", 1, pkg))), meta = d.meta + ("app" to GameMeta(plays = 1))) }
        put(app("com.never.there")); val gone = last()!!; assertFalse("com.never.there" in gone.getStringArrayList("packages")!!)
        val s = press(gone)
        assertEquals("$s", MainActivity::class.java.name, s.single().component?.className)
        assertEquals(1, Store.of(context).state.value.meta["app"]!!.plays)
        assertEquals("A Game is not installed any more", Roost.help.value?.message)
    }

    /** Whether the app that would start the game shows Roost's card: only Cauldron and Skewer, and only in a version that has it. */
    @Test fun whoShowsTheCard() {
        fun card(id: String, change: (AppData) -> AppData = { it }): Boolean { put(library { d -> change(d.copy(settings = d.settings.copy(lastGameId = id))) }); val b = last()!!; assertTrue(b.containsKey("card")); assertEquals(1, b.getInt("format")); return b.getBoolean("card") }
        for ((id, pkg, rcs) in listOf(Triple("chrono", "app.hearth.cauldron", 22 to 23), Triple("kart", "app.hearth.skewer", 10 to 11))) {
            for (v in listOf("0.2.9.9", "0.2.2", "0.3.0-rc2", "0.3.0-rc${rcs.first}", "0.3.0-rc${rcs.first}-DEBUG", null)) { install(pkg, version = v); assertFalse("$pkg $v", card(id)) }
            for (v in listOf("0.3.0-rc${rcs.second}", "0.3.0-rc${rcs.second}-DEBUG", "0.3.0-rc${rcs.second + 9}", "0.3.0", "0.3.1-rc1", "1.0")) { install(pkg, version = v); assertTrue("$pkg $v", card(id)) }
        }
        // both are new now
        install("com.retroarch.aarch64", version = "1.21.0")
        assertFalse("another emulator", card("chrono") { d -> d.copy(systems = d.systems.map { if (it.id == "snes") it.copy(emulatorId = "retroarch") else it }) })
        assertFalse("picked for this game alone", card("chrono") { d -> d.copy(meta = d.meta + ("chrono" to d.meta["chrono"]!!.copy(emulatorId = "retroarch"))) })
        assertTrue("and the other way round", card("chrono") { d -> d.copy(systems = d.systems.map { if (it.id == "snes") it.copy(emulatorId = "retroarch") else it }, meta = d.meta + ("chrono" to d.meta["chrono"]!!.copy(emulatorId = "cauldron"))) })
        assertFalse("an Android game", card("app") { d -> d.copy(games = d.games + ("android" to listOf(GameEntry("app", "android", "A Game", "app:app.hearth.cauldron", 1, "app.hearth.cauldron")))) })
        val gone = { d: AppData -> d.copy(games = d.games + ("snes" to listOf(GameEntry("chrono", "snes", "Chrono", File(tmp.root, "snes/none.sfc").path)))) }
        assertTrue("without access Hearth can't know", card("chrono", gone))
        access(true); assertFalse("its file is gone", card("chrono", gone)); assertTrue("and here it is", card("chrono")); access(false)
        shadowOf(context.packageManager).removePackage("app.hearth.cauldron"); assertFalse("not installed", card("chrono"))
    }

    /** Android's bars are asked away before the small screen is on the screen, by the theme too. */
    @Test fun theSmallScreenShowsNoBars() {
        put(library()); val i = shadowOf(last()!!.getParcelable("play", android.app.PendingIntent::class.java)!!).savedIntent
        val a = Robolectric.buildActivity(RoostStartActivity::class.java, i).create().get()
        assertFalse("not on the screen yet", a.window.decorView.isAttachedToWindow)
        assertNotEquals("the theme", 0, a.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
        val c = a.window.insetsController!!
        val asked = c.javaClass.getDeclaredField("mRequests").apply { isAccessible = true }.get(c) as List<*>
        assertTrue("asked before: $asked", asked.any { it!!.javaClass.simpleName.contains("Hide") })
        wait("the small screen to go") { a.isFinishing }
    }

    /** A change is announced on its address, and only what Roost shows. */
    @Test fun aChangeIsAnnounced() {
        put(library()); var heard = 0
        context.contentResolver.registerContentObserver(Uri.parse("content://" + context.packageName + ".roost/last"), false, object : android.database.ContentObserver(null) { override fun onChange(self: Boolean) { heard++ } })
        val vm = hearth(); Thread.sleep(300)
        fun heardOf(what: String, yes: Boolean = true, change: () -> Unit) { val n = heard; change(); if (yes) wait(what) { heard > n } else { Thread.sleep(300); shadowOf(android.os.Looper.getMainLooper()).idle(); assertEquals(what, n, heard) } }
        heardOf("a new name") { vm.renameGame(vm.gameById("chrono")!!, "Chrono") }
        heardOf("another game's favorite", false) { vm.editMeta("metroid") { it.copy(favorite = false) } }
        heardOf("another game") { vm.store.update { GameStart.played(it, it.games["switch"]!!.single()) } }
        heardOf("hidden") { vm.editMeta("kart") { it.copy(hidden = true) } }
        assertTrue(last()!!.isEmpty)
    }

    /** Other apps can't open the small screen; the provider is open, but looks at who asks. */
    @Test fun theDoorsInTheManifest() {
        val pm = context.packageManager
        val a = pm.getActivityInfo(ComponentName(context, RoostStartActivity::class.java), 0)
        assertFalse(a.exported); assertEquals(context.packageName + ".roost", a.taskAffinity); assertNotEquals(0, a.flags and android.content.pm.ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS)
        assertEquals(RoostProvider::class.java.name, pm.resolveContentProvider(context.packageName + ".roost", 0)!!.name)
    }
}
