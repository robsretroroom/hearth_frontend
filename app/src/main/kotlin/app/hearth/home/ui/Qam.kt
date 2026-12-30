package app.hearth.home.ui

import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.fireQuickPull
import app.hearth.home.ui.firelight.fireQuickPlace
import app.hearth.home.ui.firelight.FireQuickGrip
import app.hearth.home.ui.firelight.FireQuickMotion
import app.hearth.home.ui.firelight.fireInk
import app.hearth.home.ui.firelight.markAsIcon
import androidx.compose.foundation.layout.requiredSize
import app.hearth.home.ui.firelight.fireBarFade
import app.hearth.home.RadioNames
import app.hearth.home.ui.firelight.FireIcons
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import app.hearth.home.ui.firelight.hearth.LocalItemFocused
import app.hearth.home.ui.firelight.fireGlass
import app.hearth.home.ui.firelight.FireToggleTile
import app.hearth.home.ui.firelight.FireSwitch
import app.hearth.home.ui.firelight.FireQuickSpec
import app.hearth.home.ui.firelight.FireQuickRow
import app.hearth.home.ui.firelight.FirePal
import app.hearth.home.ui.firelight.FireMode
import app.hearth.home.ui.firelight.FireEmberDot
import app.hearth.home.ui.firelight.FireDownloading
import app.hearth.home.ui.firelight.FireBarTrack
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.home.AppData
import app.hearth.home.AppViewModel
import app.hearth.home.Dlg
import app.hearth.home.GameEntry
import app.hearth.home.InputBus
import app.hearth.home.MediaInfo
import app.hearth.home.NItem
import app.hearth.home.Notifs
import app.hearth.home.Pad
import app.hearth.home.Root
import app.hearth.home.Screen
import app.hearth.home.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import app.hearth.home.ui.firelight.FireType
import androidx.compose.ui.unit.sp

/** Opens the Quick Access Menu, or null while it is switched off. */
val LocalQamOpen = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

/** The tabs in order. "Running apps" only exists when root was granted. */
private val qamTabs = listOf(
    "quick" to "Quick settings", "game" to "This game", "apps" to "Running apps", "activity" to "Activity",
    "notifications" to "Notifications", "shortcuts" to "Shortcuts",
)

