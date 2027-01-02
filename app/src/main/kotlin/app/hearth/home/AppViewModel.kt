package app.hearth.home

import app.hearth.home.ui.firelight.fireSearchOrder
import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.FireDownload
import app.hearth.home.ui.firelight.FireUpdate
import app.hearth.home.ui.firelight.FireUpdateAnswer
import app.hearth.home.ui.firelight.FireUpdateNotes
import app.hearth.home.ui.firelight.fireUpdateNotes
import app.hearth.home.ui.firelight.fireStillDownloading
import app.hearth.home.ui.firelight.HearthFolder
import app.hearth.home.ui.firelight.FireQuickSlide
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.flow.first
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import java.io.File
import java.text.DateFormat
import java.util.Date

sealed class Screen {
    object Platforms : Screen()
    data class Games(val systemId: String, val hidden: Boolean = false) : Screen()
    object Apps : Screen()
    object Search : Screen()
    object Switcher : Screen()
    object Settings : Screen()
    data class SystemEdit(val systemId: String) : Screen()
    data class LaunchEdit(val systemId: String) : Screen()
    object FirstRun : Screen()
    data class Game(val gameId: String) : Screen()
}

sealed class Dlg {
    /** The menu on X: of a game, a platform or an app. */
    val onX: Boolean get() = this is GameMenu || this is PlatformMenu || this is AppMenu
    /** A window that other windows open from. When one of those closes, this one is back, on the same row (see [AppViewModel.dialog]). */
    interface Base { /** The row that was pressed last. */ var at: String? }
    /** X, or holding, on a game. [place]: the item it opened beside. */
    data class GameMenu(val game: GameEntry) : Dlg(), Base { override var at: String? = null; var place: androidx.compose.ui.geometry.Rect? = null }
    /** A small window of the game's menu: "How it plays" with [how], else "Artwork and details". */
    data class GamePart(val menu: GameMenu, val how: Boolean) : Dlg(), Base { override var at: String? = null }
    /** X, or holding, on a platform on Home. */
    data class PlatformMenu(val systemId: String) : Dlg()
    /** "Accounts and keys" of Settings, Artwork. */
    class Keys : Dlg(), Base { override var at: String? = null }
    /** The two steps that let Hearth show notifications. */
    object NotifAccess : Dlg()
    /** Why Hearth needs "All files access", before Android asks. */
    object FileAccess : Dlg()
    data class Cover(val game: GameEntry) : Dlg()
    /** Options of an installed app on the Apps screen: open, uninstall, app info. */
    data class AppMenu(val app: AppInfo) : Dlg()
    data class Confirm(
        val title: String, val message: String, val danger: Boolean = true,
        /** Nothing is lost, but the text should be read first: it starts on Cancel all the same. */ val careful: Boolean = false,
        /** Switches the device off: the main button is red. */ val red: Boolean = false,
        /** What happens: "Remove", "Restore". */ val yes: String, val no: String = "Cancel",
        val action: () -> Unit,
    ) : Dlg()
    data class Emulator(val systemId: String, val gameId: String?) : Dlg()
    object AddSystem : Dlg()
    /** First-run setup: make the Hearth folder with one empty subfolder per platform. */
    object CreateFolder : Dlg()
    /** More than one Hearth folder was found: which one to keep, and what happens to the games in the other one. */
    object TwoFolders : Dlg()
    /** Replace artwork and/or details: first what and how, then which platforms. what: 0 artwork, 1 details, 2 both. */
    object ReplaceOptions : Dlg()
    data class ReplacePlatforms(val what: Int, val includeMine: Boolean) : Dlg()
    /** A value picked with a slider, for example the background blur. */
    data class Slider(val title: String, val min: Int, val max: Int, val value: Int, val unit: String,
        /** How far one press goes. */
        val step: Int = 1,
        /** Told every change at once, and with null that the window is gone, saved or not. For a value one has to hear while setting it. */
        val live: ((Int?) -> Unit)? = null,
        val onSave: (Int) -> Unit) : Dlg()
    /** Makes the right stick's light look like the left one's. */
    object MatchSticks : Dlg()
    /** Install an emulator from its official GitHub release. */
    data class InstallEmulator(val emulatorId: String) : Dlg()
    data class SetupSystem(val systemId: String) : Dlg()
    /** A text to type, on a page of its own (TextPage). [secret]: shown as dots. [note]: a line under the field. */
    data class Text(val title: String, val initial: String, val secret: Boolean = false, val kind: TextKind = TextKind.LINE, val note: String? = null, val onOk: (String) -> Unit) : Dlg()
    data class Info(val title: String, val body: String, /** Says that something did not work. */ val bad: Boolean = false) : Dlg()
    /** The page of licences. [open]: on a narrow screen, the one whose text is shown. */
    class Licences : Dlg() { var open by mutableStateOf<Int?>(null) }
    /** "About Hearth". */
    object About : Dlg()
    /** A new version of Hearth: what changed, Later and Update. */
    object Update : Dlg()
    /** What changed in the installed version. */
    object Changes : Dlg()
    /** An emulator in Settings: what it is, where it comes from, and the launch command on request. */
    data class EmuDetail(val emulatorId: String) : Dlg()
    object AddPcGame : Dlg()
    /** Pick installed apps to show as games on the Android platform. */
    object AddApps : Dlg()
    /** Pick how Hearth starts a game with its emulator. [game] null means the whole platform. */
    data class LaunchMethod(val game: GameEntry?, val systemId: String, /** See [Pick.solid]. */ val solid: Boolean = false) : Dlg()
    /** What is going on right now, behind the sign in the header. */
    object Work : Dlg()
    /** A list to pick one entry from, like a drop-down. */
    data class Pick(/** [selected] is the current entry, the others get a coal; -1 where nothing is chosen yet. */ val title: String, val options: List<String>, val selected: Int, val icons: List<List<String>>? = null, /** The Start menu: a panel on the right instead of a dialog. */ val menu: Boolean = false, /** What an entry is set to, at its right. */ val values: List<String?>? = null, /** A line under each entry. */ val subs: List<String?>? = null, /** Where the focus goes after a choice, when not back to what opened the list. */ val next: androidx.compose.ui.focus.FocusRequester? = null, /** What it is about, as a quiet line below the title. */ val of: String? = null, /** Never glass: it replaces or brings things in, or it opens from a window with buttons. */ val solid: Boolean = false, val onPick: (Int) -> Unit) : Dlg()
    /** The window "View" (see Views.kt). */
    class View(val choice: app.hearth.home.ui.ViewChoice) : Dlg()
    /** The first-start tour. The step is [AppViewModel.tourStep]. */
    object Tour : Dlg()
    /** The tour of the Quick Access Menu. */
    object QamTour : Dlg()
    /** A one-time tip. kind 0: no artwork yet. kind 1: no emulator for [systemId]. */
    data class Tip(val kind: Int, val systemId: String = "") : Dlg()
    /** Shown when a start did not work: says what was tried and offers the next method. */
    data class LaunchHelp(val game: GameEntry, val message: String, val method: String) : Dlg()
}

/** What a text is, which decides how it is typed and what "Paste" does: any line, a key of an online source, a name or password for one, or a launch command. */
enum class TextKind { LINE, KEY, LOGIN, COMMAND }

data class AppInfo(val label: String, val pkg: String)

/** What the setup asks for, by the names a restored backup knows them by ([Backup.restore]). */
private val HAND: Map<String, (Settings0) -> Any?> = mapOf(
    "theme" to { it.theme }, "accent" to { it.accent }, "qam" to { it.qam }, "confirm" to { it.nintendoLayout to it.confirmLetter },
    "steamGridKey" to { it.steamGridKey }, "gamesDbKey" to { it.gamesDbKey }, "igdbId" to { it.igdbId }, "igdbSecret" to { it.igdbSecret },
    "ssUser" to { it.ssUser }, "ssPass" to { it.ssPass }, "ssDevId" to { it.ssDevId }, "ssDevPass" to { it.ssDevPass },
)

/** The title of the windows after a start that did not work. */
internal const val NOT_STARTED = "The game did not start"