private object QIcons {
    val tab = mapOf(
        "quick" to listOf("M13 2 4 14h7l-1 8 9-12h-7z"),
        "game" to listOf("M3 12a5 5 0 0 1 5-5h8a5 5 0 0 1 5 5v1a4 4 0 0 1-7 2.6L13 15h-2l-1 .6A4 4 0 0 1 3 13zM6.5 11h3M8 9.5v3M15.5 10.5h.01M17.5 12.5h.01"),
        "apps" to listOf("M4 8h16v12H4zM7 5h10"),
        "activity" to listOf("M6 3h12M6 21h12M7 3c0 5 5 6 5 9s-5 4-5 9M17 3c0 5-5 6-5 9s5 4 5 9"),
        "notifications" to listOf("M6 9a6 6 0 0 1 12 0c0 6 2.5 7.5 2.5 7.5h-17S6 15 6 9M10 20a2 2 0 0 0 4 0"),
        "shortcuts" to listOf("M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"),
    )
    val sun = listOf("M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.4 1.4M17 17l1.4 1.4M5.6 18.4L7 17M17 7l1.4-1.4")
    val volume = listOf("M4 9.5h3.5L12 6v12l-4.5-3.5H4z", "M15.5 9a4 4 0 0 1 0 6", "M18 6.5a8 8 0 0 1 0 11")
    val wifi = listOf("M2 9a15 15 0 0 1 20 0", "M5 12.5a10 10 0 0 1 14 0", "M8.5 16a5 5 0 0 1 7 0", "M12 19.5h.01")
    /** From Lucide (ISC License), credited in NOTICE.md. */
    val bluetooth = listOf("M7 7l10 10-5 5V2l5 5L7 17")
    val moon = listOf("M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z")
    val lock = listOf("M5 11h14v9H5z", "M8 11V8a4 4 0 0 1 8 0v3")
    val theme = listOf("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18", "M12 3v18")
    val eye = listOf("M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val rescan = listOf("M3 6h6l2 2h10v11H3z", "M12 13.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0", "M16.5 16l2 2")
    val phone = listOf("M8 3h8a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z", "M11 18h2")
    val home = listOf("M4 11l8-7 8 7", "M6 10v10h12V10")
    val reboot = listOf("M20 12a8 8 0 1 1-2.3-5.7", "M20 4v5h-5")
    val power = listOf("M12 3v8", "M6.3 6.3a8 8 0 1 0 11.4 0")
    val reorder = listOf("M8 4v16M8 4l-3 3M8 4l3 3", "M16 20V4M16 20l-3-3M16 20l3-3")
    val add = listOf("M12 5v14M5 12h14")
    val play = listOf("M8 5l11 7-11 7z")
    val hide = listOf("M3 3l18 18", "M10.6 6.2A9.6 9.6 0 0 1 12 6c6 0 10 6 10 6a17 17 0 0 1-3 3.6M6.5 7.6A16 16 0 0 0 2 12s4 7 10 7a9.700 9.700 0 0 0 4-.8")
    val star = listOf("M12 3l2.7 5.600 6.100.8-4.500 4.300 1.100 6.100L12 16.800 6.600 19.800l1.100-6.100L3.200 9.400l6.100-.8z")
}

private fun startIntent(ctx: Context, i: Intent) { runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

private fun shortAgo(ms: Long): String {
    val m = (System.currentTimeMillis() - ms) / 60000
    return if (m < 1) "now" else if (m < 60) "$m min" else if (m < 1440) "${m / 60} h" else "${m / 1440} d"
}

private fun playedText(ms: Long): String {
    if (ms <= 0) return "never played"
    val days = (System.currentTimeMillis() - ms) / 86_400_000
    return if (days < 1) "last played today" else if (days < 2) "last played yesterday" else "last played $days days ago"
}

private fun clock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return (s / 60).toString() + ":" + (s % 60).toString().padStart(2, '0')
}

/** "SNES · last played 14 days ago", the line under a game's name. */
private fun gameLine(d: AppData, g: GameEntry): String {
    val m = d.meta[g.id]
    return (d.systems.find { it.id == g.systemId }?.name ?: g.systemId) + " · " + playedText(m?.lastPlayed ?: 0L) + ((m?.plays ?: 0).let { if (it > 1) " · $it times" else "" })
}

/** The game that the menu is about: the one on the game page, or the one that was last focused in a platform's list. */
private fun qamGame(vm: AppViewModel, d: AppData): GameEntry? = when (val cur = vm.current) {
    is Screen.Game -> d.games.values.flatten().find { it.id == cur.gameId }
    is Screen.Games -> vm.focusMemory[cur.systemId]?.let { id -> d.games[cur.systemId].orEmpty().find { it.id == id } }
    else -> null
}

/**
 * The Quick Access Menu: a side panel with an icon rail in landscape, a bottom sheet in portrait. It lives inside Hearth only.
 * Two levels: the tab rail, and the list of the open tab. A moves from the rail into the list, B moves back to the rail,
 * and B on the rail closes the menu. A slider must be picked with A, changed with left and right, and confirmed with A (B cancels).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun QamPanel(vm: AppViewModel) {
    FireQuickMotion(vm.qamSlide, vm.qam, LocalAnim.current, onClosed = { vm.qamClosed() })
    if (!vm.qamUp) return
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val compact = LocalCompact.current
    val ctx = LocalContext.current
    val root = d.settings.rootGranted
    val tabs = qamTabs.filter { it.first != "apps" || root }
    val tab = if (tabs.any { it.first == vm.qamTab }) vm.qamTab else "quick"
    val fr = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    var railFocused by remember { mutableStateOf(false) }
    val reqs = remember { qamTabs.associate { it.first to FocusRequester() } }
    // what has the focus in the Notifications tab, and which notification: X dismisses it
    var nKind by remember { mutableStateOf("") }
    var nKey by remember { mutableStateOf<String?>(null) }
    val onItem: (String, String?) -> Unit = { kind, key -> nKind = kind; nKey = key }
    var nAccess by remember { mutableStateOf(Notifs.hasAccess(ctx)) }
    // When the focused row disappears (an app closed, a notification or the activity log cleared) the focus must stay in the menu
    // and not fall through to the screen below, so it is taken back as soon as it is lost.
    LaunchedEffect(Unit) {
        while (true) {
            delay(60)
            if (vm.qamFull && !hasFocus && vm.dialog == null) runCatching { fr.requestFocus() }
        }
    }
    LaunchedEffect(tab) { if (tab == "apps") vm.loadRunning() }
    LaunchedEffect(tab) {
        while (tab == "notifications") {
            nAccess = Notifs.hasAccess(ctx)
            if (nAccess && !Notifs.connected) Notifs.rebind(ctx)
            delay(1000)
        }
    }
    // what was selected in another tab does not count
    LaunchedEffect(tab) { nKind = ""; nKey = null }
    // like a dialog: pull the controller into the panel, and keep it there. Only once it stands: on its way the focus stays where it was.
    // After the line above, so what gets the focus here still counts
    LaunchedEffect(vm.qamFull) { if (vm.qamFull && !hasFocus && vm.dialog == null) runCatching { fr.requestFocus() } }
    // X dismisses the focused notification, finished job or launch (the controller's X button comes through the input bus)
    val curTab by rememberUpdatedState(tab)
    val curKind by rememberUpdatedState(nKind)
    val curKey by rememberUpdatedState(nKey)
    val curTabs by rememberUpdatedState(tabs)
    val onRail by rememberUpdatedState(railFocused)
    // the list of the open tab, for L1 and R1: the focus goes to its first row
    val listFr = remember { FocusRequester() }
    val next = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        InputBus.events.collect { pad ->
            val k = curKey
            if ((pad == Pad.L1 || pad == Pad.R1) && vm.dialog == null && vm.qamFull && vm.qamCancel == null) {
                val ids = curTabs.map { it.first }
                val to = ids[(ids.indexOf(curTab).coerceAtLeast(0) + if (pad == Pad.R1) 1 else ids.size - 1) % ids.size]
                val stay = onRail
                app.hearth.home.Sounds.play(FireSound.Tab)
                // over the tab's own button, so the focus is never on a row that goes away
                if (hasFocus) runCatching { reqs[to]?.requestFocus() }
                vm.qamTab = to
                if (hasFocus && !stay) next.launch { delay(40); if (vm.qamTab == to) runCatching { listFr.requestFocus() } }
            }
            if (pad == Pad.X && curTab == "notifications" && (curKind == "row" || curKind == "x") && k != null) { app.hearth.home.Sounds.play(FireSound.Back); Notifs.dismiss(k) }
            if (pad == Pad.X && curTab == "activity" && k != null) when (curKind) {
                "launch", "launch-x" -> vm.dismissLaunch(k)
                "job", "job-x" -> vm.dismissJob(k)
            }
        }
    }
    // B: first back to the tab rail, then close
    DisposableEffect(tab) {
        // with a finger nothing in the menu has the focus, so there is no rail to go back to: B and Android's back gesture close it
        vm.qamToRail = { if (hasFocus && !railFocused) { runCatching { reqs[tab]?.requestFocus() }; true } else false }
        onDispose { vm.qamToRail = null; vm.qamCancel = null }
    }
    val close = { vm.qam = false }
    val leave = { vm.leaveQam() }
    val letGo = { open: Boolean -> vm.qam = open }
    val cur = vm.current
    val g = qamGame(vm, d)
    val waiting = Notifs.items.size
    val (title, sub) = when (tab) {
        "quick" -> "Quick settings" to batteryText(ctx)
        "game" -> if (g != null) (d.meta[g.id]?.titleOverride ?: g.title) to gameLine(d, g) else "System settings" to when (cur) {
            is Screen.Platforms -> "Rescan, reorder and add platforms"
            is Screen.Games -> d.systems.find { it.id == cur.systemId }?.name ?: "Platform"
            else -> "Open a platform or a game to see its options here"
        }
        "apps" -> "Running apps" to when (vm.runningState) { 1 -> "Looking"; 3 -> "No answer from root"; else -> vm.running.size.let { if (it == 0) "None open" else if (it == 1) "1 app open" else "$it apps open" } }
        "activity" -> "Activity" to (vm.download?.name ?: vm.busy?.trimEnd('…', '.', ' ') ?: "Nothing is running")
        "notifications" -> "Notifications" to (if (!nAccess) "Needs notification access" else if (waiting > 0) "$waiting waiting" else "Nothing waiting")
        else -> "Shortcuts" to (if (root) "Settings and power" else "Settings")
    }
    val dots = mapOf("activity" to (vm.busy != null), "notifications" to (nAccess && waiting > 0))
    Box(
        Modifier.fillMaxSize().drawBehind { drawRect(p.fire.scrim, alpha = 1f - vm.qamSlide.away) }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() },
    ) {
        val shape = if (compact) RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp) else RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp)
        val place = if (compact) Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.78f)
        else Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(minOf(FireQuickSpec.PANEL_WIDTH, LocalScreenSize.current.width * 0.62f) + cameraEnd()) // the glass goes on to the edge behind the camera
        // on a card that is only there to be read A does nothing
        val select = listOfNotNull(if (LastFocus.readOnly) null else "A" to "Select", "B" to "Back")
        val hints = (if (vm.qamCancel == null) listOf("L1/R1" to "Tab") else emptyList()) + when {
            vm.qamCancel != null -> listOf("◀▶" to "Change", "A" to "Confirm", "B" to "Cancel")
            railFocused -> listOf("A" to "Open", "B" to "Close")
            tab == "notifications" && nAccess -> when (nKind) {
                "media" -> listOf("A" to "Press", "◀▶" to "Buttons", "B" to "Back")
                "row" -> listOf("A" to "Open", "X" to "Dismiss", "B" to "Back")
                "x" -> listOf("A" to "Dismiss", "B" to "Back")
                "clear" -> listOf("A" to "Clear all", "B" to "Back")
                else -> select
            }
            tab == "activity" -> when (nKind) {
                "launch", "job" -> listOf("X" to "Dismiss", "B" to "Back")
                "launch-x", "job-x" -> listOf("A" to "Dismiss", "B" to "Back")
                "clear" -> listOf("A" to "Clear all", "B" to "Back")
                else -> select
            }
            else -> select
        }
        Box(place.fireQuickPlace(vm.qamSlide, compact)) {
        Column(
            Modifier.fillMaxSize().clip(shape).quickPanel(p.fire, compact)
                .pointerInput(Unit) { detectTapGestures { } }
                .focusProperties { exit = { if (vm.qamLetsGo) FocusRequester.Default else FocusRequester.Cancel } }
                .focusRequester(fr)
                .onFocusChanged { hasFocus = it.hasFocus }
                .focusGroup(),
        ) {
            if (compact) {
                Row(
                    // the row of tabs counts as part of the edge: the menu can be pulled down by it
                    Modifier.fillMaxWidth().fireQuickPull(vm.qamSlide, true, letGo).padding(start = 12.dp, end = 12.dp, top = FireQuickSpec.TABS_TOP, bottom = 10.dp).tourTarget(vm, "qam-rail").onFocusChanged { railFocused = it.hasFocus }.focusGroup(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    tabs.forEach { (id, _) -> RailButton(vm, id, id == tab, reqs[id]!!, dots[id] == true) }
                }
                QamHeader(title, sub, Modifier.padding(horizontal = 18.dp))
                QamContent(vm, d, tab, Modifier.weight(1f).tourTarget(vm, "qam-content").focusRequester(listFr).focusGroup(), leave, nAccess, onItem)
            } else {
                Row(Modifier.fillMaxSize().padding(end = cameraEnd())) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        Row(Modifier.fillMaxWidth().padding(start = FireQuickSpec.CONTENT_START, end = 14.dp, top = 16.dp), horizontalArrangement = Arrangement.End) { StatusBar() }
                        QamHeader(title, sub, Modifier.padding(start = FireQuickSpec.CONTENT_START, end = 14.dp, top = 8.dp, bottom = 8.dp))
                        QamContent(vm, d, tab, Modifier.weight(1f).tourTarget(vm, "qam-content").focusRequester(listFr).focusGroup(), leave, nAccess, onItem)
                        // a tap on the B hint closes the menu, or stops changing a slider
                        val tapBack = { app.hearth.home.Sounds.tap(FireSound.Back) { val stop = vm.qamCancel; if (stop != null) stop() else close() } }
                        androidx.compose.runtime.CompositionLocalProvider(LocalBackTap provides tapBack, LocalBack provides (if (LocalBack.current != null) tapBack else null)) { Box(Modifier.offset(x = 4.dp)) { HintBar(hints) } } // in line with the content
                    }
                    Column(
                        Modifier.width(64.dp).fillMaxHeight().padding(top = 16.dp).onFocusChanged { railFocused = it.hasFocus }.focusGroup(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // the buttons on their own, so the tour marks them and not the empty strip below
                        Column(Modifier.tourTarget(vm, "qam-rail"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            tabs.forEach { (id, _) -> RailButton(vm, id, id == tab, reqs[id]!!, dots[id] == true) }
                        }
                    }
                }
            }
        }
        FireQuickGrip(vm.qamSlide, compact, p.fire, letGo)
        }
    }
}

/** The dark glass of the quick menu, as the kit's FireQuickPanel draws it: opaque enough that nothing behind it shows through its text. */
private fun Modifier.quickPanel(f: FirePal, sheet: Boolean): Modifier = this
    .background(when (f.mode) { FireMode.Amoled -> f.solid; FireMode.Light -> f.tint(Color(0xF7FBF4EC)); FireMode.Dark -> f.tint(Color(0xF71E0F09)) })
    .drawBehind {
        // the thin edge runs round the panel; only the side it slides in from, against the screen's edge, gets none
        val w = 1.dp.toPx(); val h = w / 2; val d = (22.dp.toPx() - h) * 2
        val edge = Path()
        if (sheet) {
            edge.moveTo(h, size.height)
            edge.arcTo(Rect(h, h, h + d, h + d), 180f, 90f, false)
            edge.arcTo(Rect(size.width - h - d, h, size.width - h, h + d), 270f, 90f, false)
            edge.lineTo(size.width - h, size.height)
        } else {
            edge.moveTo(size.width, h)
            edge.arcTo(Rect(h, h, h + d, h + d), 270f, -90f, false)
            edge.arcTo(Rect(h, size.height - h - d, h + d, size.height - h), 180f, -90f, false)
            edge.lineTo(size.width, size.height - h)
        }
        drawPath(edge, f.line, style = Stroke(w))
    }

@Composable
private fun QamHeader(title: String, sub: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Label(title, size = FireType.CARD_TITLE, weight = FontWeight.SemiBold)
        SubLabel(sub, size = FireType.SMALL, maxLines = 1)
    }
}

/** A round tab button: glass, tinted with the accent when it is the open tab. */
@Composable
private fun RailButton(vm: AppViewModel, id: String, active: Boolean, req: FocusRequester, dot: Boolean) {
    val p = LocalPal.current
    val fm = LocalFocusManager.current
    val compact = LocalCompact.current
    Box {
        FocusBox(
            { vm.qamTab = id; fm.moveFocus(if (compact) FocusDirection.Down else FocusDirection.Left) },
            Modifier.size(44.dp).focusRequester(req), CircleShape,
            background = if (active) p.accent.copy(alpha = 0.22f) else p.btn, onFocus = { if (vm.qamTab != id) app.hearth.home.Sounds.play(FireSound.Tab); vm.qamTab = id },
        ) {
            SvgIcon(QIcons.tab[id] ?: Icons.settings, Modifier.align(Alignment.Center), 20.dp, if (LocalItemFocused.current) p.fire.onFocusAccent else if (active) p.accent else p.sub, 2f)
        }
        if (dot) FireEmberDot(true, p.fire, Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 5.dp))
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun QamContent(
    vm: AppViewModel, d: AppData, tab: String, modifier: Modifier, close: () -> Unit,
    nAccess: Boolean, onItem: (String, String?) -> Unit,
) {
    val ctx = LocalContext.current
    val margin = with(androidx.compose.ui.platform.LocalDensity.current) { 14.dp.toPx() }
    // a focused row is scrolled in with some air around it, so its ring is never cut off by the edge or the hint bar
    val spec = remember(margin) {
        object : androidx.compose.foundation.gestures.BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val end = offset + size
                return when {
                    size + 2 * margin > containerSize -> offset
                    offset < margin -> offset - margin
                    end > containerSize - margin -> end - (containerSize - margin)
                    else -> 0f
                }
            }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides spec) {
        LazyColumn(modifier.fillMaxWidth().fireBarFade(), contentPadding = PaddingValues(
            // beside the round tabs the same room on both sides: 18 from the handle, and 18 to the buttons (8 here, 10 in their bar)
            start = if (LocalCompact.current) 18.dp else FireQuickSpec.CONTENT_START, end = if (LocalCompact.current) 18.dp else FireQuickSpec.ROOM - 10.dp, top = 12.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (tab) {
                "quick" -> quickTab(vm, d, ctx)
                "game" -> gameTab(vm, d, close)
                "apps" -> appsTab(vm, close)
                "activity" -> activityTab(vm, d, onItem)
                "notifications" -> notificationsTab(nAccess, ctx, close, onItem)
                else -> shortcutsTab(vm, d, ctx, close)
            }
        }
    }
}

// ---------- shared pieces ----------

/** A row of the menu, the kit's FireQuickRow: an icon, the title with a second line, a value or a tag, and "›" when it opens something. */
@Composable
private fun QRow(
    title: String, sub: String? = null, value: String? = null, icon: List<String>? = null, chevron: Boolean = false, /** Hearth's own logo in place of an icon. */ logo: Boolean = false,
    tag: String? = null, onFocus: (() -> Unit)? = null, /** Switches the device off: red. */ danger: Boolean = false, onClick: () -> Unit,
) {
    val f = LocalPal.current.fire
    FocusBox(onClick, Modifier.fillMaxWidth(), plain = true, onFocus = onFocus) {
        val on = LocalItemFocused.current
        FireQuickRow(title, f, on, icon = icon, sub = sub, animate = LocalAnim.current, danger = danger, leading = if (!logo) null else ({
            // as wide as an icon, so the names stay in line; the logo itself is a little bigger, else the gaps between its stones close
            Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                app.hearth.home.ui.firelight.FireMark(app.hearth.home.ui.firelight.FireApp.Hearth, f.markAsIcon(fireInk(on, f.onFocusAccent, f.text, LocalAnim.current)), 22.dp, Modifier.requiredSize(22.dp), label = null)
            }
        }), trailing = {
            val c = if (danger) f.onDanger.copy(alpha = 0.88f) else fireInk(on, f.onFocusSub, f.sub, LocalAnim.current)
            Row(Modifier.widthIn(max = 170.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val text = value ?: tag
                if (text != null) Label(text, Modifier.weight(1f, fill = false), FireType.HINT, c, FontWeight.Medium)
                if (chevron) Label("\u203A", size = FireType.ARROW, color = c)
            }
        })
    }
}

/** The sound of a switch, on or off. */
private fun switched() = app.hearth.home.Sounds.switched()

/** A row with a switch at its end. */
@Composable
private fun QSwitch(title: String, on: Boolean, icon: List<String>? = null, onClick: () -> Unit) {
    val f = LocalPal.current.fire
    FocusBox({ onClick(); switched() }, Modifier.fillMaxWidth(), plain = true) {
        val focused = LocalItemFocused.current
        FireQuickRow(title, f, focused, icon = icon, animate = LocalAnim.current, trailing = { FireSwitch(on, f, onFocusFill = focused) })
    }
}


/** A card that is only read: a title, a value on the right, optional bar. */
@Composable
private fun InfoCard(title: String, value: String?, sub: String? = null, frac: Float? = null, modifier: Modifier = Modifier, onFocus: (() -> Unit)? = null) {
    val p = LocalPal.current
    // focusable although nothing happens on A, so the controller can scroll to every card and read it
    FocusBox({}, modifier.fillMaxWidth(), RoundedCornerShape(18.dp), background = p.btn, onFocus = onFocus, readOnly = true) {
    Column(
        Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Label(title, Modifier.weight(1f), FireType.HINT, weight = FontWeight.SemiBold)
            if (value != null) Label(value, Modifier.padding(start = 8.dp), FireType.HINT, LocalPal.current.sub, FontWeight.SemiBold)
        }
        if (frac != null) FireBarTrack(frac, p.fire, LocalPal.current.sub.copy(alpha = 0.25f))
        if (sub != null) Label(sub, size = FireType.CAPS, color = LocalPal.current.sub, maxLines = 2)
    }
    }
}