/** So many seconds Hearth waits for the SD card before it says that the Hearth folder is missing. */
internal const val CARD_WAIT = 30

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val store = Store.of(app)
    val data = store.state
    val pictureLog = PictureLog(File(app.filesDir, "pictures.log"))

    var stack by mutableStateOf<List<Screen>>(listOf(Screen.Platforms))
    private var dialogState by mutableStateOf<Dlg?>(null)
    /** The windows that wait under the open one, see [Dlg.Base]. */
    private var under: List<Dlg> = emptyList()
    /**
     * Where the focus waits between two windows, out of sight and beside the page. Without it Android would give it to the first item of the page behind: a list
     * that was moved on goes back to that, and the row that opened the first window is gone when the focus should return to it. It stands in AppRoot.
     */
    val windowPark = androidx.compose.ui.focus.FocusRequester()
    /** Only then it can take the focus, so the D-pad never finds it. */
    var windowParkOn = false
    var windowParked = false
    private fun parkBetweenWindows() {
        windowParkOn = true
        dialogLetsGo = true
        runCatching { windowPark.requestFocus() }
        dialogLetsGo = false
        // by touch nothing has the focus, so there is nothing to keep
        viewModelScope.launch { delay(600); if (!windowParked) windowParkOn = false }
    }
    /** Closes the open window and those that wait under it: what comes now starts a game, opens another app or leads to another page. */
    fun leaveWindows() { under = emptyList(); dialog = null }
    var dialog: Dlg?
        get() = dialogState
        set(v) {
            val now = dialogState
            if (v != null && v.onX && now == null) { menuLit = padNow || !byTouch; tourTargets.remove("hint-X"); tourTargets.remove("key-X") }
            // from one window to the next, there and back: the row with the focus goes away before the new one has it
            if (now != null && v !== now && (v != null || under.isNotEmpty())) parkBetweenWindows()
            if (v != null && now is Dlg.Base && (now !is Dlg.GameMenu || v is Dlg.GamePart)) under = under + now
            if (v == null && now != null && under.isNotEmpty()) { dialogState = under.last(); under = under.dropLast(1); Sounds.closed(); return }
            if (v != null && dialogState == null) { focusBeforeDialog = app.hearth.home.ui.LastFocus.current; screenBeforeDialog = stack.lastOrNull() }
            if (v != null && dialogState == null) { if (away()) Sounds.hush(1000) else if (v is Dlg.LaunchHelp || (v is Dlg.Info && v.bad)) Sounds.news() else Sounds.opened() }
            if (v == null && dialogState != null) {
                Sounds.closed()
                dialogClosedAt = System.currentTimeMillis()
                // the focus goes back to the row that opened the dialog
                val back = focusBeforeDialog
                focusBeforeDialog = null
                // asked for at once, before the dialog is taken out of the tree, so the focus never lands on the first item on the way back
                if (back != null && stack.lastOrNull() == screenBeforeDialog) {
                    // a dialog keeps the focus inside while it is open: it has to let go first, or this does nothing and the focus falls on the first item
                    dialogLetsGo = true
                    runCatching { back.requestFocus() }
                    dialogLetsGo = false
                }
                if (back != null) viewModelScope.launch { delay(160); if (dialogState == null && stack.lastOrNull() == screenBeforeDialog) runCatching { back.requestFocus() } }
            }
            dialogState = v
        }
    var toast by mutableStateOf<String?>(null)
    /** The sign of [toast]: true for done, false for failed, null where it only explains. */
    var toastOk by mutableStateOf<Boolean?>(null)
        private set
    /** How many rows of touch buttons are on the screen: one page can fade into the next one. */
    var touchBars by mutableStateOf(0)
    private var busyState by mutableStateOf<String?>(null)
    /** What is running now, as one line. When it ends, the line is remembered for the Activity tab of the Quick Access Menu. */
    var busy: String?
        get() = busyState
        set(v) {
            val old = busyState
            busyState = v
            if (v == null && old != null) noteFinished(old)
        }
    /** How many jobs run that work on a copy of everything, or move files: what is changed meanwhile could be lost. */
    private val held = java.util.concurrent.atomic.AtomicInteger()
    /** Runs [start], an import or the choice of a Hearth folder: until everything it began is over, the buttons of the controller do nothing on a page, whatever else goes on beside it. */
    fun holding(start: () -> Unit) {
        val all = viewModelScope.coroutineContext[kotlinx.coroutines.Job] ?: return start()
        val before = all.children.toSet()
        start()
        (all.children.toSet() - before).forEach { held.incrementAndGet(); it.invokeOnCompletion { held.decrementAndGet() } }
    }
    /** Whether X, Y, L1, R1 and Start work on a page now: also while games, artwork or details are looked for and while something is downloaded, but not while anything else runs, see [holding]. */
    fun padsFree(): Boolean = held.get() == 0 && (busy?.let { b -> BESIDE.any { b.startsWith(it) } } ?: true)
    /** True while a button of the controller does its work on a page. */
    var padNow = false
    /** The window that is on the screen: [dialog] as it was drawn last. */
    var dialogSeen: Dlg? = null
    /** Whether "X Options" stays lit under the menu on X: not when a finger held on the item itself. */
    var menuLit = true
        private set
    /** An app that is being downloaded: Hearth's own update or an emulator. [progress] is 0 to 1, or null while its size is not known. */
    data class Download(val name: String, val sub: String, val progress: Float? = null, /** Hearth's own update: the row in Settings, System shows it. */ val own: Boolean = false)
    /** Set together with [busy], and shown in its place. */
    var download by mutableStateOf<Download?>(null)
    /** The last few finished jobs: title and the time they ended. */
    var finished by mutableStateOf<List<Pair<String, String>>>(emptyList())
    private fun noteFinished(line: String) {
        if (listOf("Waiting", "Checking", "Saving", "Closing").any { line.startsWith(it) }) return
        val title = line.replace(Regex("\\s+\\d+ of \\d+$"), "").trimEnd('…', '.', ' ')
        val at = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        finished = (listOf(title to ("Finished at " + at)) + finished).take(6)
    }
    /** A finished job in the Activity tab, told apart by its place, title and time. */
    fun jobKey(i: Int): String = finished.getOrNull(i)?.let { i.toString() + "|" + it.first + "|" + it.second } ?: ""
    fun dismissJob(key: String) { Sounds.play(FireSound.Back); finished = finished.filterIndexed { i, _ -> jobKey(i) != key } }
    fun launchKey(e: LogEntry): String = e.time.toString() + "|" + e.game
    fun dismissLaunch(key: String) { Sounds.play(FireSound.Back); store.update { it.copy(log = it.log.filter { e -> launchKey(e) != key }) } }
    /** Clears the finished jobs and every launch Hearth remembers. What is still running stays. */
    fun clearActivity() { Sounds.play(FireSound.Back); finished = emptyList(); store.update { it.copy(log = emptyList()) } }
    var launching by mutableStateOf<String?>(null)
    /** True while Hearth is not on screen (another app is in front). The Starting screen waits for it during a Cauldron handover. */
    var hostStopped by mutableStateOf(false)
    /** True while Hearth is the app in front. False from the moment another app is starting over it, before that app shows anything. */
    var hostFront: Boolean
        get() = front
        set(v) { front = v; if (v) gameOver = false }
    private var front by mutableStateOf(true)
    /** Android's "Remove animations" is on: everything stands still as with Animations off. Read again each time Hearth comes to the front. */
    var androidStill by mutableStateOf(androidIsStill())
    private fun androidIsStill() = runCatching { android.provider.Settings.Global.getFloat(getApplication<Application>().contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
    fun readAnimations() { androidStill = androidIsStill() }
    /** Whether anything moves: Hearth's own setting, and Android's. */
    fun moving() = data.value.settings.animations && !androidStill
    /** The last thing used was a finger, not a button of the controller. */
    var byTouch by mutableStateOf(false)
    /** The newer version, null without one. */
    var update by mutableStateOf<UpdateInfo?>(null)
    /** What the last look on GitHub said. */
    var updateAnswer by mutableStateOf<FireUpdateAnswer?>(null)
    /** Not part of the settings, so a backup never brings an old answer back. */
    private val updateNotes get() = ctx.getSharedPreferences("updates", android.content.Context.MODE_PRIVATE)
    /** Set once the player used the switch "Include pre-releases". Until then it is on while the installed version is a test version itself. */
    private var testVersionsSet by mutableStateOf(updateNotes.getBoolean("testVersionsSet", false))
    private var updateJob: kotlinx.coroutines.Job? = null
    private var updateAsked = false
    var apps by mutableStateOf<List<AppInfo>>(emptyList())
    var settingsPage by mutableStateOf(0)
    /** Settings shows its cards first, then one page. True while a page is open. */
    var settingsDetail by mutableStateOf(false)
    var query by mutableStateOf("")
    /** True while the platform chooser is in reorder mode. */
    var reorderMode by mutableStateOf(false)
    /** Reordering was opened with the button under the platforms: the focus goes back there afterwards. */
    var reorderFromButton = false
    /** The Quick Access Menu is open, and which tab: quick, apps, activity or notifications. */
    private var qamWanted by mutableStateOf(false)
    /** Whether the menu should be open. It slides there: [qamUp] until it is all gone, [qamFull] once it stands. */
    var qam: Boolean
        get() = qamWanted
        set(v) {
            // where the focus goes back to when the menu is closed again
            if (v && !qamUp) qamFrom = if (dialog == null) app.hearth.home.ui.LastFocus.current to stack.lastOrNull() else null
            // the focus goes in when the menu stands, and that is not a move
            if (v != qamWanted) if (v) Sounds.opened(500) else Sounds.closed(500)
            qamWanted = v
        }
    val qamSlide = FireQuickSlide()
    /** Any part of the menu is to be seen. */
    val qamUp: Boolean get() = qamWanted || !qamSlide.closed
    /** Open and at rest: only then it has the focus. */
    val qamFull: Boolean get() = qamWanted && qamSlide.fullyOpen
    /** On its way, or held by a finger: the controller waits. */
    val qamMoving: Boolean get() = qamUp && !qamFull
    private var qamFrom: Pair<androidx.compose.ui.focus.FocusRequester?, Screen?>? = null
    /** True for the moment the menu gives the focus away: otherwise it keeps it inside. */
    var qamLetsGo = false

    /** The menu is all gone: the focus goes back to the item it came from, if that screen is still there. */
    fun qamClosed() {
        val (back, on) = qamFrom ?: return
        qamFrom = null
        if (back == null || dialog != null || stack.lastOrNull() != on) return
        qamLetsGo = true
        runCatching { back.requestFocus() }
        qamLetsGo = false
    }

    /** An entry of the menu leads somewhere else: it is gone at once, so the next screen can take the focus. */
    fun leaveQam() { qam = false; qamSlide.shut(); qamClosed() }
    var qamTab by mutableStateOf("quick")
    /** Set while a Quick Access slider is being changed: B puts the old value back. */
    var qamCancel by mutableStateOf<(() -> Unit)?>(null)
    /** B inside the Quick Access list first returns to the tab rail; true when it did. */
    var qamToRail: (() -> Boolean)? = null
    /** True while a long fetch (artwork, details) runs that the player can stop. */
    var stoppable by mutableStateOf(false)
    private var fetchJob: kotlinx.coroutines.Job? = null
    /** What still has to be looked for: a platform, and the games in it, null for all of them. */
    private val scrapeQueue = LinkedHashMap<String, Set<String>?>()
    private var waitJob: kotlinx.coroutines.Job? = null
    private var scrapeJob: kotlinx.coroutines.Job? = null
    private var keyCheckJob: kotlinx.coroutines.Job? = null
    /** The artwork search that a new SteamGridDB key starts. [keyArtRunning] is false while it still waits for another task. */
    private var keyArtJob: kotlinx.coroutines.Job? = null
    private var keyArtRunning = false
    /** A key that was refused or could not be checked, so saving the same one again checks it again. */
    private var keyToRetry: String? = null
    fun stopFetch() {
        if (data.value.settings.let { it.artPending || it.artWaiting.isNotEmpty() }) set { it.copy(artPending = false, artWaiting = emptyList()) }
        waitJob?.cancel(); scrapeQueue.clear(); fetchJob?.cancel(); scrapeJob?.cancel(); keyArtJob?.cancel()
    }
    /** The platform the game launcher shows: the last one a game was started from in this run. Null after a full close. */
    var launchedSystem by mutableStateOf<String?>(null)
    var splash by mutableStateOf(true)

    /**
     * True right after the player came Home (the Home button or gesture, or a fresh start). Only then does a games screen
     * jump to the game played last. Any other navigation clears it, so B, Search, Settings and platform switching keep
     * the game that was focused before.
     */
    var jumpToLast by mutableStateOf(true)
    /** Counts Home presses, so a games screen that is already showing runs its focus restore again. */
    var homeTick by mutableStateOf(0)
    /** The game that had the focus on each platform (or Favorites, Recent), for as long as the app runs. */
    val focusMemory = HashMap<String, String>()
    /** When the last dialog closed, in milliseconds. Settings ignores focus moves for a moment after that. */
    var dialogClosedAt = 0L
    /** True for the moment a closing dialog hands the focus back: the only time it may leave the dialog. */
    var dialogLetsGo = false
        private set
    /** An unseen place for the focus while a page is swapped for another one (see [parkFocus]). It stands in the Settings screen. */
    val focusPark = androidx.compose.ui.focus.FocusRequester()
    /** The tab of the platform that is open: where the focus goes when the last game of a list is gone. */
    val tabFocus = androidx.compose.ui.focus.FocusRequester()
    /** Whether the quick menu can really be opened: this edition has it, and it is turned on. */
    var quickMenu = false
    /** How far above the lower edge a message stands in the setup: 12 above its large buttons. */
    var setupMessage by mutableStateOf<androidx.compose.ui.unit.Dp?>(null)
    var focusParked by mutableStateOf(false)

    /**
     * Call right before the item with the focus goes away with its page. Without it Android puts the focus on the first thing of the screen, the back
     * arrow, until the new page asks for it. From here it goes straight to the new page's first item.
     */
    fun parkFocus() {
        focusParkOn = true
        headerShut = true
        headerJob?.cancel()
        headerJob = viewModelScope.launch { delay(300); headerShut = false }
        runCatching { focusPark.requestFocus() }
        // whether it worked is told a little later. By touch nothing has the focus, so there is nothing to keep: then it closes again
        viewModelScope.launch { delay(600); if (!focusParked) focusParkOn = false }
    }
    /** Only then the unseen place can take the focus, so the D-pad never finds it. */
    var focusParkOn = false
    /** While a page is swapped, the buttons of the header cannot take the focus: Android would put it on the first of them. */
    var headerShut by mutableStateOf(false)
    private var headerJob: kotlinx.coroutines.Job? = null
    /** The tile of Home that had the focus last, outside a tour; [homeFocus] stands on it, so a tour can give the focus back to it. */
    var homeTile by mutableStateOf<String?>(null)
    val homeFocus = androidx.compose.ui.focus.FocusRequester()
    /** For a moment after a tour: Home is built anew then, and would start on its first tile. */
    var afterTour = false
    private var focusBeforeDialog: androidx.compose.ui.focus.FocusRequester? = null
    /** Set by the setup on Welcome and Games: Next. Once the confirm button is learned or a Hearth folder is chosen the focus goes there and not back to the card that asked. */
    var focusOnceChosen: androidx.compose.ui.focus.FocusRequester? = null
    private var screenBeforeDialog: Screen? = null
    /** Call while a dialog is open: the focus goes to [fr] when it closes, and not back to what opened it. */
    fun focusAfterDialog(fr: androidx.compose.ui.focus.FocusRequester) { if (dialog != null) focusBeforeDialog = fr }

    /** Set by MainActivity. They open the system pickers. */
    var pickFolder: (((String) -> Unit) -> Unit)? = null
    var pickImage: (((Uri) -> Unit) -> Unit)? = null

    private val ctx: Application get() = getApplication()
    val coversDir: File get() = File(ctx.filesDir, "covers").also { it.mkdirs() }

    init {
        val s = data.value.settings
        if (!s.ratioMigrated) {
            // one time: every platform uses the 2:3 cover shape now (SteamGridDB's format)
            store.update { d -> d.copy(systems = d.systems.map { it.copy(artRatio = "2:3") }, settings = d.settings.copy(ratioMigrated = true)) }
        }
        // one time per start: Flint is now called Cauldron (a new app with its own package). Without the old app installed,
        // platforms and games that used Flint switch to Cauldron, so nothing points at an emulator that is gone.
        if (data.value.systems.any { it.emulatorId == "flint" } || data.value.meta.values.any { it.emulatorId == "flint" }) {
            val flintThere = runCatching { ctx.packageManager.getPackageInfo("app.hearth.flint", 0) }.isSuccess
            if (!flintThere) store.update { d ->
                d.copy(
                    systems = d.systems.map { if (it.emulatorId == "flint") it.copy(emulatorId = "cauldron") else it },
                    meta = d.meta.mapValues { (_, m) -> if (m.emulatorId == "flint") m.copy(emulatorId = "cauldron") else m },
                )
            }
        }
        viewModelScope.launch(Dispatchers.IO) { ThemeShare.follow(ctx, data) }
        Roost.follow(ctx, store)
        // a start from Roost that did not work: the same words as after Hearth's own Play, once Hearth is there to show them
        viewModelScope.launch {
            Roost.help.collect { h ->
                if (h == null) return@collect
                snapshotFlow { splash || hostStopped }.first { !it }
                Roost.help.value = null
                if (h.game != null) notStarted(h.game, h.message, h.method, h.gone) else fail(h.message)
            }
        }
        viewModelScope.launch(Dispatchers.IO) { Updater.cleanUp(ctx) }
        update = knownUpdate()
        if (!s.firstRunDone) stack = listOf(Screen.FirstRun) else stack = homeStack()
        viewModelScope.launch {
            delay(if (moving()) 900 else 0)
            splash = false
        }
        viewModelScope.launch {
            LearnState.learned.collect { (gid, v) ->
                store.update { d -> d.copy(meta = d.meta + (gid to (d.meta[gid] ?: GameMeta()).copy(learned = v))) }
                LearnState.pendingGameId = null
                say("Shortcut learned")
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            // Waits until this view model is complete: it is built on the main thread, so the main thread is free again only then. Without
            // this, refreshApps could set a value further down in this class before it exists, and Hearth crashed at start.
            withContext(Dispatchers.Main) { }
            if (store.trouble.isNotBlank()) pictureLog.add("note:", "library", "Hearth", store.trouble)
            // before anything else: pictures whose entry got lost are linked again
            val lost = checkPictures()
            if (!data.value.settings.ownMarked) store.update { if (it.settings.ownMarked) it else OwnPictures.markOld(it) }
            ensureSuite()
            weekly()
            refreshApps()
            if (hasStorageAccess() && (data.value.systems.isNotEmpty() || data.value.settings.romRoot.isNotBlank())) scanAll(silent = true)
            // an artwork search that was cut off by closing the app carries on; without one, only the pictures that are gone are fetched
            withContext(Dispatchers.Main) { data.value.settings.let { if (it.autoCover && it.firstRunDone) { if (it.artPending) startMissingArt(null) else if (lost.isNotEmpty()) startMissingArt(null, lost) } } }
            withContext(Dispatchers.Main) { tryWaiting(0) }
        }
    }

    // ---------- navigation ----------

    val current: Screen get() = stack.last()
    fun open(s: Screen) { Sounds.play(FireSound.Select); jumpToLast = false; if (s is Screen.Settings) settingsDetail = false; stack = stack + s }

    /** Opens Settings right on one of its pages (see SettingsPages); B goes to the cards first, as if it was opened from them. */
    fun openSettingsPage(page: Int) { open(Screen.Settings); settingsPage = page; settingsDetail = true }

    /** Switches the games screen to another platform without adding to the back stack. */
    fun switchPlatform(id: String) { jumpToLast = false; stack = stack.dropLast(1) + Screen.Games(id) }
    /** The platform the game launcher shows: the last one a game was started from, otherwise the top one of the order. */
    fun launcherSystem(): String? {
        val ids = data.value.systems.map { it.id }
        return launchedSystem?.takeIf { it in ids } ?: ids.firstOrNull()
    }

    /** The stack of the screen Hearth opens on: the platform chooser, or the game launcher on top of it. */
    private fun homeStack(): List<Screen> {
        val sys = launcherSystem()
        return if (data.value.settings.startScreen == 1 && sys != null) listOf(Screen.Platforms, Screen.Games(sys)) else listOf(Screen.Platforms)
    }

    /**
     * Without the platforms that are gone: one that was removed, or Favorites and Recent once they are hidden. The first platform takes
     * their place; with none left it is the platform chooser.
     */
    private fun onlyShown(s: List<Screen>): List<Screen> {
        val ids = cycleIds()
        val first = data.value.systems.firstOrNull()?.id
        return s.mapNotNull { x -> if (x is Screen.Games && !x.hidden && x.systemId !in ids) first?.let { Screen.Games(it) } else x }.ifEmpty { listOf(Screen.Platforms) }
    }

    /** L1 and R1: the platform before or after [from] in the bar. From one that is not in the bar it goes to the first platform. */
    fun stepPlatform(from: String, forward: Boolean) {
        val ids = cycleIds()
        val at = ids.indexOf(from)
        val stay = if (at < 0) data.value.systems.isEmpty() && ids.isEmpty() else ids.size < 2
        Sounds.play(if (stay) FireSound.Edge else FireSound.Tab)
        if (at < 0) (data.value.systems.firstOrNull()?.id ?: ids.firstOrNull())?.let { switchPlatform(it) }
        else if (ids.size > 1) switchPlatform(ids[(at + (if (forward) 1 else ids.size - 1)) % ids.size])
    }

    /** Where the platform bar was scrolled to (item and offset), kept from one platform to the next. */
    var tabsPlace = 0 to 0

    /** Platform ids in the order L1 and R1 cycle through: Favorites and Recent (when shown), then the platforms. */
    fun cycleIds(): List<String> {
        val st = data.value.settings
        return buildList {
            if (st.showFavorites) add("__fav")
            if (st.showRecent) add("__recent")
            addAll(data.value.systems.map { it.id })
        }
    }

    /**
     * A on a game. Classic starts the game straight away and never shows the game page.
     * Showcase opens the game page first, unless the player turned that off.
     */
    fun openGame(g: GameEntry) {
        val st = data.value.settings
        if (st.gameStyle == 1 && st.gamePageFirst) open(Screen.Game(g.id)) else play(g)
    }

    fun gameById(id: String): GameEntry? = data.value.games.values.firstNotNullOfOrNull { l -> l.find { it.id == id } }?.let { named(it) }

    /** The Home button or gesture: back to the start screen, with the focus on the game played last. */
    /** The setup step lives here, so it survives the Home-app change and the activity coming back. */
    var firstRunStep: Int
        get() = data.value.settings.firstRunStep
        set(v) { if (v != data.value.settings.firstRunStep) set { it.copy(firstRunStep = v) } }
    fun goHome() {
        // Choosing Hearth as the home app sends a Home intent while setup is still running: stay in setup then.
        if (!data.value.settings.firstRunDone) return
        leaveWindows(); jumpToLast = true; homeTick++; stack = homeStack()
    }
    fun showPlatforms() { leaveWindows(); stack = listOf(Screen.Platforms) }

    /** Opens the game launcher from the platform chooser. */
    fun openLauncher(): Boolean {
        val sys = launcherSystem() ?: return false
        stack = listOf(Screen.Platforms, Screen.Games(sys))
        return true
    }

    fun back(): Boolean = Sounds.tap(FireSound.Back) { backOne() }

    private fun backOne(): Boolean {
        jumpToLast = false
        if (reorderMode && !qamUp) { reorderMode = false; return true }
        val dlg = dialog
        if (dlg is Dlg.SetupSystem) { cancelSetup(dlg.systemId); return true }
        if (dlg is Dlg.TwoFolders) { laterSuite(); return true }
        if (dlg is Dlg.Tour) { if (tourStep > 0) tourGo(tourStep - 1) else endTour(); return true }
        if (dlg is Dlg.QamTour) { if (qamTourStep > 0) qamTourGo(qamTourStep - 1) else endQamTour(); return true }
        if (dlg is Dlg.Tip) { closeTip(dlg); return true }
        if (dlg is Dlg.Licences && dlg.open != null) { dlg.open = null; return true }
        if (dlg != null) { dialog = null; return true }
        if (qam) {
            val c = qamCancel
            if (c != null) { c(); return true }
            if (qamToRail?.invoke() == true) return true
            qam = false; return true
        }
        if (qamUp) return true // still sliding out
        if (settingsDetail && current is Screen.Settings) { parkFocus(); settingsDetail = false; return true }
        // in the first-run setup B goes one step back (the controller calls this directly, not Android's back handler)
        // and from its first step back to Settings, when it was opened there
        if (current is Screen.FirstRun && firstRunStep > 0) { firstRunStep -= 1; return true }
        if (stack.size > 1) { stack = onlyShown(stack.dropLast(1)); return true }
        // on the platform chooser B opens the game launcher
        if (current is Screen.Platforms) return openLauncher()
        return false
    }
    fun canBack() = dialog != null || qamUp || reorderMode || (current is Screen.FirstRun && firstRunStep > 0) || stack.size > 1 || (settingsDetail && current is Screen.Settings) || (current is Screen.Platforms && launcherSystem() != null)

    /** A message that something did not work, or cannot be done. It says what to do, never the raw error: that goes into the log, see [failed]. */
    fun fail(msg: String, ms: Long = 3000) = say(msg, ms, bad = true)
    /** A message that only explains: nothing was done, and nothing failed. Right after a press it is silent, the press has its own sound; [answer]: it comes a moment after one. */
    fun tell(msg: String, ms: Long = 3000, answer: Boolean = false) = say(msg, ms, ok = null, silent = answer || Sounds.pressed)
    /** True while the player is somewhere else: another app is on the screen, or a game has just come over Hearth. Nothing sounds then. */
    private fun away() = hostStopped || (gameOver && !hostFront)
    /** A game was started and Hearth has not been in front since. */
    private var gameOver = false
    /** The chime for news that no message says: a download is there, an answer stands in its row. */
    private fun chime() { if (!away()) Sounds.news() }
    /** A question that opens by itself, not by a press: it chimes. */
    fun ask(d: Dlg) = Sounds.tap(null) { dialog = d; chime() }
    /** [fail], with the raw error in the log (Settings, System, Copy launch log): [what] is what was tried. */
    fun failed(msg: String, what: String, e: Throwable?, ms: Long = 4000) { noteError(what, e); fail(msg, ms) }
    fun noteError(what: String, e: Throwable?) = pictureLog.add("failed:", what, "Hearth", (e?.let { it.javaClass.simpleName + ": " + (it.message ?: "") } ?: "no answer").replace('\n', ' ')
        // an address can hold a key
        .replace(Regex("\\?\\S*"), "?\u2026").take(300))

    /** With an ember or a coal it always chimes, in place of the sound of the press. */
    fun say(msg: String, ms: Long = 3000, bad: Boolean = false, ok: Boolean? = !bad, silent: Boolean = false) {
        toast = msg
        toastOk = ok
        // silent while another app is on the screen; the message itself is still there when the player comes back
        val away = hostStopped
        if (!silent) chime()
        viewModelScope.launch {
            if (away) snapshotFlow { hostStopped }.first { !it }
            delay(ms)
            if (toast == msg) toast = null
        }
    }

    /** When the last game was started, 0 once that is dealt with. */
    private var startedAt = 0L

    /** A game was handed to [emu]. Back soon from Cauldron means the player closed the game: there is nothing to say then. */
    internal fun gameStarted(emu: EmulatorDef?) { gameOver = true; startedAt = if (emu?.id == "cauldron") 0 else System.currentTimeMillis() }

    /** Hearth is in front again. Back this soon after starting a game, it probably did not work: only then, and not while the game takes over, say what to do. */
    fun cameBack() {
        val since = System.currentTimeMillis() - startedAt
        if (startedAt > 0 && since < 15_000) tell("Didn't it work? Try another launch method in the game menu", 5000)
        startedAt = 0
        // as the home app Hearth runs for days: a downloaded APK also goes on the way back, not while one is being downloaded
        if (busy == null) viewModelScope.launch(Dispatchers.IO) { Updater.cleanUp(ctx) }
    }

    // ---------- settings ----------

    fun set(f: (Settings0) -> Settings0) {
        val setup = current is Screen.FirstRun
        store.update { d ->
            val n = f(d.settings)
            d.copy(settings = if (!setup) n else n.copy(setByHand = n.setByHand + HAND.filterValues { it(d.settings) != it(n) }.keys))
        }
    }
    /** Chosen by hand in the setup, also when it is what was set already. Elsewhere this does nothing. */
    fun byHand(name: String) { if (current is Screen.FirstRun) store.update { it.copy(settings = it.settings.copy(setByHand = it.settings.setByHand + name)) } }

    // ---------- storage ----------

    fun hasStorageAccess(): Boolean = Environment.isExternalStorageManager()

    fun requestStorageAccess() {
        val i = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + ctx.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(i) }
    }

    // ---------- systems and games ----------

    fun systemCfg(id: String): SystemCfg? = data.value.systems.find { it.id == id }

    /** Adds a platform and reads its folder. Artwork starts later: after the setup dialog's OK, or when the first-run setup ends. */
    fun addSystem(def: SystemDef) {
        val d = data.value
        if (d.systems.any { it.id == def.id }) return
        if (def.id in d.settings.ignoredSystems) store.update { it.copy(settings = it.settings.copy(ignoredSystems = it.settings.ignoredSystems - def.id)) }
        val folder = Scanner.findFolder(d.settings.romRoot, def)
            ?: if (def.id == "pc" || def.id == "android" || d.settings.romRoot.isBlank()) "" else d.settings.romRoot + "/" + def.folders.first()
        val cfg = SystemCfg(id = def.id, name = def.name, folder = folder, extensions = def.exts, emulatorId = def.emulator, artRatio = def.ratio.takeIf { def.id == "android" } ?: "2:3", catalogId = def.id)
        store.update { it.copy(systems = it.systems + cfg) }
        viewModelScope.launch { scanSystem(def.id) }
    }

    /** OK in the setup dialog: keeps the platform, reads its folder and starts fetching covers and details in the background. */
    fun finishSetup(id: String) {
        dialog = null
        viewModelScope.launch {
            scanSystem(id, queueNew = false)
            queueScrape(id)
        }
    }

    /** Cancel (or B) in the setup dialog: the platform that was just added is forgotten again. */
    fun cancelSetup(id: String) {
        dialog = null
        scrapeQueue.remove(id)
        store.update { it.copy(systems = it.systems.filterNot { s -> s.id == id }, games = it.games - id) }
    }

    fun removeSystem(id: String) {
        scrapeQueue.remove(id)
        store.update { it.copy(systems = it.systems.filterNot { s -> s.id == id }, games = it.games - id, settings = it.settings.copy(ignoredSystems = (it.settings.ignoredSystems + id).distinct())) }
        back()
    }

    /** Moves a platform up or down in the order. The order also decides the L1 and R1 platform cycling. */
    fun moveSystem(id: String, delta: Int) {
        val all = data.value.systems
        Sounds.step(all.indexOfFirst { it.id == id } + delta in all.indices)
        store.update { d ->
            val list = d.systems.toMutableList()
            val at = list.indexOfFirst { it.id == id }
            val to = (at + delta).coerceIn(0, list.lastIndex)
            if (at < 0 || at == to) d else { list.add(to, list.removeAt(at)); d.copy(systems = list) }
        }
    }

    fun updateSystem(id: String, f: (SystemCfg) -> SystemCfg) =
        store.update { d -> d.copy(systems = d.systems.map { if (it.id == id) f(it) else it }) }

    /**
     * Reads a platform's folder. For the games that are new in it artwork and details are looked for, never for the ones that were there.
     * What could not be read says nothing about its games: they stay in the library.
     */
    suspend fun scanSystem(id: String, queueNew: Boolean = true) {
        val sys = systemCfg(id) ?: return
        // an SD card that is out is no reason to forget its games
        if (sys.folder.isNotBlank() && !withContext(Dispatchers.IO) { Suite.storageThere(sys.folder) }) return
        val clean = data.value.settings.cleanNames
        val unread = ArrayList<File>()
        val found = withContext(Dispatchers.IO) { Scanner.scan(sys, clean, unread) }
        // the card may have gone while its folders were read: then what was found means nothing
        if (sys.folder.isNotBlank() && !withContext(Dispatchers.IO) { Suite.storageThere(sys.folder) }) return
        val kept = if (unread.isEmpty()) emptyList() else withContext(Dispatchers.IO) {
            val ids = found.mapTo(HashSet()) { it.id }
            // a file that is there and was not listed is part of another entry (a disc of a .m3u), so it is not kept
            data.value.games[id].orEmpty().filter { g -> g.id !in ids && g.path.startsWith("/") && (unread.any { g.path.startsWith(it.path + "/") } || !File(g.path).exists()) }
        }
        val before = data.value.games[id].orEmpty().mapTo(HashSet()) { it.id }
        // a game whose original file came or went is not a new one
        val shells = data.value.games[id].orEmpty().flatMapTo(HashSet()) { g -> g.built.map { it.path } + listOfNotNull(g.path.takeIf { g.madeBy != null }) }
        store.update { d ->
            val manual = d.games[id].orEmpty().filter { it.path.startsWith("manual:") || it.path.startsWith("app:") }
            Nutshells.settle(d, id, found + kept + manual)
        }
        // a game Hearth already knows something about was here before and only came back
        val new = found.filter { g -> g.id !in before && g.id !in data.value.meta && (g.built.map { it.path } + g.path).none { it in shells } }.mapTo(HashSet()) { it.id }
        if (queueNew && new.isNotEmpty()) queueScrape(id, new)
    }

    /**
     * Looks in the ROM folder for platform folders that hold games and adds those platforms, each with the catalog's default emulator.
     * Empty folders add nothing. A platform the player removed is not added again. Returns the ids that were added.
     */
    suspend fun discoverPlatforms(): List<String> {
        val d = data.value
        val root = d.settings.romRoot
        if (root.isBlank() || !hasStorageAccess()) return emptyList()
        val added = ArrayList<String>()
        for (def in Catalog.systems) {
            if (data.value.systems.any { it.id == def.id } || def.id in data.value.settings.ignoredSystems) continue
            val folder = Scanner.findFolder(root, def) ?: continue
            val probe = SystemCfg(id = def.id, name = def.name, folder = folder, extensions = def.exts, emulatorId = def.emulator, artRatio = "2:3", catalogId = def.id)
            val any = withContext(Dispatchers.IO) { Scanner.scan(probe, true).isNotEmpty() }
            if (!any) continue
            store.update { d2 -> if (d2.systems.any { it.id == def.id }) d2 else d2.copy(systems = d2.systems + probe) }
            added.add(def.id)
        }
        return added
    }

    /** Where Hearth makes its folder: on the SD card or on internal storage. The path is the one of the games. */
    fun storageChoices(): List<Pair<String, String>> =
        Suite.storages().sortedBy { it.volume == HearthFolder.PRIMARY }.map { it.label to it.root.path + "/" + HearthFolder.NAME + "/" + HearthFolder.ROMS }

    // ---------- the one Hearth folder (see Suite) ----------

    /** The Hearth folder is set, but its storage is not there. Nothing is deleted or created then. */
    var suiteMissing by mutableStateOf(false)
        private set
    /** More than one Hearth folder was found and the player has to choose: AppRoot opens the question when nothing else is open. */
    var suiteQuestion by mutableStateOf(false)
    /** It is still missing after [CARD_WAIT] seconds, so the player is told. Before that Android may only be getting the card ready. */
    var suiteLost by mutableStateOf(false)
        private set
    private var waitsForCard = false
    private var waitsForGames = false
    private val suiteLock = kotlinx.coroutines.sync.Mutex()
    private var suiteDone = ""

    /** The Hearth folder, or null when there is none or its storage is not there. */
    fun suiteDir(): File? = data.value.settings.suiteFolder.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.isDirectory }

    /** There is a Hearth folder, but it is not here now: its SD card is out. Then nothing is written anywhere else, also not in Documents/Hearth. Reading there is fine. */
    fun suiteAway(): Boolean = suiteMissing || (data.value.settings.suiteFolder.isNotBlank() && suiteDir() == null)

    /**
     * Finds or makes the Hearth folder that belongs to the games and brings Hearth's own files there. With games in .../Hearth/Roms it is the folder
     * above. With a folder of one's own the games stay there, and an existing Hearth folder is used, or a new one is made on the same storage. When there
     * are two, Hearth asks instead of choosing. Called often, so it returns at once when nothing changed.
     */
    suspend fun ensureSuite() {
        if (!hasStorageAccess()) return
        suiteLock.lock()
        val was = suiteMissing
        val now: Boolean
        try {
            withContext(Dispatchers.IO) {
                val s = data.value.settings
                val root = s.romRoot
                val above = Suite.ofGames(root)
                val key = root + "|" + s.suiteFolder
                val set = s.suiteFolder.takeIf { it.isNotBlank() }?.let { File(it) }
                if (key == suiteDone && set?.isDirectory == true && File(set, HearthFolder.MARKER).isFile) { suiteMissing = false; return@withContext }
                val found = Suite.find()
                // its SD card is out: wait for it, never make or take another one instead
                if (above == null && set != null && !Suite.storageThere(set.path)) { suiteMissing = true; return@withContext }
                val target = above ?: set ?: when {
                    root.isBlank() -> null
                    found.size == 1 -> found[0].dir
                    found.size > 1 -> { if (!s.suiteAsked) suiteQuestion = true; null }
                    else -> Suite.storageOf(root)?.let { File(it.root, HearthFolder.NAME) }
                }
                // two folders and the games in one of them: that one is in use, and the player is asked once about the other
                if (above != null && found.size > 1 && !s.suiteAsked) suiteQuestion = true
                if (target == null) { suiteMissing = set != null; return@withContext }
                if (!Suite.storageThere(target.path) || (above != null && !target.isDirectory)) { suiteMissing = true; return@withContext }
                runCatching {
                    Suite.ensure(target, root)
                    Suite.bringOwn(target, Backup.oldDir(), Backup.oldDir())
                    if (s.suiteFolder != target.path) set { it.copy(suiteFolder = target.path) }
                    suiteMissing = false
                    suiteDone = root + "|" + target.path
                }.onFailure { if (set != null && !set.isDirectory) suiteMissing = true }
            }
        } finally { now = suiteMissing; if (!now) suiteLost = false; suiteLock.unlock() }
        if (now) waitForCard() else if (was) cardCame()
        waitForGames()
    }

    /** The folders with games whose storage is not in right now. */
    private suspend fun gamesOut(): Set<String> = withContext(Dispatchers.IO) {
        val d = data.value
        (d.systems.map { it.folder } + d.settings.romRoot).filterTo(LinkedHashSet()) { it.startsWith("/") && !Suite.storageThere(it) }
    }

    /**
     * The Hearth folder is there, but the games (or some of them) are on an SD card that is out. Hearth looks for that card as it does for the Hearth folder
     * and scans quietly when it is back. It says nothing: the games stay in the library meanwhile. With the Hearth folder on the same card [waitForCard] does it all.
     */
    private fun waitForGames() {
        viewModelScope.launch {
            if (waitsForGames || suiteMissing || !hasStorageAccess()) return@launch
            waitsForGames = true
            try {
                var out = gamesOut()
                var n = 0
                while (out.isNotEmpty() && !suiteMissing) {
                    delay(if (n++ < CARD_WAIT) 1000L else 5000L)
                    if (hostStopped) { snapshotFlow { hostStopped }.first { !it }; continue }
                    val now = gamesOut()
                    // a folder that was taken out of the library meanwhile did not come back
                    val back = (out - now).any { p -> p == data.value.settings.romRoot || data.value.systems.any { it.folder == p } }
                    out = now
                    if (back && !suiteMissing) scanAll(silent = true)
                }
            } finally { waitsForGames = false }
        }
    }

    /**
     * After the lock screen or a restart Android takes a while to get the SD card ready. Hearth looks again every second and says nothing. Still missing
     * after [CARD_WAIT] seconds it says so, once, and goes on looking now and then. While another app is on the screen it does neither.
     */
    private fun waitForCard() {
        viewModelScope.launch {
            if (waitsForCard) return@launch
            waitsForCard = true
            try {
                var n = 0
                while (suiteMissing) {
                    delay(if (n < CARD_WAIT) 1000L else 5000L)
                    if (hostStopped) { snapshotFlow { hostStopped }.first { !it }; continue }
                    ensureSuite()
                    if (suiteMissing && ++n == CARD_WAIT) { suiteLost = true; fail("Hearth folder not found. Nothing was deleted", 5000) }
                }
            } finally { waitsForCard = false }
        }
    }

    /** The card with the Hearth folder is there now: what a start does with it, without a word. */
    private fun cardCame() {
        viewModelScope.launch {
            if (data.value.systems.isNotEmpty() || data.value.settings.romRoot.isNotBlank()) scanAll(silent = true) else shareNow()
            weekly()
        }
    }

    private val weeklyLock = kotlinx.coroutines.sync.Mutex()
    private suspend fun weekly() {
        weeklyLock.lock()
        val w = try { withContext(Dispatchers.IO) { runCatching { Backup.maybeWeekly(store, suiteDir(), suiteAway()) }.getOrNull() } } finally { weeklyLock.unlock() }
        if (w != null && w.missing > 0) withContext(Dispatchers.Main) { fail("Weekly backup saved. " + notCopied(w.missing)) }
    }

    /** The games are in [path] now. When the folder they were in is not here (a backup from another device), what Hearth knows about them moves over. */
    private suspend fun gamesAre(path: String) = withContext(Dispatchers.IO) {
        val old = data.value.settings.romRoot
        val follow = old.isNotBlank() && old != path && !File(old).isDirectory
        store.update { d -> (if (follow) Suite.follow(d, listOf(File(old)), File(path)) else d).let { it.copy(settings = it.settings.copy(romRoot = path)) } }
    }

    /** The folder of the games, chosen by the player. Choosing the Hearth folder itself means the games in it. */
    fun useRoms(path: String) {
        viewModelScope.launch {
            val p = withContext(Dispatchers.IO) { File(path).let { f -> if (HearthFolder.isHearthFolder(f.name) { File(f, it).exists() }) Suite.gamesOf(f).path else path } }
            gamesAre(p)
            ensureSuite()
            scanAll()
        }
    }

    /** Uses the Hearth folder [dir] that is there already, perhaps made by another app: only what is missing is created. */
    fun useSuite(dir: File) {
        viewModelScope.launch {
            val roms = withContext(Dispatchers.IO) { Suite.gamesOf(dir) }
            val none = withContext(Dispatchers.IO) { Suite.storageThere(roms.path) && Catalog.systems.none { Scanner.findFolder(roms.path, it) != null } }
            set { it.copy(suiteFolder = dir.path) }
            if (none) createHearthFolders(roms.path).onFailure { failed("Could not create the folders. Choose another storage", "folders", it) } else gamesAre(roms.path)
            ensureSuite()
            scanAll()
        }
    }

    /** What to do with the games of the folder that is not kept. */
    enum class Merge { COPY, MOVE, LEAVE }

    /**
     * Keeps the Hearth folder [keep]. The games of [others] are copied there, moved there, or left alone; nothing is overwritten and no folder is deleted.
     * Hearth's own backups and favorites of the others come along. Everything is checked for room first.
     */
    fun keepSuite(keep: File, others: List<File>, how: Merge) {
        if (dialog != null) focusOnceChosen?.let { focusBeforeDialog = it }
        dialog = null
        suiteQuestion = false
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            busy = "Looking at the folders"
            val before = data.value.settings.romRoot
            // with a folder of one's own for the games, that is where they go
            val own = before.isNotBlank() && Suite.ofGames(before) == null && withContext(Dispatchers.IO) { (others + keep).none { Suite.gamesOf(it).path == before } }
            val now = withContext(Dispatchers.IO) { if (own) File(before) else Suite.gamesOf(keep) }
            val from = withContext(Dispatchers.IO) { others.map { Suite.gamesOf(it) } }
            val plans = if (how == Merge.LEAVE) emptyList() else withContext(Dispatchers.IO) { from.map { Suite.plan(it, now) } }
            val need = plans.sumOf { it.bytes }
            val free = withContext(Dispatchers.IO) { Suite.storageOf(now.path)?.root?.usableSpace ?: Long.MAX_VALUE }
            // a little stays free, and a game that is moved needs its room twice until its copy is checked: it is on another storage, so that is the same sum
            if (need > 0 && need + 50_000_000L > free) {
                busy = null
                dialog = Dlg.Info(bad = true, title = "Not enough room", body = "The folder you want to keep has " + sizeText(free) + " left, and the games need " + sizeText(need) + ". Nothing was changed.")
                return@launch
            }
            var copied = 0
            var failed = 0
            var stopped = false
            val total = plans.sumOf { it.steps.size }
            stoppable = total > 0
            try {
                val job = coroutineContext[kotlinx.coroutines.Job]
                var base = 0
                for (p in plans) {
                    val r = withContext(Dispatchers.IO) {
                        Suite.run(p, how == Merge.MOVE, { job?.isActive != false }) { i, _ -> busy = (if (how == Merge.MOVE) "Moving" else "Copying") + " files " + (base + i) + " of " + total }
                    }
                    copied += r.copied; failed += r.failed; base += p.steps.size
                }
            } catch (e: kotlinx.coroutines.CancellationException) { stopped = true; throw e } finally {
                stoppable = false
                // also after Stop: the folder is chosen, and what was copied is there
                withContext(kotlinx.coroutines.NonCancellable) {
                    withContext(Dispatchers.IO) {
                        val mine = !own
                        if (mine) store.update { d -> Suite.follow(d, from, now).let { it.copy(settings = it.settings.copy(romRoot = now.path)) } }
                        set { it.copy(suiteFolder = keep.path, suiteAsked = true, suiteChosen = true) }
                        if (mine && !now.isDirectory && Suite.storageThere(now.path)) now.mkdirs()
                    }
                    ensureSuite()
                    val changed = withContext(Dispatchers.IO) {
                        others.forEach { o -> runCatching { Suite.bringOwn(keep, Suite.backups(o), Suite.shared(o)) } }
                        runCatching { SharedGames.sync(sharedDirs(), data.value, alsoRead = others.map { Suite.shared(it) }) }.getOrDefault(emptyMap())
                    }
                    takeShared(changed)
                    busy = null
                    val there = plans.sumOf { it.there }
                    val odd = stopped || copied + failed < total || failed > 0
                    say(
                        if (stopped || copied + failed < total) "Stopped. " + counted(copied, "file") + if (how == Merge.MOVE) " moved" else " copied"
                        else if (total == 0) "The Hearth folder is set"
                        else counted(copied, "file") + (if (how == Merge.MOVE) " moved" else " copied") + (if (failed > 0) ". $failed failed and stay where they are" else if (there > 0) ", $there were there already" else ""),
                        6000, ok = if (failed > 0) false else if (odd) null else true,
                    )
                    scanAll(silent = true)
                }
            }
        }
    }

    /** "Not now" in the question: nothing changes. Settings, Library can ask again. */
    fun laterSuite() { suiteQuestion = false; dialog = null; set { it.copy(suiteAsked = true) } }

    fun sizeText(b: Long): String = if (b >= 1_000_000_000L) String.format(java.util.Locale.US, "%.1f GB", b / 1e9) else (b / 1_000_000L).coerceAtLeast(if (b > 0) 1 else 0).toString() + " MB"

    /** Where the shared files are: in the Hearth folder, and for a few versions in the old place too. */
    private fun sharedDirs(): List<File> = listOfNotNull(suiteDir()?.let { Suite.shared(it) }, Backup.oldDir())

    /**
     * Makes the Hearth ROM folder with one empty subfolder per catalog platform. Existing folders stay as they are, nothing is copied or deleted.
     * It sets up no platforms and no emulators: that happens when games show up and the folder is scanned.
     */
    fun createHearthFolders(root: String): Result<Int> = runCatching {
        val base = File(root)
        if (!base.exists() && !base.mkdirs()) throw java.io.IOException("Could not create " + root)
        var made = 0
        for (def in Catalog.systems) {
            if (def.id == "android") continue
            val f = File(base, def.folders.first())
            if (!f.exists()) { if (f.mkdirs()) made++ }
        }
        // BIOS files for the emulators that need them (Cauldron looks here); the scanner skips this folder
        File(base, HearthFolder.BIOS).mkdirs()
        set { it.copy(romRoot = root) }
        viewModelScope.launch { ensureSuite() }
        made
    }

    private val scanLock = kotlinx.coroutines.sync.Mutex()
    /** One after the other: a card that comes back while Hearth starts would else be read twice at once. */
    suspend fun scanAll(silent: Boolean = false) { scanLock.lock(); try { scanNow(silent) } finally { scanLock.unlock() } }
    private suspend fun scanNow(silent: Boolean) {
        if (!silent) busy = LOOKING
        val added = discoverPlatforms()
        if (!silent && added.isNotEmpty()) say("Added " + added.size + " platform" + if (added.size == 1) "" else "s")
        for (s in data.value.systems) {
            if (!silent) busy = LOOKING + ": " + s.name
            scanSystem(s.id, queueNew = s.id !in added)
            if (s.id in added) queueScrape(s.id)
        }
        busy = null
        if (!silent) say("Scan finished")
        shareNow()
    }

    fun rescan() { viewModelScope.launch { scanAll() } }
    /** Re-reads one platform's folder only (for GameNative: its export folder) and says what is new or gone. */
    fun rescanSystem(id: String) {
        val name = systemCfg(id)?.name ?: return
        viewModelScope.launch {
            val before = data.value.games[id].orEmpty().size
            busy = LOOKING + ": " + name
            scanSystem(id)
            busy = null
            val diff = data.value.games[id].orEmpty().size - before
            say(name + ": " + if (diff > 0) counted(diff, "new game") else if (diff < 0) counted(-diff, "game") + " gone" else "no changes")
        }
    }
    /** Coming back to Hearth with a games folder set but no platforms yet: look again quietly (the user may have just copied games in). */
    fun resumeScan() { if (data.value.systems.isEmpty() && data.value.settings.romRoot.isNotBlank() && busy == null) viewModelScope.launch { scanAll(silent = true) } }

    /** The game with the name the player gave it, if any. Everything shown and searched uses this. */
    fun named(g: GameEntry): GameEntry = data.value.meta[g.id]?.titleOverride?.takeIf { it.isNotBlank() }?.let { g.copy(title = it) } ?: g

    fun renameGame(g: GameEntry, name: String) = editMeta(g.id) { it.copy(titleOverride = name.trim().ifBlank { null }) }

    fun gamesOf(systemId: String, hidden: Boolean): List<GameEntry> {
        val d = data.value
        val list = d.games[systemId].orEmpty().filter { (d.meta[it.id]?.hidden == true) == hidden }.map { named(it) }
        return when (d.settings.sort) {
            1 -> list.sortedByDescending { d.meta[it.id]?.lastPlayed ?: 0L }
            2 -> list.sortedByDescending { d.meta[it.id]?.plays ?: 0 }
            else -> list.sortedBy { it.title.lowercase() }
        }
    }

    fun allVisible(): List<GameEntry> {
        val d = data.value
        return d.games.values.flatten().filter { d.meta[it.id]?.hidden != true }.map { named(it) }
    }

    fun favorites(): List<GameEntry> = allVisible().filter { data.value.meta[it.id]?.favorite == true }.sortedBy { it.title.lowercase() }

    fun recent(): List<GameEntry> {
        val m = data.value.meta
        return allVisible().filter { (m[it.id]?.lastPlayed ?: 0L) > 0 }.sortedByDescending { m[it.id]?.lastPlayed ?: 0L }.take(30)
    }

    fun search(q: String): List<GameEntry> {
        val t = q.trim().lowercase()
        if (t.isEmpty()) return emptyList()
        return fireSearchOrder(allVisible().filter { it.title.lowercase().contains(t) }, t) { it.title }.take(80)
    }

    fun toggleFavorite(g: GameEntry) { Sounds.play(if (data.value.meta[g.id]?.favorite == true) FireSound.Back else FireSound.Favorite); editMeta(g.id) { it.copy(favorite = !it.favorite, favoriteAt = System.currentTimeMillis()) }; syncShared() }
    /** Sets how often a game was played back to zero. When it was last played stays, so Recent and Continue do not change. */
    fun resetPlays(g: GameEntry) {
        editMeta(g.id) { it.copy(plays = 0) }
        say("Times played is back to zero")
    }

    fun resetAllPlays() {
        store.update { d -> d.copy(meta = d.meta.mapValues { (_, m) -> if (m.plays == 0) m else m.copy(plays = 0) }) }
        say("Times played is back to zero for every game")
    }

    fun setHidden(g: GameEntry, hidden: Boolean) { editMeta(g.id) { it.copy(hidden = hidden, hiddenAt = System.currentTimeMillis()) }; syncShared() }

    /**
     * Shares favorites and hidden games with Cauldron through two small files in the Hearth folder (see [SharedGames]): takes over what the
     * other app changed more recently and writes Hearth's own file. While the SD card with the Hearth folder is out nothing is written: what changes then
     * is kept here with its time, and goes into both places once the card is back. Runs when Hearth opens or comes back, after a scan and after each change.
     */
    fun syncShared() { viewModelScope.launch { shareNow() } }
    private suspend fun shareNow() {
        ensureSuite()
        takeShared(withContext(Dispatchers.IO) { runCatching { if (suiteAway()) SharedGames.sync(emptyList(), data.value, alsoRead = listOf(Backup.oldDir())) else SharedGames.sync(sharedDirs(), data.value) }.getOrDefault(emptyMap()) })
    }
    private fun takeShared(changed: Map<String, GameMeta>) {
        if (changed.isNotEmpty()) store.update { d ->
            // only the shared settings are taken over, so nothing else that changed meanwhile is overwritten
            d.copy(meta = d.meta + changed.mapValues { (id, n) -> (d.meta[id] ?: GameMeta()).copy(favorite = n.favorite, favoriteAt = n.favoriteAt, hidden = n.hidden, hiddenAt = n.hiddenAt) })
        }
    }
    fun setGameEmulator(g: GameEntry, emuId: String?) = editMeta(g.id) { it.copy(emulatorId = emuId) }

    fun editMeta(id: String, f: (GameMeta) -> GameMeta) =
        store.update { d -> d.copy(meta = d.meta + (id to f(d.meta[id] ?: GameMeta()))) }

    /** Adds installed apps to the Android platform. The app's icon becomes the cover. */
    fun addAndroidApps(list: List<AppInfo>) {
        val have = data.value.games["android"].orEmpty().mapNotNull { it.extra }.toSet()
        val fresh = list.filter { it.pkg !in have }.map { a -> GameEntry(Scanner.gameId("app:" + a.pkg), "android", a.label, "app:" + a.pkg, 1, a.pkg) }
        if (fresh.isEmpty()) return
        viewModelScope.launch {
            val icons = withContext(Dispatchers.IO) { fresh.associate { g -> g.id to saveAppIcon(g) } }
            store.update { d ->
                var meta = d.meta
                icons.forEach { (id, path) -> if (path != null) meta = meta + (id to (meta[id] ?: GameMeta()).copy(cover = path)) }
                d.copy(games = d.games + ("android" to (d.games["android"].orEmpty() + fresh)), meta = meta)
            }
            say("Added " + fresh.size + if (fresh.size == 1) " app" else " apps")
            queueScrape("android", fresh.mapTo(HashSet()) { it.id })
        }
    }

    private fun saveAppIcon(g: GameEntry): String? = runCatching {
        val f = File(coversDir, "app_" + g.id + ".png")
        // the icon sits in the middle of a 2:3 card, so it is not cropped in the cover shape
        val icon = ctx.packageManager.getApplicationIcon(g.extra!!).toBitmap(256, 256)
        val card = android.graphics.Bitmap.createBitmap(400, 600, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(card)
        c.drawColor(0xFF1D2026.toInt())
        c.drawBitmap(icon, 72f, 172f, null)
        f.outputStream().use { card.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        f.path
    }.getOrNull()

    fun removeAndroidApp(g: GameEntry) = store.update { d ->
        d.copy(games = d.games + ("android" to d.games["android"].orEmpty().filter { it.id != g.id }), meta = d.meta - g.id)
    }

    /** Opens the app itself. No emulator, no launch method. */
    private fun playApp(g: GameEntry) {
        val pkg = g.extra ?: return
        if (ctx.packageManager.getLaunchIntentForPackage(pkg) == null) { fail(GameStart.appGone(g)); return }
        Sounds.play(FireSound.Launch)
        store.update { GameStart.played(it, g) }
        openApp(pkg)
    }

    fun addPcGame(title: String, appId: String) {
        val g = GameEntry(Scanner.gameId("manual:" + title + appId), "pc", title, "manual:$title", 1, appId.trim())
        store.update { d -> d.copy(games = d.games + ("pc" to (d.games["pc"].orEmpty() + g))) }
        queueScrape("pc", setOf(g.id))
    }

    // ---------- emulators ----------

    fun allEmulators(): List<EmulatorDef> = Catalog.all(data.value)

    /** [emuChecked]: until the installed apps are read every app counts as there. */
    private val starts get() = GameStart(data.value) { !emuChecked || isInstalled(it) }

    /** The app that made the game's file, when Hearth knows it. Only that app has the game built. */
    fun makerOf(g: GameEntry): EmulatorDef? = starts.makerOf(g)

    /** Looks at the files, so only for a start. See [GameStart]. */
    fun startOf(g: GameEntry): GameStart.Start = starts.startOf(g)

    /** The emulator picked for this game, else the app that made its file, else the platform's. */
    fun emulatorFor(g: GameEntry): EmulatorDef? = starts.emulatorFor(g)

    /** Which emulators are installed. Worked out once in the background, so screens only look it up. */
    private var installedIds by mutableStateOf<Set<String>>(emptySet())

    fun isInstalled(e: EmulatorDef): Boolean = e.id in installedIds

    fun emulatorsFor(systemId: String): List<EmulatorDef> {
        val cfg = systemCfg(systemId)
        val cat = Catalog.system(cfg?.catalogId ?: systemId)
        return allEmulators().filter { it.systems.contains(systemId) || it.systems.contains(cat?.id) || it.custom }
    }

    fun addCustomEmulator(e: EmulatorDef) {
        store.update { it.copy(customEmulators = it.customEmulators.filterNot { x -> x.id == e.id } + e) }
        refreshApps()
    }

    // ---------- launching ----------

    fun play(g: GameEntry, variantId: String? = null) {
        if (g.systemId == "android") { playApp(g); return }
        val d = data.value
        val sys = d.systems.find { it.id == g.systemId } ?: return
        // two presses in a row are one start
        if (looking || launching != null) return
        looking = true
        hostStopped = false
        // Hearth's colours go along with the start (see LaunchEngine.themeVars)
        LaunchEngine.themeVars = GameStart.themeVars(ctx, d.settings)
        Sounds.later()
        viewModelScope.launch {
            // the file first, before the sound and the Starting picture
            val start: GameStart.Start; val cfg: SystemCfg; val gone: LaunchResult?
            try {
                val (s, c, no) = withContext(Dispatchers.IO) {
                    val s = startOf(g)
                    val c = if (s.platform) sys else sys.copy(customLaunch = null)
                    Triple(s, c, LaunchEngine.fileGone(ctx, s.path, c, s.emu, d.meta[g.id], variantId))
                }
                start = s; cfg = c; gone = no
            } finally { looking = false }
            val emu = start.emu
            if (gone != null) {
                GameStart.record(store, g, emu, gone)
                notStarted(g, gone.says, gone.method, true)
                return@launch
            }
            Sounds.play(FireSound.Launch)
            // the same name goes along to Cauldron, so the words do not change when it takes over
            launching = named(g).title
            launchedSystem = g.systemId
            if (moving()) delay(350)
            val res = withContext(Dispatchers.Default) {
                LaunchEngine.launch(ctx, g.copy(path = start.path), cfg, Catalog.system(sys.catalogId ?: sys.id), emu, d.meta[g.id], variantId)
            }
            // Keep the Starting screen up until the game has taken over, so Hearth's own screen does not flash in between (Cauldron opens on
            // the same picture, so the two read as one). See [untilTakenOver].
            if (res.ok) {
                gameStarted(emu)
                untilTakenOver(snapshotFlow { hostStopped to hostFront })
            }
            launching = null
            GameStart.record(store, g, emu, res)
            if (!res.ok) notStarted(g, res.says, res.method, false)
        }
    }

    /** [play] looks for the game's file. */
    private var looking = false

    /** The window after a start that did not work. When the file is not there ([gone]) another method can't help, so it only has Close. */
    private fun notStarted(g: GameEntry, message: String, method: String, gone: Boolean) {
        dialog = if (gone) Dlg.Info(NOT_STARTED, message, bad = true) else Dlg.LaunchHelp(g, message, method)
    }

    fun variantsFor(g: GameEntry): List<LaunchVariant> = Catalog.variants(emulatorFor(g))

    fun variantsForSystem(systemId: String): List<LaunchVariant> {
        val id = systemCfg(systemId)?.emulatorId
        return Catalog.variants(allEmulators().find { it.id == id })
    }

    /** The id of the method that applies to this game now. */
    fun methodOf(g: GameEntry): LaunchVariant =
        LaunchEngine.variantFor(emulatorFor(g), systemCfg(g.systemId), data.value.meta[g.id])

    fun setGameVariant(g: GameEntry, id: String?) = editMeta(g.id) { it.copy(launchVariant = id) }
    fun setSystemVariant(systemId: String, id: String?) = updateSystem(systemId) { it.copy(launchVariant = id) }

    /** Saves the next method for this game and starts it. The player stops at the one that works. */
    fun tryNextMethod(g: GameEntry) {
        val list = variantsFor(g)
        val cur = methodOf(g)
        val next = list[(list.indexOfFirst { it.id == cur.id } + 1) % list.size]
        setGameVariant(g, next.id)
        dialog = null
        play(g, next.id)
    }

    fun teachShortcut(g: GameEntry) {
        val emu = emulatorFor(g)
        val pkg = emu?.let { LaunchEngine.installedPackage(ctx, it) }
        if (pkg == null) { fail("The emulator is not installed."); return }
        LearnState.pendingGameId = g.id
        ctx.packageManager.getLaunchIntentForPackage(pkg)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(it)
        }
        leaveWindows()
        dialog = Dlg.Info(
            "Teach a shortcut",
            "Hearth opened the emulator. Find this game there and add a home screen shortcut for it. Hearth must be your home app to receive it.",
        )
    }

    fun copyLog() {
        val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM)
        val text = buildString {
            append("Hearth ").append(BuildConfig.VERSION_NAME).append(" / Android ").append(Build.VERSION.RELEASE).append(" / ").append(Build.MODEL).append('\n')
            data.value.log.takeLast(30).forEach {
                append(fmt.format(Date(it.time))).append("  ").append(if (it.ok) "OK  " else "FAIL ").append(it.game).append(" [").append(it.emulator).append(if (it.method.isNotBlank()) ", " + it.method else "").append("] ")
                append(it.message).append('\n')
                if (it.command.isNotBlank()) append("    ").append(it.command).append('\n')
            }
        }
        val pics = pictureLog.last(80).let { if (it.isEmpty()) "" else "\nPictures\n" + it.joinToString("\n") + "\n" }
        val cm = ctx.getSystemService(ClipboardManager::class.java)
        cm.setPrimaryClip(ClipData.newPlainText("Hearth launch log", text + pics + lightsText()))
        say("Launch log copied")
    }

    // ---------- apps ----------

    /** Reads the installed apps off the main thread, then works out which emulators are among them. */
    fun refreshApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = ctx.packageManager
            val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.activitiesFor(main)
                .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
            val pkgs = list.map { it.pkg }.toSet()
            val labels = list.map { it.label.lowercase() }.toSet()
            installedIds = Catalog.all(data.value).filter { e ->
                e.packages.any { p ->
                    p in pkgs || runCatching { pm.packageInfoOf(p) }.isSuccess
                } || e.labels.any { it.lowercase() in labels }
            }.map { it.id }.toSet()
            apps = list.filter { it.pkg != ctx.packageName }
            emuChecked = true
        }
    }

    fun openApp(pkg: String) {
        ctx.packageManager.getLaunchIntentForPackage(pkg)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { ctx.startActivity(it) }
        }
    }

    /** True when an app can be removed here without Android's own prompt (root was granted). */
    val canUninstallSilently: Boolean get() = rootAvailable && data.value.settings.rootGranted

    /**
     * Uninstalls an app. With root this happens at once, after Hearth's own confirmation. Without it Android shows its own
     * prompt and the list refreshes when Hearth is shown again.
     */
    fun uninstallApp(pkg: String) {
        if (pkg == ctx.packageName) { fail("Hearth cannot remove itself"); return }
        val name = apps.firstOrNull { it.pkg == pkg }?.label ?: pkg
        if (canUninstallSilently) {
            viewModelScope.launch {
                busy = "Uninstalling $name"
                val ok = withContext(Dispatchers.IO) { Root.uninstall(pkg) }
                busy = null
                refreshApps()
                say(if (ok) "$name was uninstalled" else "Could not uninstall $name. System apps cannot be removed", bad = !ok)
            }
        } else {
            runCatching { ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { fail("Could not start the uninstall") }
        }
    }

    fun openAppInfo(pkg: String) {
        runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun openHomeSettings() {
        runCatching { ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    // ---------- root and the app switcher ----------

    /** True when the device has a su binary at all. Looked up once, it does not ask for root. */
    val rootAvailable: Boolean by lazy { Root.available() }
    var running by mutableStateOf<List<RunningApp>>(emptyList())
    /** 0 not loaded, 1 loading, 2 loaded, 3 root did not answer. */
    var runningState by mutableStateOf(0)

    private val sticks = StickLights(app)
    private val sticksOne = Mutex()
    /** The device has lights around its sticks that Hearth can set. */
    var stickLightsFound by mutableStateOf(false)
        private set
    /** For the diagnostics: what the device has instead, when they were not found. */
    private var lightNames: String? = null

    /** While the window "Match the sticks" is open: both sticks are white, the right one with these values. */
    private var stickTrial: StickTune? = null
    /** Shows the values on the sticks at once; null when the window is gone, then the accent comes back with the saved ones. */
    fun tryStick(t: StickTune?) { stickTrial = t; syncSticks() }
    fun saveStick(t: StickTune) = set { it.copy(stickRed = t.red, stickGreen = t.green, stickBlue = t.blue) }

    /** Runs when Hearth comes back and after a change of the accent colour: Retroid's own setting may have taken over meanwhile. */
    fun syncSticks(fresh: Boolean = false) {
        viewModelScope.launch {
            sticksOne.withLock {
                stickLightsFound = withContext(Dispatchers.IO) { sticks.found() }
                val s = data.value.settings
                if (!stickLightsFound) { if (s.rootGranted && lightNames == null) lightNames = withContext(Dispatchers.IO) { Root.lightNames() }; return@withLock }
                if (!s.stickLights || !s.rootGranted) return@withLock
                val rgb = app.hearth.home.ui.accentColors[s.accent.coerceIn(0, app.hearth.home.ui.accentColors.lastIndex)].toArgb() and 0xFFFFFF
                val trial = stickTrial
                val ok = withContext(Dispatchers.IO) { sticks.follow(if (trial != null) 0xFFFFFF else rgb, fresh, trial ?: s.stickTune) }
                if (!ok && fresh) { set { it.copy(stickLights = false) }; fail("Could not set the stick lights") }
            }
        }
    }

    /** The switch in Settings. Off brings back the colour the sticks had before. */
    fun setStickLights(on: Boolean) {
        if (on && !data.value.settings.rootGranted) { fail("Allow root first under Settings, System"); return }
        set { it.copy(stickLights = on) }
        if (on) syncSticks(fresh = true)
        else viewModelScope.launch { sticksOne.withLock { if (!withContext(Dispatchers.IO) { sticks.giveBack() }) fail("Could not set the stick lights back") } }
    }

    /** Asks for root, only when the player pressed the button. Magisk shows its own question. */
    fun requestRoot(onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            busy = "Waiting for the root question"
            val ok = withContext(Dispatchers.IO) { Root.grant() }
            busy = null
            set { it.copy(rootGranted = ok) }
            say(if (ok) "Root access allowed" else "Root was not allowed", bad = !ok)
            onDone(ok)
        }
    }

    fun revokeRoot() { if (data.value.settings.stickLights) setStickLights(false); set { it.copy(rootGranted = false) }; say("Root access turned off") }

    fun openSwitcher() {
        if (!data.value.settings.rootGranted) { fail("Allow root first under Settings, System"); return }
        open(Screen.Switcher)
        loadRunning()
    }

    fun loadRunning() {
        runningState = 1
        val installed = apps.associate { it.pkg to it.label }
        viewModelScope.launch(Dispatchers.IO) {
            val r = Root.running(installed, ctx.packageName)
            withContext(Dispatchers.Main) {
                if (r == null) { runningState = 3; running = emptyList() } else { running = r; runningState = 2 }
            }
        }
    }

    /** Stops one app. The package has to be one of the installed apps. */
    fun closeRunning(a: RunningApp) {
        if (apps.none { it.pkg == a.pkg }) return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { Root.forceStop(a.pkg).also { Root.removeTask(a.taskId) } }
            if (ok) { running = running.filterNot { it.pkg == a.pkg }; say("Closed " + a.label) } else fail("Could not close " + a.label)
        }
    }

    fun confirmCloseAll() {
        if (running.isEmpty()) return
        dialog = Dlg.Confirm("Close all " + running.size + " apps?", "Every app in this list is stopped. Hearth and system apps are not touched. Unsaved progress in those apps is lost.", yes = "Close all") {
            viewModelScope.launch {
                busy = "Closing apps"
                val list = running
                withContext(Dispatchers.IO) { list.forEach { a -> if (apps.any { it.pkg == a.pkg }) { Root.forceStop(a.pkg); Root.removeTask(a.taskId) } } }
                busy = null
                running = emptyList()
                say("Closed " + list.size + " apps")
            }
        }
    }

    // ---------- quick access menu ----------

    /** Select or the round button: opens or closes the menu. Does nothing while it is switched off or during setup. */
    fun toggleQam() {
        if (!BuildConfig.QAM || !data.value.settings.qam || current is Screen.FirstRun || setupSplash) return
        if (qam) { Sounds.down(); qam = false; return }
        if (dialog != null) return
        if (!qamUp) qamTab = "quick" // turned around on its way out, it stays on its tab
        qam = true
        refreshApps()
    }

    /** Wi-Fi or Bluetooth through root. Without root the menu opens Android's own panel instead. */
    fun rootToggle(what: String, on: Boolean) {
        if (!data.value.settings.rootGranted) return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { if (what == "wifi") Root.setWifi(on) else Root.setBluetooth(on) }
            if (!ok) fail("Could not switch " + (if (what == "wifi") "Wi-Fi" else "Bluetooth"))
        }
    }

    fun rootPower(reboot: Boolean) {
        if (!data.value.settings.rootGranted) return
        Sounds.play(FireSound.Power)
        viewModelScope.launch(Dispatchers.IO) { if (reboot) Root.reboot() else Root.powerOff() }
    }

    // ---------- artwork ----------

    fun coverOf(g: GameEntry): File? = data.value.meta[g.id]?.cover?.let { File(it) }?.takeIf { it.length() > 0 }

    fun currentScraper(): Scraper = Scrapers.all[data.value.settings.scraper.coerceIn(0, Scrapers.all.size - 1)]

    fun keyFor(s: Scraper): String {
        val st = data.value.settings
        return when (s.name) {
            "SteamGridDB" -> st.steamGridKey
            "TheGamesDB" -> st.gamesDbKey
            "IGDB" -> if (st.igdbId.isBlank() || st.igdbSecret.isBlank()) "" else st.igdbId + ":" + st.igdbSecret
            "ScreenScraper" -> if (st.ssDevId.isBlank() || st.ssDevPass.isBlank()) "" else listOf(st.ssDevId, st.ssDevPass, st.ssUser, st.ssPass).joinToString("|")
            else -> ""
        }
    }

    /** True when the scraper can be tried: it needs no key, or its key is entered. */
    fun usable(s: Scraper): Boolean = !s.needsKey() || keyFor(s).isNotBlank()

    /** The preferred scraper first, then every other one that can be tried. */
    fun chain(): List<Scraper> {
        val first = currentScraper()
        if (!data.value.settings.scraperFallback) return listOf(first)
        return (listOf(first) + Scrapers.all.filter { it !== first }).filter { usable(it) }
    }

    suspend fun fetchCovers(g: GameEntry, s: Scraper): Result<List<CoverCandidate>> = withContext(Dispatchers.IO) {
        val ratio = systemCfg(g.systemId)?.artRatio ?: "3:4"
        runCatching { s.searchFor(named(g), g.systemId.let { id -> systemCfg(id)?.catalogId ?: id }, ratio, keyFor(s)) }
    }

    private data class Saved(val source: String?, val error: String?, val answered: Boolean)

    /** Tries each scraper of the chain until one gives a cover that downloads. An error counts as "try the next one". One search per game at a time. */
    private suspend fun findAndSave(g: GameEntry): Saved = lockOf(g.id + "/cover").withLock {
        var err: String? = null
        var answered = false
        val before = data.value.meta[g.id]?.cover
        for (s in chain()) {
            val r = fetchCovers(g, s)
            // nothing for this platform is no failure: with no other source there is simply no cover
            if (r.exceptionOrNull() is NotForThis) continue
            if (r.isFailure) { err = s.name + ": " + (r.exceptionOrNull()?.message ?: "failed"); continue }
            answered = true
            for (c in r.getOrNull().orEmpty().take(3)) {
                val dest = download(g, "cover", c.url) ?: continue
                // chosen or removed by the player while this was looking: theirs counts
                if (data.value.meta[g.id]?.cover != before) { dest.delete(); return@withLock Saved(null, null, true) }
                putArt(g, "cover", dest.path, c.url, "search, " + s.name)
                return@withLock Saved(s.name, null, true)
            }
        }
        Saved(null, err, answered || err == null)
    }

    private val locks = HashMap<String, Mutex>()
    private fun lockOf(key: String) = locks.getOrPut(key) { Mutex() }

    /** Downloads a picture to a new file that is whole and safely on the disk, or gives null. */
    private suspend fun download(g: GameEntry, kind: String, url: String): File? {
        val dest = newArtFile(g, kind)
        val r = withContext(Dispatchers.IO) { runCatching { Pictures.receive(dest) { Net.download(url, it) } } }
        r.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it; pictureLog.add("not saved:", kind, g.title, Pictures.why(it)); return null }
        return dest
    }

    /** Notes the file at [path] as the picture of [kind] on what is known now. The old file goes only after that is saved. */
    private fun putArt(g: GameEntry, kind: String, path: String, url: String?, why: String, picked: Boolean = false) {
        val old = Pictures.of(data.value.meta[g.id], kind)
        editMeta(g.id) { m ->
            var n = Pictures.put(m, kind, path)
            if (picked) n = n.copy(userPicked = true, own = n.own + (kind to ""), artTried = n.artTried || kind != "cover")
            if (old != null && old != path && !artWindow) n = n.copy(artFrom = n.artFrom - File(old).name)
            n.from(path, url)
        }
        if (old != path) { dropArt(old); pictureLog.add(if (old == null) "saved" else "replaced", kind, g.title, why) }
    }

    private val oldFiles = LinkedHashSet<String>()
    private var oldFilesJob: kotlinx.coroutines.Job? = null
    /** Deletes a file nobody needs any more, but only once what is known is safely on the disk and names it no longer. */
    private fun deleteLater(path: String) {
        oldFiles += path
        if (oldFilesJob?.isActive == true) return
        oldFilesJob = viewModelScope.launch {
            while (oldFiles.isNotEmpty()) {
                delay(500)
                val batch = oldFiles.toList()
                oldFiles.clear()
                withContext(Dispatchers.IO) {
                    if (!store.saveNow()) return@withContext // not saved: better one file too many
                    val d = data.value
                    val used = d.meta.values.flatMapTo(HashSet()) { listOfNotNull(it.cover, it.hero, it.logo, it.wide) }
                    d.settings.bgImage?.let { used += it }
                    batch.forEach { if (it !in used) File(it).delete() }
                }
            }
        }
    }

    /** Compares what is noted with the files: links pictures again whose entry got lost. Returns the games that miss one whose file is really gone. */
    private suspend fun checkPictures(): Set<String> {
        // the player's own that have a copy beside the backups come from there
        if (hasStorageAccess()) {
            val back = withContext(Dispatchers.IO) { OwnPictures.bring(data.value, listOfNotNull(suiteDir(), Backup.oldDir()).map { OwnPictures.dir(it) }, coversDir) }
            back.links.forEach { l -> editMeta(l.game) { OwnPictures.put(it, l) }; pictureLog.add("brought back", l.kind, l.game, "from beside the backups") }
            back.background?.let { p -> set { it.copy(bgImage = p) } }
        }
        val d = data.value
        val r = withContext(Dispatchers.IO) { Pictures.check(d, coversDir) }
        val titles by lazy { d.games.values.flatten().associate { it.id to (d.meta[it.id]?.titleOverride ?: it.title) } }
        r.links.filter { l -> Pictures.of(data.value.meta[l.game], l.kind) == l.from }.forEach { l ->
            editMeta(l.game) { m -> if (Pictures.of(m, l.kind) != l.from) m else Pictures.put(m, l.kind, l.to).let { n -> if (l.from != null && File(l.from).name == File(l.to).name) n.copy(own = m.own) else n } }
            pictureLog.add("linked again", l.kind, titles[l.game] ?: l.game, if (l.from == null) "the entry was lost, the file was there" else "the entry named a file that is gone")
        }
        val lost = LinkedHashSet<String>()
        for ((id, kind) in r.lost) {
            val g = titles[id]?.let { d.games.values.flatten().find { g -> g.id == id } } ?: continue
            // an app's icon is not searched for, it is drawn again
            if (kind == "cover" && isAppIcon(g)) { withContext(Dispatchers.IO) { saveAppIcon(g) }; continue }
            pictureLog.add("lost", kind, titles[id] ?: id, if (File(Pictures.of(d.meta[id], kind).orEmpty()).name in r.broken) "the file was empty" else "the file is gone")
            lost += id
        }
        return lost
    }

    /** Only for the picture tests, which have no network: the pictures a source offers. */
    var testCandidates: (suspend (String) -> List<CoverCandidate>)? = null
    /** What is being saved in the window of pictures: the kind ("cover", "wide", "hero", "logo") and the address. */
    var savingArt by mutableStateOf<Pair<String, String>?>(null)
    /** True while the window of pictures is open: pictures that were replaced stay until it closes, so a choice can be taken back. */
    private var artWindow = false
    private val artOld = HashSet<String>()

    fun openArtWindow() { artWindow = true }
    fun closeArtWindow(id: String) {
        artWindow = false
        val m = data.value.meta[id]
        val used = setOfNotNull(m?.cover, m?.hero, m?.logo, m?.wide)
        (artOld - used).forEach { deleteLater(it) }
        artOld.clear()
        val names = used.map { File(it).name }.toSet()
        if (m != null && m.artFrom.keys.any { it !in names }) editMeta(id) { it.copy(artFrom = it.artFrom.filterKeys { n -> n in names }) }
    }
    private fun dropArt(path: String?) { if (path == null) return; if (artWindow) artOld += path else deleteLater(path) }

    /** A short code of a picture's address, without the login some sources put into it. */
    fun artCode(url: String): String = java.security.MessageDigest.getInstance("SHA-1")
        .digest(url.replace(Regex("([?&])(devid|devpassword|ssid|sspassword)=[^&]*"), "$1").toByteArray()).take(8).joinToString("") { "%02x".format(it) }
    private fun GameMeta.from(path: String?, url: String?): GameMeta =
        if (path == null || url == null) this else copy(artFrom = artFrom + (File(path).name to artCode(url)))

    fun artPath(m: GameMeta?, kind: String): String? = if (kind == "cover") m?.cover else artOf(m, kind)

    /** A picture chosen in the window: it is saved while the window stays open. The last choice counts; when the download fails the old one stays. */
    fun chooseArt(g: GameEntry, kind: String, url: String) {
        val mine = kind to url
        savingArt = mine
        viewModelScope.launch {
            val dest = download(g, kind, url)
            if (savingArt !== mine) { dest?.delete(); return@launch }
            savingArt = null
            if (dest == null) { fail("Could not download the picture"); return@launch }
            useArt(g, kind, dest.path, url)
        }
    }

    /** The player picked the picture that is in use already, wherever it came from: now it is theirs. */
    fun keepArt(g: GameEntry, kind: String) {
        val m = data.value.meta[g.id] ?: return
        if (Pictures.of(m, kind) != null && kind !in m.own) editMeta(g.id) { it.copy(userPicked = true, own = it.own + (kind to "")) }
    }

    /** Makes the file at [path] the picture of [kind]. */
    fun useArt(g: GameEntry, kind: String, path: String, url: String? = null) {
        putArt(g, kind, path, url, "chosen by the player", picked = true)
    }

    fun setCoverFromUri(g: GameEntry, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val dest = newArtFile(g, "cover")
            val ok = runCatching { ctx.contentResolver.openInputStream(uri)!!.use { Pictures.receive(dest, it) } }.isSuccess
            withContext(Dispatchers.Main) {
                if (ok) useArt(g, "cover", dest.path) else fail("Could not read that image")
            }
        }
    }

    /** The app's own icon, saved as the placeholder cover of an Android platform game. A scraped cover replaces it. */
    private fun isAppIcon(g: GameEntry) = g.systemId == "android" && data.value.meta[g.id]?.cover?.substringAfterLast('/')?.startsWith("app_") == true

    /** A new file name every time, so the pictures on screen reload when a cover is replaced. */
    private fun newArtFile(g: GameEntry, kind: String) = File(coversDir, g.id + "-" + kind + "-" + System.currentTimeMillis() + ".img")

    fun clearCover(g: GameEntry) = clearArt(g, "cover")

    private fun removed(g: GameEntry, kind: String) = kind in data.value.meta[g.id]?.artRemoved.orEmpty()
    /** The games no source answered for in the pass that runs, and why. */
    private val unanswered = LinkedHashSet<String>()
    private var lastFailure: String? = null

    /**
     * Covers for the games of a platform that have none: the preferred source first, then the others one by one. With [force] also for the ones that have
     * one, except where the player chose artwork. [auto]: nobody asked, so a cover the player removed stays away. Returns how many were found.
     */
    private suspend fun coversPass(systemId: String, force: Boolean = false, auto: Boolean = false, only: Set<String>? = null): Int {
        val list = data.value.games[systemId].orEmpty().filter { only == null || it.id in only }
            .filter { (force && !mine(it)) || (coverOf(it) == null && !(auto && removed(it, "cover"))) || isAppIcon(it) }.map { named(it) }
        if (list.isEmpty()) return 0
        var done = 0
        var bad = 0
        val name = systemCfg(systemId)?.name ?: ""
        stoppable = true
        try {
            for ((n, g) in list.withIndex()) {
                busy = "Covers " + name + " " + (n + 1) + " of " + list.size
                val r = findAndSave(g)
                if (r.source != null) { done++; bad = 0 }
                else if (!r.answered) { bad++; unanswered += g.id; lastFailure = r.error; if (bad >= 4) { list.drop(n + 1).forEach { unanswered += it.id }; break } }
                else bad = 0
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            tell("Stopped. Found " + counted(done, "cover"), answer = true)
            throw e
        } finally {
            busy = null
            stoppable = false
        }
        return done
    }

    /** The player chose or uploaded artwork for this game. */
    fun mine(g: GameEntry) = data.value.meta[g.id]?.userPicked == true

    /** Sources that can give game details, in the order they are tried. Only those with a key entered. */
    fun detailSources(): List<String> = buildList {
        val st = data.value.settings
        if (st.gamesDbKey.isNotBlank()) add("TheGamesDB")
        if (st.igdbId.isNotBlank() && st.igdbSecret.isNotBlank()) add("IGDB")
        if (st.ssDevId.isNotBlank() && st.ssDevPass.isNotBlank()) add("ScreenScraper")
    }

    /** One game's details: the first source that has something wins, and later sources fill what it left empty. */
    private fun lookUpDetails(g: GameEntry, sources: List<String>): GameInfo? {
        var got: GameInfo? = null
        val st = data.value.settings
        val sysId = systemCfg(g.systemId)?.catalogId ?: g.systemId
        for (src in sources) {
            val r = runCatching {
                when (src) {
                    "TheGamesDB" -> Scrapers.TheGamesDb.details(g.title, st.gamesDbKey)
                    "IGDB" -> Scrapers.Igdb.details(g.title, st.igdbId + ":" + st.igdbSecret)
                    else -> Scrapers.ScreenScraper.details(g, sysId, keyFor(Scrapers.ScreenScraper))
                }
            }
            val info = r.getOrNull() ?: continue
            val cur = got
            got = if (cur == null) info else GameInfo(cur.released ?: info.released, cur.genre ?: info.genre, cur.developer ?: info.developer, cur.publisher ?: info.publisher, cur.summary ?: info.summary)
            val c = got
            if (c.released != null && c.genre != null && c.developer != null && c.publisher != null && c.summary != null) break
        }
        return got
    }

    /** Release date, genre, developer, publisher and summary for every game of a system that has none yet. TheGamesDB first, then IGDB, then ScreenScraper, using the ones with a key. Returns how many were found, or -1 without any key. */
    private suspend fun detailsPass(systemId: String, force: Boolean = false, only: Set<String>? = null): Int {
        val sources = detailSources()
        if (sources.isEmpty()) return -1
        val list = data.value.games[systemId].orEmpty().filter { only == null || it.id in only }
            .filter { g -> val m = data.value.meta[g.id]; force || (m?.summary == null && m?.released == null) }.map { named(it) }
        if (list.isEmpty()) return 0
        var done = 0
        val name = systemCfg(systemId)?.name ?: ""
        stoppable = true
        try {
            for ((n, g) in list.withIndex()) {
                busy = "Details " + name + " " + (n + 1) + " of " + list.size
                val info = withContext(Dispatchers.IO) { lookUpDetails(g, sources) } ?: continue
                editMeta(g.id) { it.copy(released = info.released, genre = info.genre, developer = info.developer, publisher = info.publisher, summary = info.summary) }
                done++
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            tell("Stopped. Found details for " + counted(done, "game"), answer = true)
            throw e
        } finally {
            busy = null
            stoppable = false
        }
        return done
    }

    /**
     * Replaces artwork and/or details for the chosen platforms. what: 0 artwork, 1 details, 2 both.
     * Pictures the player chose or uploaded stay unless [includeMine]. Old files go only when a new one is saved.
     */
    fun replaceLibrary(systemIds: List<String>, what: Int, includeMine: Boolean) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            val sources = detailSources()
            val art = what != 1
            val details = what != 0
            if (details && sources.isEmpty() && !art) { fail("Details need a key. Enter one in Settings, Artwork"); return@launch }
            var covers = 0
            var infos = 0
            var total = 0
            stoppable = true
            try {
                for (id in systemIds) {
                    val name = systemCfg(id)?.name ?: ""
                    val list = data.value.games[id].orEmpty().filter { details || includeMine || data.value.meta[it.id]?.userPicked != true }.map { named(it) }
                    for ((n, g) in list.withIndex()) {
                        busy = "Replacing " + name + " " + (n + 1) + " of " + list.size
                        total++
                        if (art && (includeMine || data.value.meta[g.id]?.userPicked != true)) {
                            if (findAndSave(g).source != null) covers++
                            fetchArt(g)
                        }
                        if (details && sources.isNotEmpty()) {
                            val info = withContext(Dispatchers.IO) { lookUpDetails(g, sources) }
                            if (info != null) {
                                editMeta(g.id) { it.copy(released = info.released, genre = info.genre, developer = info.developer, publisher = info.publisher, summary = info.summary) }
                                infos++
                            }
                        }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                tell("Stopped after " + counted(total, "game"), answer = true)
                throw e
            } finally {
                busy = null
                stoppable = false
            }
            say("Replaced " + listOfNotNull(if (art) counted(covers, "cover") else null, if (details) "details for " + counted(infos, "game") else null).joinToString(" and ") + " in " + counted(total, "game"))
        }
    }

    /** "Get missing artwork", for every platform or for one. */
    fun getMissingArt(systemId: String? = null) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            var covers = 0
            var arts = 0
            lastFailure = null
            for (s in systemId?.let { listOf(it) } ?: data.value.systems.map { it.id }) {
                covers += coversPass(s)
                arts += artPass(s)
            }
            val why = lastFailure
            if (covers + arts > 0) say("Found " + counted(covers, "cover") + " and " + counted(arts, "background picture"))
            else if (why != null) failed(NO_ANSWER, "artwork", java.io.IOException(why)) else tell("No missing artwork found")
        }
    }

    /** "Get missing details", for every platform or for one. */
    fun getMissingDetails(systemId: String? = null) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            var n = 0
            for (s in systemId?.let { listOf(it) } ?: data.value.systems.map { it.id }) {
                val r = detailsPass(s)
                if (r < 0) { fail("Details need a key. Enter one in Settings, Artwork"); return@launch }
                n += r
            }
            if (n == 0) tell("No missing details found") else say("Found details for " + counted(n, "game"))
        }
    }

    /**
     * Gets artwork and details in the background, each only when its own switch is on, one platform after the other: for a platform that was just set up,
     * or with [only] for the games that are new in one. The player can stop it with B. During the first setup nothing is looked for: [finishFirstRun]
     * does it for every platform, when the keys are in and a backup is restored.
     */
    fun queueScrape(systemId: String, only: Set<String>? = null) {
        if (!data.value.settings.firstRunDone) return
        if (data.value.settings.let { !it.autoCover && !it.autoDetails }) return
        scrapeQueue[systemId] = if (only == null || (systemId in scrapeQueue && scrapeQueue[systemId] == null)) null else scrapeQueue[systemId].orEmpty() + only
        if (scrapeJob?.isActive == true) return
        val job = viewModelScope.launch {
            var covers = 0
            var arts = 0
            var details = 0
            val asked = HashSet<String>()
            unanswered.clear()
            try {
                while (keyArtRunning) delay(500)
                while (scrapeQueue.isNotEmpty()) {
                    val id = scrapeQueue.keys.first()
                    val games = scrapeQueue.remove(id)
                    if (systemCfg(id) == null) continue
                    if (data.value.settings.autoCover) {
                        asked += games ?: data.value.games[id].orEmpty().map { it.id }
                        covers += coversPass(id, auto = true, only = games)
                        arts += artPass(id, only = games)
                    }
                    if (data.value.settings.autoDetails) details += detailsPass(id, only = games).coerceAtLeast(0)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                scrapeQueue.clear()
                throw e
            }
            // nobody asked for it, so it only speaks up when there is something
            val found = listOfNotNull(if (covers > 0) counted(covers, "cover") else null, if (arts > 0) counted(arts, "background picture") else null, if (details > 0) "details for " + counted(details, "game") else null)
            if (found.isNotEmpty()) say("Found " + found.joinToString(", "))
            // no source answered for some of them: they, and only they, are tried again once there is a connection
            set { it.copy(artWaiting = (it.artWaiting.filter { id -> id !in asked } + unanswered).distinct()) }
            tryWaiting(waitTries + 1)
        }
        scrapeJob = job
        fetchJob = job
    }

    private var waitTries = 0
    /** Looks again for the new games that got no answer, after a while and with a connection, a few times until Hearth is started again. */
    private fun tryWaiting(tries: Int) {
        waitTries = tries
        if (data.value.settings.artWaiting.isEmpty()) { waitTries = 0; return }
        if (tries > 4 || !data.value.settings.autoCover) return
        waitJob?.cancel()
        waitJob = viewModelScope.launch {
            delay(60_000L * tries)
            while (!Net.online(ctx)) delay(10_000)
            while (keyArtRunning || busy != null || scrapeJob?.isActive == true) delay(500)
            val ids = data.value.settings.artWaiting.toSet()
            // the platforms first, so one pass takes all of them
            val by = data.value.games.mapValues { (_, l) -> l.map { it.id }.filterTo(HashSet()) { it in ids } }.filterValues { it.isNotEmpty() }
            if (by.isEmpty()) set { it.copy(artWaiting = emptyList()) }
            by.forEach { (sys, games) -> queueScrape(sys, games) }
        }
    }

    // ---------- a new SteamGridDB key ----------

    /** Saves the key, tries it, and then fetches all missing artwork. A key that did not change starts nothing. */
    fun saveSteamGridKey(raw: String) {
        val key = raw.trim()
        val old = data.value.settings.steamGridKey
        set {
            it.copy(
                steamGridKey = key, artPending = it.artPending && (key.isNotBlank() || !it.firstRunDone),
                steamGridBad = it.steamGridBad && key == old, keysFromBackup = if (key == old) it.keysFromBackup else it.keysFromBackup - "steamGridKey",
            )
        }
        if (key.isBlank() || (key == old && key != keyToRetry)) return
        keyToRetry = null
        keyCheckJob?.cancel()
        keyCheckJob = viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { Scrapers.SteamGridDb.accepts(key) } }.getOrNull()
            if (data.value.settings.steamGridKey != key) return@launch
            if (ok != true) {
                keyToRetry = key
                if (ok == false) set { it.copy(steamGridBad = true) }
                fail(if (ok == false) "SteamGridDB did not accept this key" else "SteamGridDB did not answer. Save the key again when you are online")
                return@launch
            }
            set { it.copy(steamGridBad = false) }
            if (!data.value.settings.autoCover) { say("SteamGridDB accepted the key"); return@launch }
            if (currentScraper() !== Scrapers.SteamGridDb && !data.value.settings.scraperFallback) {
                while (dialog != null) delay(300)
                ask(Dlg.Confirm(
                    "Make SteamGridDB the preferred source?",
                    "The key works. " + currentScraper().name + " is the preferred source and \"Try the other sources too\" is off, so SteamGridDB is not used for covers yet.",
                    danger = false, yes = "Use SteamGridDB",
                ) {
                    set { it.copy(scraper = Scrapers.all.indexOf(Scrapers.SteamGridDb)) }
                    startMissingArt("SteamGridDB is the preferred source now")
                })
                return@launch
            }
            startMissingArt("SteamGridDB accepted the key")
        }
    }

    /**
     * Fetches every missing cover and background on all platforms, after any scan or artwork download that is running. With [only] just what these games
     * lost. During the first setup it only takes a note: [finishFirstRun] starts it. By itself (no [message]) it waits for a connection first.
     * When no source answers it tries again a little later, and at the next start.
     */
    private fun startMissingArt(message: String?, only: Set<String>? = null) {
        if (only == null) set { it.copy(artPending = true) }
        if (!data.value.settings.firstRunDone) { if (message != null) say("$message. Artwork follows after the setup"); return }
        keyArtJob?.cancel()
        keyArtJob = viewModelScope.launch {
            val me = kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]
            if (message != null) say(message)
            var tries = 0
            while (true) {
                if (message == null || tries > 0) while (!Net.online(ctx)) delay(10_000)
                while (keyArtRunning || busy != null || scrapeJob?.isActive == true || fetchJob?.let { it !== me && it.isActive } == true) delay(500)
                if (missingArtPass(message.takeIf { tries == 0 }, only)) break
                if (++tries > 4) break
                delay(60_000L * tries)
            }
        }
    }

    /** Returns true when it is finished: every game got an answer from a source, also when that was "nothing". */
    private suspend fun missingArtPass(message: String?, only: Set<String>?): Boolean {
        val lost = checkPictures()
        fun needsCover(g: GameEntry) = (coverOf(g) == null && !removed(g, "cover") && (only == null || data.value.meta[g.id]?.cover != null)) || (only == null && isAppIcon(g))
        fun needsArt(g: GameEntry) = canFetchArt() && if (only == null) artMissing(data.value.meta[g.id]) else artGone(data.value.meta[g.id])
        val list = data.value.systems.flatMap { data.value.games[it.id].orEmpty() }.filter { only == null || it.id in only || it.id in lost }.filter { needsCover(it) || needsArt(it) }
        if (list.isEmpty()) {
            if (only == null) set { it.copy(artPending = false) }
            if (message != null) say("$message. No artwork is missing")
            return true
        }
        var covers = 0
        var arts = 0
        var bad = 0
        var open = false
        var lastErr: String? = null
        keyArtRunning = true
        // a fetch started by hand cancels this one, as it does with every other fetch
        fetchJob = kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]
        stoppable = true
        try {
            for ((n, g) in list.withIndex()) {
                busy = "Artwork " + (n + 1) + " of " + list.size
                var answered = true
                if (needsCover(g)) {
                    val r = findAndSave(named(g))
                    if (r.source != null) covers++
                    if (!r.answered) { answered = false; lastErr = r.error ?: lastErr } else if (r.source == null) forget(g, "cover")
                }
                if (needsArt(g)) {
                    val r = lookUpArt(g, onlyMissing = true)
                    if (r.found) arts++
                    if (!r.answered) answered = false
                }
                if (answered) bad = 0 else { bad++; open = true }
                if (bad >= 4) break
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            tell("Stopped. Found " + counted(covers, "cover"), answer = true)
            throw e
        } finally {
            busy = null
            stoppable = false
            keyArtRunning = false
        }
        if (bad >= 4 && message != null) failed(NO_ANSWER, "artwork", java.io.IOException(lastErr ?: "no answer"))
        else if (message != null || covers + arts > 0) say("Found " + counted(covers, "cover") + " and " + counted(arts, "background picture"))
        // without an answer (offline, say) the rest is tried again
        if (open) return false
        if (only == null) set { it.copy(artPending = false) }
        return true
    }

    /** The file is gone and every source said it has none: the entry goes too, or it would be looked for at every start. */
    private fun forget(g: GameEntry, kind: String) {
        val p = Pictures.of(data.value.meta[g.id], kind) ?: return
        if (Pictures.there(p)) return
        editMeta(g.id) { if (Pictures.of(it, kind) == p) Pictures.put(it, kind, null) else it }
        pictureLog.add("gone", kind, g.title, "no source has one")
    }

    // ---------- hero, logo and landscape art ----------

    /** SteamGridDB first (it has all three), then the rest of the chain. Only sources that can be tried. */
    private fun artChain(): List<Scraper> {
        val first = Scrapers.SteamGridDb
        return ((if (usable(first)) listOf(first) else emptyList()) + chain().filter { it !== first }).filter { it.hasArt }
    }

    fun canFetchArt(): Boolean = artChain().isNotEmpty()

    /** [answered]: a source could be asked. [sure]: all of them could, so what is not here does not exist. */
    private class FoundArt(val art: GameArt, val answered: Boolean, val sure: Boolean)

    private suspend fun findArt(g: GameEntry, want: List<String>): FoundArt {
        var got = GameArt(null, null, null)
        var answered = false
        var sure = true
        for (s in artChain()) {
            if (want.all { got.of(it) != null }) break
            val r = withContext(Dispatchers.IO) { runCatching { s.art(g, systemCfg(g.systemId)?.catalogId ?: g.systemId, keyFor(s)) } }
            val a = r.getOrNull()
            if (a == null) { sure = false; continue }
            got = got.or(a)
            answered = answered || a.sure || !a.isEmpty()
            sure = sure && a.sure
        }
        return FoundArt(got, answered, sure)
    }

    /** [kind] is "wide", "hero" or "logo". */
    suspend fun fetchArtCandidates(g: GameEntry, s: Scraper, kind: String): Result<List<CoverCandidate>> = withContext(Dispatchers.IO) {
        runCatching { s.artCandidates(named(g), systemCfg(g.systemId)?.catalogId ?: g.systemId, keyFor(s), kind) }
    }
    private fun artOf(m: GameMeta?, kind: String): String? = when (kind) { "wide" -> m?.wide; "logo" -> m?.logo; else -> m?.hero }
    fun setArtFromUri(g: GameEntry, uri: Uri, kind: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val dest = newArtFile(g, kind)
            val ok = runCatching { ctx.contentResolver.openInputStream(uri)!!.use { Pictures.receive(dest, it) } }.isSuccess
            withContext(Dispatchers.Main) {
                if (!ok) { fail("Could not read that image"); return@withContext }
                useArt(g, kind, dest.path)
            }
        }
    }
    /** The player removes a picture: Hearth does not bring it back by itself. */
    fun clearArt(g: GameEntry, kind: String) {
        val old = Pictures.of(data.value.meta[g.id], kind)
        editMeta(g.id) { Pictures.put(it, kind, null).let { m -> m.copy(artRemoved = m.artRemoved + kind) } }
        dropArt(old)
        if (old != null) pictureLog.add("removed", kind, g.title, "by the player")
    }

    // ---------- emulator install ----------

    /** Opens the emulator's Google Play entry. */
    fun openPlay(pkg: String) {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { ctx.startActivity(i) }.isFailure) {
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { fail("Could not open Google Play") }
        }
    }

    /** Downloads the chosen release file of an emulator and hands it to Android's installer. Asks for the install permission first, once. */
    fun installFromRelease(emu: EmulatorDef, rel: EmuRelease, asset: ReleaseAsset) {
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            dialog = Dlg.Confirm(
                "Allow Hearth to install apps",
                "Android needs your OK once before Hearth can install an app. Hearth only installs emulators from their official GitHub releases, and Android still asks you to confirm every install. Continue opens the Android setting.",
                danger = false, yes = "Continue", no = "Not now",
            ) {
                runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            return
        }
        dialog = null
        viewModelScope.launch {
            download = Download(emu.name, "Downloading")
            busy = "Downloading " + emu.name
            val res = withContext(Dispatchers.IO) { runCatching { Installer.download(ctx, rel, asset, emu) { download = download?.copy(progress = it) } } }
            busy = null
            download = null
            res.onSuccess { chime(); Updater.install(ctx, it) }.onFailure {
                noteError("install of " + emu.name, it)
                dialog = Dlg.Info("Could not install " + emu.name, "The download did not work. Check the internet connection and try again. The details are in the launch log (Settings, System).", bad = true)
            }
        }
    }

    private class ArtResult(val found: Boolean, val answered: Boolean)

    /** Looks up hero, logo and landscape art of one game and stores what it finds. Returns true when something was found. */
    suspend fun fetchArt(g: GameEntry, onlyMissing: Boolean = false): Boolean = lookUpArt(g, onlyMissing).found

    /** One search per game at a time. It changes only the kinds it found something for. */
    private suspend fun lookUpArt(g0: GameEntry, onlyMissing: Boolean): ArtResult = lockOf(g0.id).withLock {
        val g = named(g0)
        val before = data.value.meta[g.id]
        // a picture that is there stays, also one the player chose, and one that was removed does not come back by itself
        val want = Pictures.KINDS.filter { it != "cover" }.filter { k -> !onlyMissing || (!removed(g, k) && !Pictures.there(Pictures.of(before, k))) }
        if (want.isEmpty()) return@withLock ArtResult(false, true)
        val r = findArt(g, want)
        var found = false
        var failed = false
        for (k in want) {
            val url = r.art.of(k)
            if (url == null) { if (r.sure && r.answered) forget(g, k); continue }
            val dest = download(g, k, url)
            if (dest == null) { failed = true; continue }
            // chosen or removed by the player while this was looking: theirs counts
            if (Pictures.of(data.value.meta[g.id], k) != Pictures.of(before, k) || (onlyMissing && removed(g, k))) { dest.delete(); continue }
            putArt(g, k, dest.path, url, "search")
            found = true
        }
        if (r.answered && !failed) editMeta(g.id) { it.copy(artTried = true) }
        ArtResult(found, r.answered)
    }

    /** A picture that is noted, but its file is gone: a restored backup knows where the pictures were, but does not bring them. */
    private fun artGone(m: GameMeta?): Boolean = m != null && listOfNotNull(m.hero, m.logo, m.wide).any { !Pictures.there(it) }
    /** No background yet, or a picture whose file is gone. */
    private fun artMissing(m: GameMeta?): Boolean = (m?.hero == null && "hero" !in m?.artRemoved.orEmpty()) || artGone(m)

    private val artBusy = HashSet<String>()
    private val artLooked = HashSet<String>()

    /** Showcase and the game page call this for the game on screen: it looks once, in the background. Without an answer it looks again the next time. */
    fun ensureArt(g: GameEntry) {
        val m = data.value.meta[g.id]
        // looks once per game and session whenever there is no background yet, however the game got its other pictures
        if (g.id in artBusy || g.id in artLooked || !artMissing(m) || !canFetchArt() || !Net.online(ctx)) return
        artBusy.add(g.id)
        viewModelScope.launch { try { if (lookUpArt(g, onlyMissing = true).answered) artLooked.add(g.id) } finally { artBusy.remove(g.id) } }
    }

    /** Backgrounds, logos and wide covers of a platform: all of them, or without [force] what is not there yet. Returns how many games got something. */
    private suspend fun artPass(systemId: String, force: Boolean = false, only: Set<String>? = null): Int {
        if (!canFetchArt()) return 0
        val list = data.value.games[systemId].orEmpty().filter { only == null || it.id in only }.filter { g -> (force && !mine(g)) || artMissing(data.value.meta[g.id]) }
        if (list.isEmpty()) return 0
        var done = 0
        var bad = 0
        val name = systemCfg(systemId)?.name ?: ""
        stoppable = true
        try {
            for ((n, g) in list.withIndex()) {
                busy = "Backgrounds " + name + " " + (n + 1) + " of " + list.size
                val r = lookUpArt(g, onlyMissing = !force || mine(g))
                if (r.found) done++
                if (r.answered) bad = 0 else { bad++; unanswered += g.id; if (bad >= 4) { list.drop(n + 1).forEach { unanswered += it.id }; break } }
            }
        } finally {
            busy = null
            stoppable = false
        }
        return done
    }

    /** "Download again" for one game or a whole platform: asks what, then [get] does it. 0 artwork, 1 details, 2 both. */
    fun askAgain(name: String, /** The game has artwork the player chose, and it goes too. */ mine: Boolean = false, get: (Int) -> Unit) {
        val warn = "Replaces the pictures you chose yourself too"
        dialog = Dlg.Pick(
            "Download again", listOf("Artwork", "Details", "Both"), -1, of = name,
            subs = listOf(if (mine) warn else "Cover, background and logo", "Release date, genre, description and more", if (mine) warn else null), solid = true, onPick = get,
        )
    }

    /** What "Download again" says at its end. [details] null: there is no source with a key. */
    private fun sayAgain(what: Int, art: Boolean, details: Boolean?) {
        val none = "Details need a key. Enter one in Settings, Artwork"
        when {
            what == 0 -> if (art) say("Artwork updated") else tell("No new artwork found")
            what == 1 -> if (details == null) fail(none) else if (details) say("Details updated") else tell("No new details found")
            details == null -> say((if (art) "Artwork updated. " else "No new artwork. ") + "Details need a key, see Settings, Artwork", 5000, ok = if (art) true else null)
            art && details -> say("Artwork and details updated")
            art -> say("Artwork updated. No new details found")
            details -> say("Details updated. No new artwork found")
            else -> tell("No new artwork or details found")
        }
    }

    /** Gets everything again for every game of a platform. The old is replaced when something new is found; artwork the player chose stays. */
    fun getAgain(systemId: String, what: Int) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            var art = 0
            var details = 0
            if (what != 1) { art = coversPass(systemId, force = true); art += artPass(systemId, force = true) }
            if (what != 0) details = detailsPass(systemId, force = true)
            sayAgain(what, art > 0, if (details < 0) null else details > 0)
        }
    }

    fun getAgain(g: GameEntry, what: Int) {
        viewModelScope.launch {
            busy = "Getting " + (if (what == 0) "artwork" else if (what == 1) "details" else "artwork and details") + " for " + g.title
            val named = named(g)
            val sources = detailSources()
            var art = false
            var details = false
            try {
                if (what != 1) {
                    val old = data.value.meta[g.id]
                    art = findAndSave(named).source != null
                    if (fetchArt(g)) art = true
                    // when none of the player's own pictures is left, nothing here is theirs any more
                    editMeta(g.id) { m -> if (listOf("cover", "hero", "logo", "wide").all { k -> Pictures.of(m, k) == null || Pictures.of(m, k) != Pictures.of(old, k) }) m.copy(userPicked = false) else m }
                }
                if (what != 0 && sources.isNotEmpty()) {
                    val info = withContext(Dispatchers.IO) { lookUpDetails(named, sources) }
                    if (info != null) {
                        editMeta(g.id) { it.copy(released = info.released, genre = info.genre, developer = info.developer, publisher = info.publisher, summary = info.summary) }
                        details = true
                    }
                }
            } finally { busy = null }
            sayAgain(what, art, if (sources.isEmpty()) null else details)
        }
    }

    /** Opens the dialog that waits for the player to press the button that should confirm. */
    fun askConfirmButton() {
        dialog = Dlg.Info(LEARN_CONFIRM_TITLE, "Then choose the letter on it.")
    }

    /** In the setup the step is done with the answer, so the focus goes on to Next. The button is known by how the controller reports it, "A" or "B". What is printed on it only the player can see. */
    fun learnConfirm(keyCode: Int) {
        val isB = keyCode == android.view.KeyEvent.KEYCODE_BUTTON_B
        byHand("confirm")
        // the print does not change with the layout, so the letter follows the button until the question is answered
        set { x -> x.copy(nintendoLayout = isB, confirmLetter = if (x.confirmLetter.isBlank() || x.nintendoLayout == isB) x.confirmLetter else if (x.confirmLetter == "A") "B" else "A") }
        val now = data.value.settings.confirmLetter.ifBlank { if (isB) "B" else "A" }
        dialog = Dlg.Pick("Which letter is on that button?", listOf("A", "B"), if (now == "B") 1 else 0, next = if (current is Screen.FirstRun) focusOnceChosen else null, solid = true) { i ->
            set { x -> x.copy(confirmLetter = if (i == 1) "B" else "A") }
            say("Confirm button set")
        }
    }

    /** "Button layout" in Settings: the button with this letter confirms from now on. */
    fun confirmWith(letter: String) = set { x -> x.copy(nintendoLayout = Letters.of(x).layout(letter), confirmLetter = if (x.confirmLetter.isBlank()) "" else letter) }

    companion object {
        private const val NO_ANSWER = "No source answered. Check the internet, then try again"
        /** What is going on while the folders are read; ": SNES" after it where that fits. */
        const val LOOKING = "Looking for new games"
        /** The lines of [busy] beside which the buttons of a page work: each of these changes one game after the other and never everything at once. */
        private val BESIDE = listOf(LOOKING, "Artwork ", "Covers ", "Backgrounds ", "Details ", "Replacing ", "Getting ", "Downloading ")
        const val LEARN_CONFIRM_TITLE = "Press the button you use to confirm"
    }

    fun showScanReport(systemId: String) {
        val sys = systemCfg(systemId) ?: return
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) { Scanner.report(sys) }
            dialog = Dlg.Info("Scan report", text)
        }
    }

    // ---------- backup, import, updates ----------

    private fun notCopied(n: Int) = counted(n, "picture") + " of yours could not be copied"

    fun backupNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val s = data.value.settings
            ensureSuite()
            if (suiteAway()) { withContext(Dispatchers.Main) { fail("Hearth folder not found") }; return@launch }
            val r = runCatching { Backup.write(store, s.backupKeys, suiteDir()) }
            withContext(Dispatchers.Main) {
                r.onSuccess {
                    set { x -> x.copy(lastBackup = System.currentTimeMillis()) }
                    val where = "Saved " + it.file.name
                    if (it.missing == 0) say(where) else say(where + ". " + notCopied(it.missing), 6000)
                }
                    .onFailure { failed("The backup could not be saved. Check file access and free space", "backup", it) }
            }
        }
    }

    /** Goes up with every backup restored in the setup: then the focus goes to what comes next, also when the step stays open. */
    var restores by mutableStateOf(0)
        private set

    fun restore(f: File) {
        val setup = !data.value.settings.firstRunDone || current is Screen.FirstRun
        val step = firstRunStep
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { Backup.restore(store, f, coversDir, Suite.find().map { it.dir }, setup) } }
            r.onFailure { failed("This backup could not be read. Your library is as it was", "restore", it); return@launch }
            val done = "Restored" + (r.getOrNull() ?: 0).let { if (it == 0) "" else ". " + counted(it, "picture") + " of yours " + (if (it == 1) "is" else "are") + " not beside the backup" }
            if (setup) {
                // the setup goes on with its next step; its end fetches the artwork
                restoredInSetup = true
                val roms = data.value.settings.romRoot
                missingRoms = if (roms.isNotBlank() && !withContext(Dispatchers.IO) { File(roms).isDirectory }) roms else null
                // without the folder of the games the step is not done: they may be somewhere else on this device
                if (firstRunStep == step && roms.isNotBlank() && missingRoms == null) firstRunStep = step + 1
                restores++
                say(done)
                ensureSuite()
                scanAll(silent = true)
            } else {
                goHome()
                if (data.value.settings.autoCover) startMissingArt(done) else say(done)
            }
        }
    }

    fun importFrom(kind: String, path: String) {
        viewModelScope.launch {
            busy = "Importing"
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(path)
                    when (kind) {
                        "esde" -> Importers.esDe(dir, data.value, coversDir, true, true)
                        "pegasus" -> Importers.pegasus(dir, data.value)
                        else -> Importers.mediaFolder(dir, data.value, coversDir)
                    }
                }
            }
            busy = null
            r.onSuccess { (d, res) ->
                store.replace(d)
                say("Imported " + res.favorites + " favorites, " + res.covers + " covers, " + res.commands + " launch commands")
            }.onFailure { failed("Nothing came over. Check that it is the right folder", "import", it) }
        }
    }

    fun testVersions(s: app.hearth.home.Settings = data.value.settings): Boolean = Updater.testVersions(s.prerelease, testVersionsSet, BuildConfig.VERSION_NAME)
    fun setTestVersions(on: Boolean) {
        testVersionsSet = true
        updateNotes.edit().putBoolean("testVersionsSet", true).apply()
        set { it.copy(prerelease = on) }
        forgetUpdate()
    }

    /** The version found earlier, so the row and the badge are there again after a new start without asking GitHub. */
    private fun knownUpdate(): UpdateInfo? = updateNotes.getString("found", null)
        ?.let { runCatching { Json { ignoreUnknownKeys = true }.decodeFromString(UpdateInfo.serializer(), it) }.getOrNull() }
        ?.takeIf { !BuildConfig.FIRELIGHT && Updater.isNewer(it.version, BuildConfig.VERSION_NAME) && (!it.prerelease || testVersions()) }

    /** Whether Android lets Hearth install an app. */
    internal var mayInstall: () -> Boolean = { ctx.packageManager.canRequestPackageInstalls() }
    /** Back from Android's page for "Install apps", where the player allowed it: the update that waited for that goes on by itself. Also when Hearth had to start anew meanwhile. */
    internal fun goOnWithUpdate() {
        val since = updateNotes.getLong("waits", 0)
        if (since == 0L) return
        updateNotes.edit().remove("waits").apply()
        if (System.currentTimeMillis() - since < 10 * 60_000 && update?.newer == true && mayInstall()) installUpdate()
    }

    /** At the start and whenever Hearth comes back to the front: looks for a new version, at most once a day. No answer does not count. */
    fun checkUpdateIfDue() {
        goOnWithUpdate()
        val s = data.value.settings
        if (s.autoUpdate && s.firstRunDone && Updater.due(updateNotes.getLong("last", 0), System.currentTimeMillis())) checkUpdate(false)
    }

    /** Looks on GitHub. The row in Settings, System says what came of it. */
    fun checkUpdate(manual: Boolean = true) {
        if (manual) { updateAsked = true; updateAnswer = FireUpdateAnswer.Looking }
        if (updateJob?.isActive == true) return
        updateJob = viewModelScope.launch {
            val s = data.value.settings
            val tests = testVersions(s)
            val r = withContext(Dispatchers.IO) { runCatching { Updater.check(s.copy(prerelease = tests)) } }
            val asked = updateAsked
            updateAsked = false
            // another repository or other releases were chosen meanwhile: this answer is not about them
            val now = data.value.settings
            if (now.repo != s.repo || testVersions(now) != tests) { updateAnswer = null; return@launch }
            r.onSuccess { u ->
                update = u.takeIf { it.newer }
                updateAnswer = if (u.newer) null else FireUpdateAnswer.UpToDate
                updateNotes.edit().putLong("last", System.currentTimeMillis()).apply {
                    if (u.newer) putString("found", Json.encodeToString(UpdateInfo.serializer(), u)) else remove("found")
                    // whoever looked for it sees it in the row: no message on top
                    if (u.newer && asked) putString("told", u.version)
                }.apply()
                // the answer stands in the row, and the player waits for it
                if (asked) chime()
            }.onFailure {
                if (asked) {
                    updateAnswer = FireUpdateAnswer.Unreachable
                    noteError("looking for an update", it)
                    if (!Updater.repo(s).contains('/')) fail("Write where updates come from as owner/name") else chime()
                }
            }
        }
    }

    /** Other releases count from now on (another repository, with or without test versions): what is known is not about them. */
    fun forgetUpdate() {
        update = null
        updateAnswer = null
        updateNotes.edit().remove("found").remove("last").apply()
    }

    /** The message that there is a new version comes once for each version. */
    fun updateUntold(): Boolean = update?.let { it.newer && updateNotes.getString("told", null) != it.version } == true
    fun tellUpdate() {
        val u = update ?: return
        updateNotes.edit().putString("told", u.version).apply()
        tell("Hearth " + u.version + " is available. See Settings, System", 5000)
    }

    /** The one row under Updates, for the kit to draw. */
    fun updateRow() = FireUpdate(
        "Hearth", BuildConfig.VERSION_NAME, BuildConfig.UPDATE_NAME, updateAnswer, update?.takeIf { it.newer }?.version,
        download?.takeIf { it.own }?.let { FireDownload(it.progress) },
    )
    fun pressUpdate() {
        if (download?.own == true) tell(fireStillDownloading(download?.progress)) else if (update?.newer == true) dialog = Dlg.Update else checkUpdate()
    }

    /** The installed version. The test build of a version has the same text. */
    var installed = BuildConfig.VERSION_NAME.removeSuffix("-debug")

    /** "What changed": the part of the changelog about the installed version. It comes with the app, so it needs no internet. Null when nothing is written down. */
    fun whatChanged(): FireUpdateNotes? {
        val log = runCatching { ctx.assets.open("licences/CHANGELOG.md").bufferedReader().use { it.readText() } }.getOrDefault("")
        return Updater.changes(log, installed)?.let { fireUpdateNotes(it, most = 20) }
    }

    fun installUpdate() {
        val u = update ?: return
        // pressed again: never a second download into the same file
        if (download != null) { tell(if (download?.own == true) fireStillDownloading(download?.progress) else "Another download is running"); return }
        if (!mayInstall()) {
            dialog = Dlg.Confirm(
                "Allow Hearth to install apps",
                "Android needs your OK once before Hearth can install its update. Turn on \"Allow from this source\" and come back: the update then goes on by itself.",
                danger = false, yes = "Continue", no = "Not now",
            ) {
                updateNotes.edit().putLong("waits", System.currentTimeMillis()).apply()
                runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            return
        }
        viewModelScope.launch {
            download = Download("Version " + u.version + " is available", "Downloading from GitHub", own = true)
            busy = "Downloading and verifying"
            val r = withContext(Dispatchers.IO) { runCatching { Updater.download(ctx, u) { download = download?.copy(progress = it) } } }
            // the download is there: a backup first, before Android's own window opens
            val problem = if (r.isSuccess) backupForUpdate() else null
            busy = null
            download = null
            val apk = r.getOrElse {
                failed(if ("Checksum" in it.message.orEmpty()) "The download was damaged and was thrown away. Try again" else "The update could not be loaded. Check the internet, then try again", "update", it)
                return@launch
            }
            if (problem == null) { chime(); Updater.install(ctx, apk) }
            else ask(Dlg.Confirm("Update without a backup?", problem, danger = false, careful = true, yes = "Update anyway", no = "Not now") { Updater.install(ctx, apk) })
        }
    }

    /** Null: a backup is there, or nothing changed since the newest one. Else why there is none. It says nothing when it worked. */
    internal suspend fun backupForUpdate(): String? {
        weeklyLock.lock()
        val r = try { withContext(Dispatchers.IO) { if (suiteAway()) null else runCatching { Backup.beforeUpdate(store, suiteDir()) } } } finally { weeklyLock.unlock() }
        r ?: return "Hearth makes a backup before every update, but the Hearth folder was not found. If it is on an SD card, check that the card is in."
        r.onSuccess { w -> if (w != null && w.missing > 0) fail("Backup saved. " + notCopied(w.missing)) }
        return r.exceptionOrNull()?.let { noteError("backup before the update", it); "Hearth makes a backup before every update, but this one could not be saved. Check file access and free space." }
    }

    /** Opens a page in the browser. */
    fun openPage(url: String) {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { ctx.startActivity(i) }.isFailure) fail("There is no browser to open the page")
    }

    fun setBackground(uri: Uri?) {
        if (uri == null) {
            val old = data.value.settings.bgImage
            set { it.copy(bgImage = null, bgSaved = "") }
            old?.let { deleteLater(it) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val dest = File(ctx.filesDir, "background-" + System.currentTimeMillis() + ".img")
            val ok = runCatching { ctx.contentResolver.openInputStream(uri)!!.use { Pictures.receive(dest, it) } }.isSuccess
            withContext(Dispatchers.Main) {
                if (ok) {
                    val old = data.value.settings.bgImage
                    set { it.copy(bgImage = dest.path, bgSaved = "") }
                    old?.let { deleteLater(it) }
                } else fail("Could not read that image")
            }
        }
    }

    /**
     * Downloads launch profiles from the project's repository. They are untrusted, so nothing is applied
     * until the player has seen what each one starts.
     */
    fun fetchProfiles() {
        viewModelScope.launch {
            busy = "Downloading launch profiles"
            val repo = Updater.repo(data.value.settings)
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val text = Net.get("https://raw.githubusercontent.com/$repo/main/profiles/launch-profiles.json")
                    store.json.decodeFromString<List<EmulatorDef>>(text)
                }
            }
            busy = null
            r.onSuccess { list ->
                if (list.isEmpty()) { tell("There are no new definitions"); return@onSuccess }
                val summary = list.joinToString("\n") { e ->
                    "• " + e.name + ": " + (e.spec?.let { LaunchEngine.specToCommand(it) } ?: e.kind.name.lowercase())
                }
                ask(Dlg.Confirm("Apply " + list.size + " launch profiles?", "These come from the internet. Check what they start:\n" + summary, danger = false, careful = true, yes = "Apply") {
                    store.update { it.copy(onlineProfiles = list.map { e -> e.copy(verified = false) }) }
                    say("Profiles applied")
                })
            }.onFailure { failed("The definitions could not be loaded. Check the internet, then try again", "definitions", it) }
        }
    }

    private fun lightsText() = "Stick lights: " + (if (stickLightsFound) (if (data.value.settings.stickLights) "found, follow the accent" + data.value.settings.stickTune.let { t -> if (t.none) "" else ", right one ${t.red} ${t.green} ${t.blue}" } else "found") else "not found") + "\n" +
        lightNames?.takeIf { it.isNotBlank() }?.let { "Lights of this device:\n$it\n" }.orEmpty()

    fun diagnostics(): String = buildString {
        append("Hearth ").append(BuildConfig.VERSION_NAME).append('\n')
        append("Android ").append(Build.VERSION.RELEASE).append(" / ").append(Build.MODEL).append('\n')
        append("All files access: ").append(if (hasStorageAccess()) "yes" else "no").append('\n')
        append("Home app: ").append(if (isHome()) "yes" else "no").append('\n')
        append("Root: ").append(if (!rootAvailable) "no su found" else if (data.value.settings.rootGranted) "allowed" else "not allowed").append('\n')
        append(lightsText())
        data.value.systems.forEach { s ->
            val e = allEmulators().find { it.id == s.emulatorId }
            append(s.name).append(": ").append(e?.name ?: "none").append(if (e != null && isInstalled(e)) " (installed)" else " (missing)")
                .append(", ").append(counted(data.value.games[s.id].orEmpty().size, "game")).append("\n")
        }
        val games = data.value.games.values.flatten()
        fun count(kind: String) = games.count { Pictures.there(Pictures.of(data.value.meta[it.id], kind)) }
        append("Pictures: ").append(count("cover")).append(" covers, ").append(count("hero")).append(" backgrounds, ").append(count("logo")).append(" logos, ").append(count("wide")).append(" wide, of ").append(counted(games.size, "game")).append('\n')
        val gone = games.sumOf { g -> Pictures.KINDS.count { k -> Pictures.of(data.value.meta[g.id], k).let { it != null && !Pictures.there(it) } } }
        append("Pictures noted but gone: ").append(gone).append('\n')
        pictureLog.last(8).let { if (it.isNotEmpty()) append("Last changes:\n").append(it.joinToString("\n")).append('\n') }
    }

    fun isHome(): Boolean {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val r = ctx.packageManager.activityFor(i, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        return r?.activityInfo?.packageName == ctx.packageName
    }

    /** The animated splash that plays once after the setup, before the home screen. */
    var setupSplash by mutableStateOf(false)
    var splashEndedAt = 0L
    fun endSetupSplash() { if (setupSplash) { app.hearth.home.ui.firelight.FireSounds.stop(FireSound.SplashHearth); setupSplash = false; splashEndedAt = System.currentTimeMillis() } }
    /** True when the person imported or restored something during the setup, for its closing summary. */
    var importedInSetup by mutableStateOf(false)
    var restoredInSetup by mutableStateOf(false)
    /** The folder of the games a restored backup names, when it is not on this device. */
    var missingRoms by mutableStateOf<String?>(null)

    // ---------- first-start tour and one-time tips ----------

    var tourStep by mutableStateOf(0)
    /** True after the setup until the tour has started (it waits for the splash to end). */
    var tourPending by mutableStateOf(false)
    /** True once the list of installed emulators was worked out, so the emulator tip never fires on an empty list. */
    var emuChecked by mutableStateOf(false)

    /** Which of [tourTargets] are rows of a list right now. */
    val tourRows = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()
    /** Where the elements the tour rings sit on screen, by name. The screens fill it in while the tour is open. */
    val tourTargets = androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>()

    fun startTour() {
        tourPending = false
        set { it.copy(tourDone = true) }
        dialog = Dlg.Tour
        tourGo(0)
    }

    /** Shows a step of the tour and moves the app to the screen that step explains: the platform list, or the games of the first platform. */
    fun tourGo(step: Int) {
        tourStep = step.coerceIn(0, 4)
        if (tourStep == 3 && !libraryEmpty()) {
            val d = data.value
            val sys = d.systems.firstOrNull { d.games[it.id].orEmpty().isNotEmpty() }
            if (sys != null) { stack = listOf(Screen.Platforms, Screen.Games(sys.id)); return }
        }
        if (current !is Screen.Platforms) stack = listOf(Screen.Platforms)
    }

    var qamTourStep by mutableStateOf(0)

    /** The tour of the Quick Access Menu is due: the menu is on, it was never shown, and the first tour is over. */
    fun qamTourDue(): Boolean {
        val s = data.value.settings
        return BuildConfig.QAM && s.qam && !s.qamTourDone && s.firstRunDone && s.tourDone && !tourPending
    }

    fun startQamTour() {
        set { it.copy(qamTourDone = true) }
        tourTargets.clear() // places from another screen do not count
        dialog = Dlg.QamTour
        qamTourGo(0)
    }

    /** Shows a step and opens the menu on the tab that step explains. The first and last steps show the screen without the menu. */
    fun qamTourGo(step: Int) {
        qamTourStep = step.coerceIn(0, QAM_TOUR_STEPS - 1)
        when (qamTourStep) {
            0, QAM_TOUR_STEPS - 1 -> qam = false
            1, 2 -> { qamTab = "quick"; qam = true }
            3 -> { qamTab = "activity"; qam = true }
        }
        // the cards point at places in the menu, so here it does not slide
        if (qam) qamSlide.show() else qamSlide.shut()
    }

    fun endQamTour() {
        qam = false
        dialog = null
    }

    fun endTour() {
        // The tour went through other pages, so what had the focus before is not there any more: without this it fell on the first thing of Home, the search.
        afterTour = true
        focusAfterDialog(homeFocus)
        dialog = null
        stack = homeStack()
        viewModelScope.launch {
            delay(200)
            if (dialog == null && current is Screen.Platforms) runCatching { homeFocus.requestFocus() }
            delay(200)
            afterTour = false
        }
    }

    /** The one-time tip that is due, or null. Only on the home screens, with nothing else open. [artWaited]: the covers had time to arrive. */
    fun nextTip(artWaited: Boolean): Dlg.Tip? {
        val d = data.value
        val s = d.settings
        val idle = s.firstRunDone && s.tourDone && !tourPending && !qamTourDue() && !setupSplash && !splash && dialog == null && !qamUp && busy == null && launching == null &&
            (current is Screen.Platforms || current is Screen.Games)
        if (!idle || libraryEmpty()) return null
        val noKey = s.steamGridKey.isBlank() && s.gamesDbKey.isBlank() && s.igdbId.isBlank() && s.ssUser.isBlank() && s.scraper != 3
        if (!s.tipArtDone && artWaited && noKey && d.meta.values.none { it.cover != null }) return Dlg.Tip(0)
        if (!s.tipEmuDone && emuChecked) platformWithoutEmulator()?.let { return Dlg.Tip(1, it) }
        return null
    }

    fun libraryEmpty(): Boolean = data.value.games.values.all { it.isEmpty() }

    fun closeTip(t: Dlg.Tip) {
        if (t.kind == 0) set { it.copy(tipArtDone = true) } else set { it.copy(tipEmuDone = true) }
        dialog = null
    }

    /** The first platform that has games but whose emulator is not installed, or null. */
    fun platformWithoutEmulator(): String? {
        val d = data.value
        for (sys in d.systems) {
            val first = d.games[sys.id].orEmpty().firstOrNull() ?: continue
            val e = emulatorFor(first) ?: continue
            if (!isInstalled(e)) return sys.id
        }
        return null
    }

    /** "Run the setup again" in Settings: every step from the first one, with everything as it is now. B on the first step goes back to Settings. */
    fun runSetupAgain() {
        importedInSetup = false; restoredInSetup = false; missingRoms = null
        firstRunStep = 0
        set { it.copy(setByHand = emptySet()) }
        open(Screen.FirstRun)
    }
    /** The setup's Back button: one step back, as B. Unlike B it never stops an artwork search first. */
    fun setupBack() { if (firstRunStep > 0) firstRunStep -= 1 else if (stack.size > 1) stack = onlyShown(stack.dropLast(1)) }

    fun finishFirstRun() {
        val first = !data.value.settings.firstRunDone
        setupSplash = moving()
        tourPending = !data.value.settings.tourDone
        set { it.copy(firstRunDone = true, firstRunStep = 0, keysFromBackup = emptyList(), setByHand = emptySet()) }
        stack = homeStack()
        viewModelScope.launch {
            scanAll()
            // run again later, the setup starts no search through the library that is there; the scan has queued what is new
            if (first) data.value.systems.forEach { queueScrape(it.id) }
            if (data.value.settings.artPending) startMissingArt(null)
        }
    }
}

/** Cards in the tour of the Quick Access Menu. */
const val QAM_TOUR_STEPS = 5

typealias Settings0 = app.hearth.home.Settings