// ---------- quick settings ----------

private fun LazyListScope.quickTab(vm: AppViewModel, d: AppData, ctx: Context) {
    val root = d.settings.rootGranted
    item { BrightnessRow(vm, ctx) }
    item { VolumeRow(vm, ctx) }
    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WifiTile(vm, root, Modifier.weight(1f))
            BluetoothTile(vm, root, Modifier.weight(1f))
        }
    }
    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DndTile(ctx, Modifier.weight(1f))
            RotationTile(ctx, Modifier.weight(1f))
        }
    }
    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("Theme", THEME_NAMES.getOrElse(d.settings.theme.ordinal) { "" }, true, QIcons.theme, Modifier.weight(1f)) {
                vm.set { x -> x.copy(theme = ThemeMode.values()[(x.theme.ordinal + 1) % ThemeMode.values().size]) }
            }
            Tile("Keep awake", if (d.settings.keepAwake) "On" else "Off", d.settings.keepAwake, QIcons.eye, Modifier.weight(1f)) {
                switched()
                vm.set { x -> x.copy(keepAwake = !x.keepAwake) }
            }
        }
    }
}

private class Charge(val pct: Int, val charging: Boolean, val minutes: Long)

private fun readCharge(ctx: Context): Charge {
    val i = ctx.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = i?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = i?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100) ?: 100
    val st = i?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = st == android.os.BatteryManager.BATTERY_STATUS_CHARGING || st == android.os.BatteryManager.BATTERY_STATUS_FULL
    val ms = runCatching { ctx.getSystemService(android.os.BatteryManager::class.java).computeChargeTimeRemaining() }.getOrDefault(-1L)
    return Charge(if (level >= 0) level * 100 / scale.coerceAtLeast(1) else -1, charging, if (ms > 0) ms / 60000 else -1)
}

/** The battery in words, for the line under "Quick settings". */
@Composable
private fun batteryText(ctx: Context): String {
    var c by remember { mutableStateOf(readCharge(ctx)) }
    LaunchedEffect(Unit) { while (true) { delay(5000); c = readCharge(ctx) } }
    return if (!c.charging) "On battery" else if (c.minutes in 1..600) "Charging, full in " + c.minutes + " min" else "Charging"
}

@Composable
private fun Tile(title: String, sub: String, on: Boolean, icon: List<String>, modifier: Modifier, onClick: () -> Unit) {
    FocusBox(onClick, modifier, plain = true) {
        FireToggleTile(icon, title, sub, on, LocalPal.current.fire, LocalItemFocused.current, Modifier.fillMaxWidth(), animate = LocalAnim.current)
    }
}

/**
 * A card with a bar. It has to be picked first: A starts changing it, left and right change the value in steps of 5,
 * A confirms and B cancels (the old value comes back). Until then left and right move on to the tab rail as everywhere else.
 * On touch a tap or a drag on the bar sets the value at once.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SliderRow(vm: AppViewModel, title: String, icon: List<String>, value: Int, onChange: (Int) -> Unit) {
    val p = LocalPal.current
    val change by rememberUpdatedState(onChange)
    val now by rememberUpdatedState(value)
    var editing by remember { mutableStateOf(false) }
    var start by remember { mutableIntStateOf(value) }
    fun stop() { editing = false; vm.qamCancel = null }
    DisposableEffect(Unit) { onDispose { if (editing) vm.qamCancel = null } }
    Box(
        Modifier
            .onFocusChanged { if (!it.hasFocus && editing) stop() }
            .onPreviewKeyEvent { e ->
                if (!editing) false
                else if (e.key == Key.DirectionLeft || e.key == Key.DirectionRight) {
                    if (e.type == KeyEventType.KeyDown) {
                        val to = (now + if (e.key == Key.DirectionRight) 5 else -5).coerceIn(0, 100)
                        app.hearth.home.Sounds.step(to != now)
                        change(to)
                    }
                    true
                } else e.key == Key.DirectionUp || e.key == Key.DirectionDown
            },
    ) {
        FocusBox(
            {
                if (editing) stop()
                else { start = now; editing = true; vm.qamCancel = { change(start); stop() } }
            },
            Modifier.fillMaxWidth().heightIn(min = 60.dp), RoundedCornerShape(18.dp), background = p.btn, contentAlignment = Alignment.CenterStart,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val focused = LocalItemFocused.current
                SvgIcon(icon, size = 20.dp, color = fireInk(focused, p.fire.onFocusAccent, p.text, LocalAnim.current), stroke = 2f)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Label(title, size = FireType.HINT, weight = FontWeight.SemiBold)
                        Label(if (editing) "$value%  ·  " + LocalLetters.current.of("A") + " to confirm" else "$value%", size = FireType.HINT, color = if (editing) LocalPal.current.accent else LocalPal.current.sub, weight = FontWeight.SemiBold)
                    }
                    Row(
                        Modifier.fillMaxWidth().height(22.dp)
                            .pointerInput(Unit) { detectTapGestures { o -> change((o.x / size.width * 100).toInt().coerceIn(0, 100)) } }
                            .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> change((c.position.x / size.width * 100).toInt().coerceIn(0, 100)) } },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // the bar; while it is being changed it gets a handle, so it shows that left and right move it now
                        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            FireBarTrack(value / 100f, p.fire, LocalPal.current.sub.copy(alpha = 0.25f))
                            if (editing) Box(Modifier.offset(x = (maxWidth - 18.dp) * (value / 100f)).size(18.dp).clip(CircleShape).background(p.accent).border(3.dp, p.fire.focusFill, CircleShape))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrightnessRow(vm: AppViewModel, ctx: Context) {
    var allowed by remember { mutableStateOf(android.provider.Settings.System.canWrite(ctx)) }
    var pct by remember { mutableIntStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255 }.getOrDefault(50)) }
    LaunchedEffect(Unit) { while (true) { allowed = android.provider.Settings.System.canWrite(ctx); delay(1000) } }
    if (allowed) {
        SliderRow(vm, "Brightness", QIcons.sun, pct) { v ->
            pct = v
            runCatching {
                android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, (v * 255 / 100).coerceIn(1, 255))
            }
        }
    } else {
        QRow("Brightness", "Needs the Modify system settings permission", "Allow", QIcons.sun) { openWriteSettings(ctx) }
    }
}

private fun openWriteSettings(ctx: Context) =
    startIntent(ctx, Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName)))

@Composable
private fun VolumeRow(vm: AppViewModel, ctx: Context) {
    val am = remember { ctx.getSystemService(android.media.AudioManager::class.java) }
    val stream = android.media.AudioManager.STREAM_MUSIC
    val max = remember { am.getStreamMaxVolume(stream).coerceAtLeast(1) }
    var pct by remember { mutableIntStateOf(am.getStreamVolume(stream) * 100 / max) }
    var lastSet by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()
    // follow the volume keys too, but never fight the slider while it is being moved
    LaunchedEffect(Unit) {
        while (true) {
            delay(700)
            if (System.currentTimeMillis() - lastSet > 1500) pct = am.getStreamVolume(stream) * 100 / max
        }
    }
    SliderRow(vm, "Volume", QIcons.volume, pct) { v ->
        pct = v
        lastSet = System.currentTimeMillis()
        val target = (v * max + 50) / 100
        runCatching { am.setStreamVolume(stream, target, 0) }
        // some devices ignore the call: with root, set it through the media session instead
        if (runCatching { am.getStreamVolume(stream) }.getOrDefault(target) != target && vm.data.value.settings.rootGranted) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) { Root.setVolume(target) }
        }
    }
}

@Composable
private fun WifiTile(vm: AppViewModel, root: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    val wm = remember { ctx.applicationContext.getSystemService(android.net.wifi.WifiManager::class.java) }
    val cm = remember { ctx.getSystemService(android.net.ConnectivityManager::class.java) }
    var on by remember { mutableStateOf(false) }
    var linked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            on = runCatching { wm.isWifiEnabled }.getOrDefault(false)
            linked = runCatching { cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true }.getOrDefault(false)
            delay(1000)
        }
    }
    // with root the network's name. Asked for once per connection and not every second, because Magisk may show a note for each request
    var name by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(root, on, linked) {
        name = null
        if (root && on && linked) name = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Root.wifiName() }
    }
    val sub = if (!on) "Off" else if (linked) name ?: "Connected" else "On"
    Tile("Wi-Fi", sub, on, QIcons.wifi, modifier) {
        if (root) { on = !on; switched(); vm.rootToggle("wifi", on) } else startIntent(ctx, Intent(android.provider.Settings.Panel.ACTION_WIFI))
    }
}

/** Names of the headphones and speakers that play over Bluetooth now. Android tells these without a permission. */
private fun bluetoothSpeakers(ctx: Context): List<String> = runCatching {
    ctx.getSystemService(android.media.AudioManager::class.java).getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS)
        .filter { it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER }
        .map { it.productName?.toString().orEmpty() }
}.getOrDefault(emptyList())

@Composable
private fun BluetoothTile(vm: AppViewModel, root: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    val bt = remember { ctx.getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter }
    var on by remember { mutableStateOf(false) }
    // changes when something connects or disconnects: the names are only asked for again then
    var around by remember { mutableStateOf<List<Any>>(emptyList()) }
    LaunchedEffect(Unit) {
        while (true) {
            on = runCatching { bt?.isEnabled == true }.getOrDefault(false)
            around = listOf(android.view.InputDevice.getDeviceIds().toList(), bluetoothSpeakers(ctx))
            delay(1000)
        }
    }
    var names by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(root, on, around) {
        names = if (!root || !on || around.isEmpty()) null
        else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { RadioNames.line(Root.bluetoothInputs() + bluetoothSpeakers(ctx)) }
    }
    val sub = if (!on) "Off" else names ?: "On"
    Tile("Bluetooth", sub, on, QIcons.bluetooth, modifier) {
        if (root) { on = !on; switched(); vm.rootToggle("bt", on) } else startIntent(ctx, Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
    }
}

@Composable
private fun DndTile(ctx: Context, modifier: Modifier) {
    val nm = remember { ctx.getSystemService(android.app.NotificationManager::class.java) }
    var on by remember { mutableStateOf(nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL) }
    val granted = nm.isNotificationPolicyAccessGranted
    Tile("Do not disturb", if (!granted) "Allow first" else if (on) "On" else "Off", on && granted, QIcons.moon, modifier) {
        if (granted) {
            on = !on
            switched()
            runCatching { nm.setInterruptionFilter(if (on) android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY else android.app.NotificationManager.INTERRUPTION_FILTER_ALL) }
        } else startIntent(ctx, Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    }
}

@Composable
private fun RotationTile(ctx: Context, modifier: Modifier) {
    var allowed by remember { mutableStateOf(android.provider.Settings.System.canWrite(ctx)) }
    var auto by remember { mutableStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.ACCELEROMETER_ROTATION, 1) == 1 }.getOrDefault(true)) }
    LaunchedEffect(Unit) { while (true) { allowed = android.provider.Settings.System.canWrite(ctx); delay(1000) } }
    Tile("Rotation lock", if (!allowed) "Allow first" else if (!auto) "On" else "Off", allowed && !auto, QIcons.lock, modifier) {
        if (allowed) {
            auto = !auto
            switched() // the tile is the lock
            runCatching { android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.ACCELEROMETER_ROTATION, if (auto) 1 else 0) }
        } else openWriteSettings(ctx)
    }
}

// ---------- this game / system settings ----------

private fun LazyListScope.gameTab(vm: AppViewModel, d: AppData, close: () -> Unit) {
    val cur = vm.current
    val g = qamGame(vm, d)
    if (g != null) {
        val m = d.meta[g.id]
        val isApp = g.systemId == "android"
        val sys = d.systems.find { it.id == g.systemId }
        val sysName = sys?.name ?: g.systemId
        item { QSwitch("Favorite", m?.favorite == true) { vm.toggleFavorite(g) } }
        if (!isApp) {
            if (d.settings.perGameEmulator) item {
                QRow("Emulator", null, vm.emulatorFor(g)?.name, chevron = true) { vm.dialog = Dlg.Emulator(g.systemId, g.id) }
            }
            item { QRow("Launch variant", null, vm.methodOf(g).label, chevron = true) { vm.dialog = Dlg.LaunchMethod(g, g.systemId) } }
        }
        item { QRow("Get again", null, "Artwork & details", chevron = true) { vm.askAgain(g.title, vm.mine(g)) { what -> vm.getAgain(g, what) } } }
        if (isApp) item { QRow("Remove from Android", "The app stays installed", icon = QIcons.hide) { app.hearth.home.Sounds.play(FireSound.Back); vm.removeAndroidApp(g) } }
        else item { QRow(if (m?.hidden == true) "Show again" else "Hide game", icon = QIcons.hide) { if (m?.hidden != true) app.hearth.home.Sounds.play(FireSound.Back); vm.setHidden(g, m?.hidden != true) } }
        item { QRow("Platform settings", null, sysName, Icons.platform, chevron = true) { close(); vm.open(Screen.SystemEdit(g.systemId)) } }
    } else if (cur is Screen.Platforms) {
        item { QRow("Rescan", "Scan every platform again", icon = QIcons.rescan) { close(); vm.rescan() } }
        item { QRow("Reorder", "Move platforms up and down", icon = QIcons.reorder) { close(); vm.reorderMode = true } }
        item { QRow("Add platform", icon = Icons.addPlatform) { vm.dialog = Dlg.AddSystem } }
    } else if (cur is Screen.Games && d.systems.any { it.id == cur.systemId }) {
        val sys = d.systems.first { it.id == cur.systemId }
        if (cur.systemId == "android") item { QRow("Add apps", "Pick installed apps to show here", icon = QIcons.add) { vm.dialog = Dlg.AddApps } }
        if (cur.systemId == "pc") item { QRow("Add game", "Add a .pcgame or a Windows game", icon = QIcons.add) { vm.dialog = Dlg.AddPcGame } }
        if (cur.systemId != "android") item { QRow("Rescan this platform", "Look for new games in its folder", icon = QIcons.rescan) { close(); vm.rescanSystem(cur.systemId) } }
        item { QRow("Platform settings", null, sys.name, Icons.platform, chevron = true) { close(); vm.open(Screen.SystemEdit(cur.systemId)) } }
    } else {
        item { SubLabel("Open a platform or a game to see its options here.", Modifier.padding(10.dp), FireType.BODY, 3) }
    }
}

// ---------- running apps ----------

private fun LazyListScope.appsTab(vm: AppViewModel, close: () -> Unit) {
    when (vm.runningState) {
        1 -> item { SubLabel("Looking for running apps", Modifier.padding(10.dp), FireType.BODY, 2) }
        3 -> {
            item { SubLabel("Root did not answer. Check Magisk and try again.", Modifier.padding(10.dp), FireType.BODY, 3) }
            item { QRow("Refresh", icon = QIcons.reboot) { vm.loadRunning() } }
        }
        else -> {
            if (vm.running.isEmpty()) {
                item { SubLabel("No other apps are running.", Modifier.padding(horizontal = 6.dp, vertical = 4.dp), FireType.BODY, 2) }
                item { QRow("Refresh", icon = QIcons.reboot) { vm.loadRunning() } }
            }
            vm.running.forEach { a ->
                item(key = a.pkg) {
                    val p = LocalPal.current
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FocusBox({ close(); vm.openApp(a.pkg) }, Modifier.weight(1f).heightIn(min = 58.dp), background = p.btn, contentAlignment = Alignment.CenterStart) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AppIcon(a.pkg, 36.dp)
                                Column(Modifier.weight(1f)) {
                                    Label(a.label, size = FireType.BODY, weight = FontWeight.SemiBold)
                                    Label(a.memory + "  ·  " + a.ago, size = FireType.CAPS, color = LocalPal.current.sub)
                                }
                            }
                        }
                        HButton({ vm.closeRunning(a) }, icon = Icons.close, size = 44.dp)
                    }
                }
            }
            if (vm.running.isNotEmpty()) item {
                HButton({ vm.confirmCloseAll() }, Modifier.fillMaxWidth(), icon = Icons.close, label = "Close all", size = 44.dp)
            }
        }
    }
}

// ---------- activity ----------

private val countRegex = Regex("^(.*?)\\s+(\\d+) of (\\d+)$")

/** A download that runs, drawn as on the panel over the screens. Only there to be read, like the other cards here. */
@Composable
private fun DownloadCard(d: AppViewModel.Download, onFocus: () -> Unit) {
    val p = LocalPal.current
    FocusBox({}, Modifier.fillMaxWidth(), RoundedCornerShape(18.dp), background = p.btn, onFocus = onFocus, readOnly = true) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            FireEmberDot(true, p.fire)
            FireDownloading(d.progress, p.fire, LocalItemFocused.current, Modifier.weight(1f), LocalAnim.current) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Label(d.name, size = FireType.HINT, weight = FontWeight.SemiBold)
                    SubLabel(d.sub, size = FireType.CAPS)
                }
            }
        }
    }
}

private fun LazyListScope.activityTab(vm: AppViewModel, d: AppData, onItem: (String, String?) -> Unit) {
    val now = vm.busy
    val download = vm.download
    if (now != null || download != null) {
        item {
            val m = countRegex.find(now ?: "")
            if (download != null) DownloadCard(download) { onItem("", null) }
            else if (m != null) {
                val done = m.groupValues[2].toFloatOrNull() ?: 0f
                val all = m.groupValues[3].toFloatOrNull() ?: 1f
                InfoCard(m.groupValues[1].trimEnd('…', '.', ' '), m.groupValues[2] + " / " + m.groupValues[3], frac = if (all > 0f) done / all else 0f, onFocus = { onItem("", null) })
            } else InfoCard((now ?: "").trimEnd('…', '.', ' '), "Working", onFocus = { onItem("", null) })
        }
        if (vm.stoppable) item { QRow("Stop", "Stops the artwork search", icon = Icons.close, onFocus = { onItem("", null) }) { vm.stopFetch() } }
    } else if (vm.finished.isEmpty()) {
        // the line under the title says that nothing is running
    }
    vm.finished.forEachIndexed { i, (title, detail) ->
        item(key = "fin$i$title$detail") { DismissRow(title, null, detail, "job", vm.jobKey(i), onItem) { vm.dismissJob(vm.jobKey(i)) } }
    }
    item { QRow("Copy launch log", "For when a game does not start", icon = FireIcons.page, onFocus = { onItem("", null) }) { vm.copyLog() } }
    val launches = d.log.takeLast(6).reversed()
    if (launches.isNotEmpty()) item { SectionTitle("Recent launches") }
    launches.forEach { e ->
        val key = vm.launchKey(e)
        item(key = "log$key") {
            DismissRow(e.game, if (e.ok) "OK" else "Failed", e.emulator + if (e.method.isNotBlank()) "  ·  " + e.method else "", "launch", key, onItem) { vm.dismissLaunch(key) }
        }
    }
    // one for both lists; what is still running stays
    if (vm.finished.isNotEmpty() || launches.isNotEmpty()) item(key = "clear") {
        HButton({ vm.clearActivity() }, Modifier.fillMaxWidth(), icon = Icons.close, label = "Clear all", size = 44.dp, onFocus = { onItem("clear", null) })
    }
}

/** Something that is over, with an X beside it, as a notification has: a finished job or a launch. X on the controller does the same. */
@Composable
private fun DismissRow(title: String, value: String?, sub: String, kind: String, key: String, onItem: (String, String?) -> Unit, dismiss: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoCard(title, value, sub, modifier = Modifier.weight(1f), onFocus = { onItem(kind, key) })
        HButton(dismiss, icon = Icons.close, size = 40.dp, onFocus = { onItem("$kind-x", key) })
    }
}

// ---------- notifications ----------

private fun LazyListScope.notificationsTab(access: Boolean, ctx: Context, close: () -> Unit, onItem: (String, String?) -> Unit) {
    if (!access) {
        item { SubLabel("Hearth only reads them to show them here. Nothing is stored or sent anywhere.", Modifier.padding(horizontal = 6.dp, vertical = 4.dp), FireType.SMALL, 3) }
        item {
            StepCard(1, "Allow restricted settings", "Android 13 and newer block this for apps that are not from Google Play. In App info, open the three-dot menu.", "App info") {
                startIntent(ctx, Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
            }
        }
        item {
            StepCard(2, "Turn on Hearth", "Under Notification access, switch Hearth on.", "Open") {
                startIntent(ctx, Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }
        return
    }
    val media = Notifs.media
    val list = Notifs.items
    if (media != null) item(key = "media") { MediaCard(media, onItem) }
    if (list.isEmpty() && media == null) {
        item { SubLabel("No notifications right now. New ones from your other apps show up here.", Modifier.padding(horizontal = 6.dp, vertical = 4.dp), FireType.HINT, 3) }
    }
    list.forEach { n -> item(key = n.key) { NotifRow(n, close, onItem) } }
    if (list.isNotEmpty()) item(key = "clear") {
        HButton({ app.hearth.home.Sounds.play(FireSound.Back); Notifs.clearAll() }, Modifier.fillMaxWidth(), icon = Icons.close, label = "Clear all", size = 44.dp, onFocus = { onItem("clear", null) })
    }
}

@Composable
private fun StepCard(n: Int, title: String, text: String, button: String, onClick: () -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier.fillMaxWidth().fireGlass(p.fire, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Label(n.toString(), Modifier.padding(horizontal = 6.dp), FireType.MENU_TITLE, p.accent, FontWeight.SemiBold)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Label(title, size = FireType.BODY, weight = FontWeight.SemiBold)
            Label(text, size = FireType.CAPS, color = LocalPal.current.sub, maxLines = 4)
        }
        CButton(button, onClick)
    }
}

@Composable
private fun NotifRow(n: NItem, close: () -> Unit, onItem: (String, String?) -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FocusBox(
            { close(); Notifs.open(ctx, n) }, Modifier.weight(1f).heightIn(min = 56.dp), RoundedCornerShape(18.dp),
            background = p.btn, onFocus = { onItem("row", n.key) }, contentAlignment = Alignment.CenterStart,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIcon(n.pkg, 32.dp)
                Column(Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Label(n.app, Modifier.weight(1f), FireType.CAPS, LocalPal.current.sub)
                        Label(shortAgo(n.whenMs), Modifier.padding(start = 8.dp), FireType.CAPS, LocalPal.current.sub)
                    }
                    Label(if (n.hidden) "Contents hidden" else n.title, size = FireType.HINT, weight = FontWeight.SemiBold)
                    if (!n.hidden && n.text.isNotBlank()) Label(n.text, size = FireType.SMALL, color = LocalPal.current.sub, maxLines = 2)
                }
            }
        }
        HButton({ app.hearth.home.Sounds.play(FireSound.Back); Notifs.dismiss(n.key) }, icon = Icons.close, size = 40.dp, onFocus = { onItem("x", n.key) })
    }
}

@Composable
private fun MediaCard(m: MediaInfo, onItem: (String, String?) -> Unit) {
    val p = LocalPal.current
    var tick by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(m.playing) { while (m.playing) { tick = android.os.SystemClock.elapsedRealtime(); delay(1000) } }
    val pos = if (m.playing) (m.pos + ((tick - m.at) * m.speed).toLong()).coerceAtMost(if (m.dur > 0) m.dur else Long.MAX_VALUE) else m.pos
    Column(
        Modifier.fillMaxWidth().fireGlass(p.fire, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(p.solid), contentAlignment = Alignment.Center) {
                val art = m.art
                if (art != null) Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else SvgIcon(FireIcons.music, size = 24.dp, color = LocalPal.current.sub)
            }
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Label(m.app, Modifier.weight(1f), FireType.CAPS, LocalPal.current.sub)
                    Label(if (m.playing) "Now playing" else "Paused", Modifier.padding(start = 8.dp), FireType.CAPS, LocalPal.current.sub)
                }
                Label(m.title, size = FireType.HINT, weight = FontWeight.SemiBold)
                if (m.artist.isNotBlank()) Label(m.artist, size = FireType.CAPS, color = LocalPal.current.sub)
            }
        }
        if (m.dur > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Label(clock(pos), size = 10.sp, color = LocalPal.current.sub)
            FireBarTrack(pos.toFloat() / m.dur, p.fire, p.text.copy(alpha = 0.16f), Modifier.weight(1f), height = 4.dp)
            Label(clock(m.dur), size = 10.sp, color = LocalPal.current.sub)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            HButton({ Notifs.previous() }, icon = FireIcons.previous, size = 40.dp, onFocus = { onItem("media", null) })
            Box(Modifier.width(18.dp))
            HButton({ Notifs.playPause() }, icon = if (m.playing) FireIcons.pause else QIcons.play, kind = BtnKind.Page, size = 46.dp, onFocus = { onItem("media", null) })
            Box(Modifier.width(18.dp))
            HButton({ Notifs.next() }, icon = FireIcons.next, size = 40.dp, onFocus = { onItem("media", null) })
        }
    }
}

// ---------- shortcuts ----------

private fun LazyListScope.shortcutsTab(vm: AppViewModel, d: AppData, ctx: Context, close: () -> Unit) {
    item { QRow("Hearth settings", logo = true, chevron = true) { close(); vm.open(Screen.Settings) } }
    item { QRow("Rescan all platforms", icon = QIcons.rescan) { close(); vm.rescan() } }
    item { QRow("Android settings", icon = QIcons.phone, chevron = true) { startIntent(ctx, Intent(android.provider.Settings.ACTION_SETTINGS)) } }
    if (d.settings.rootGranted) {
        item { QRow("Reboot", icon = QIcons.reboot, tag = "Root") { vm.dialog = Dlg.Confirm("Reboot the device?", "Apps you have open will close.", true) { vm.rootPower(true) } } }
        item { QRow("Power off", icon = QIcons.power, tag = "Root", danger = true) { vm.dialog = Dlg.Confirm("Power off the device?", "Apps you have open will close.", true, red = true) { vm.rootPower(false) } } }
    }
}
