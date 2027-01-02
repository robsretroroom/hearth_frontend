package app.hearth.home.ui

import app.hearth.home.ui.firelight.FireSound
import androidx.compose.ui.layout.layout
import app.hearth.home.ui.firelight.fireSolid
import app.hearth.home.ui.firelight.fireFocus
import app.hearth.home.ui.firelight.fireCaps
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.FireTourSpec
import app.hearth.home.ui.firelight.FireTourVeil
import app.hearth.home.ui.firelight.FireTouchSpec
import app.hearth.home.ui.firelight.FireMissingCover
import app.hearth.home.ui.firelight.FireFocusKind
import app.hearth.home.ui.firelight.FireEmberDot
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import app.hearth.home.AppViewModel
import app.hearth.home.BuildConfig
import app.hearth.home.Catalog
import app.hearth.home.Dlg
import app.hearth.home.InputBus
import app.hearth.home.Installer
import app.hearth.home.Pad
import app.hearth.home.QAM_TOUR_STEPS
import app.hearth.home.ui.firelight.FireType
import androidx.compose.ui.unit.sp

private const val TOUR_STEPS = 5
/** A card gets so narrow where there is no room beside what it marks. */
private val TOUR_LEAST = 300.dp


/** The top line of a tour card: which card it is, and the steps as embers. */
@Composable
private fun TourTop(text: String, step: Int, count: Int) {
    val f = LocalPal.current.fire
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.text.BasicText(text, Modifier.weight(1f), style = fireCaps(f.accentText), maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(count) { i -> FireEmberDot(i <= step, f, size = 6.dp) } }
    }
}

/** How a card of a tour is placed: see [beside]. All in pixels of the whole screen. */
internal class TourRoom(val width: Float, val top: Float, val bottom: Float, val left: Float, val right: Float, val gap: Float, val most: Float, val least: Float)

/**
 * Where the card of a tour stands so that it covers neither [item] nor the bar: at its right or left, below or above it with its full width, else beside it and narrower, down to
 * [TourRoom.least]. [height]: how high the card is at a width. Null where there is no room at all.
 */
internal fun beside(item: Rect, r: TourRoom, height: (Float) -> Float): Rect? {
    fun side(w: Float): Rect? {
        val h = height(w)
        if (h > r.bottom - r.top) return null
        val y = (item.center.y - h / 2).coerceIn(r.top, r.bottom - h)
        val right = item.right + r.gap
        if (right + w <= r.right + 0.5f) return Rect(Offset(right, y), androidx.compose.ui.geometry.Size(w, h))
        val left = item.left - r.gap - w
        return if (left >= r.left - 0.5f) Rect(Offset(left, y), androidx.compose.ui.geometry.Size(w, h)) else null
    }
    side(r.most)?.let { return it }
    val h = height(r.most)
    val x = (item.center.x - r.most / 2).coerceIn(r.left, maxOf(r.left, r.right - r.most))
    if (item.bottom + r.gap + h <= r.bottom) return Rect(Offset(x, item.bottom + r.gap), androidx.compose.ui.geometry.Size(r.most, h))
    if (item.top - r.gap - h >= r.top) return Rect(Offset(x, item.top - r.gap - h), androidx.compose.ui.geometry.Size(r.most, h))
    val free = maxOf(r.right - item.right, item.left - r.left) - r.gap
    return if (free >= r.least) side(minOf(free, r.most)) else null
}

/** The buttons of a card: the last one at the far right, the others beside each other from the left. Where three of them have no room in one line, the last one stands alone in a second line. */
@Composable
private fun TourButtons(content: @Composable () -> Unit) = androidx.compose.ui.layout.Layout(content, Modifier.fillMaxWidth()) { parts, c ->
    val all = parts.map { it.measure(c.copy(minWidth = 0, minHeight = 0)) }
    val gap = 8.dp.roundToPx()
    val wide = if (c.hasBoundedWidth) c.maxWidth else all.sumOf { it.width } + gap * (all.size - 1)
    val one = all.size < 2 || all.sumOf { it.width } + gap * (all.size - 1) <= wide
    val first = if (one) all else all.dropLast(1)
    val high = first.maxOfOrNull { it.height } ?: 0
    val last = all.last()
    layout(wide, if (one) high else high + gap + last.height) {
        var x = 0
        first.forEachIndexed { i, p ->
            p.place(if (one && i == first.lastIndex) wide - p.width else x, (high - p.height) / 2)
            x += p.width + gap
        }
        if (!one) last.place(wide - last.width, high + gap)
    }
}

/** One platform in the tour bar: its name, how many games it has, and the titles shown as sample cards. */
private data class TourSystem(val name: String, val count: Int, val titles: List<String>)

private val DEMO_SYSTEMS = listOf(
    TourSystem("SNES", 4, listOf("Sample Quest", "Star Courier", "Moss and Lantern", "Night Drive")),
    TourSystem("GBA", 2, listOf("Tiny Tactics", "Lantern Run")),
    TourSystem("PSX", 1, listOf("Neon Harbor")),
)

/**
 * "Start Skip tour" on every card while a controller is in use, in place of the button "Skip tour": never both. Only on the last card there is nothing left to
 * skip. It is no target of the tour itself.
 */
@Composable
private fun StartSkips() = CompositionLocalProvider(LocalTourMark provides { Modifier }) { HintItem("Start", "Skip tour") }

/**
 * Start ends a tour, and nothing else. The page behind listens to the same buttons, and it could hear this press when the tour is over already: then its menu
 * opened as well. So the tour stays until every listener has had the press, which is the next picture.
 */
private suspend fun skips(end: () -> Unit) { androidx.compose.runtime.withFrameNanos { }; end() }

/** A made-up library with three platforms and sample games, so the steps work the same on an empty library. Marked as a demo. */
@Composable
private fun TourLibrary(systems: List<TourSystem>, demo: Boolean, sel: Int, showGames: Boolean, focusFirst: Boolean) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(FireSpec.ROW_RADIUS)).background(p.text.copy(alpha = 0.06f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HintKey("L1", true, dim = true)
            systems.forEachIndexed { i, sys ->
                Box(Modifier.clip(RoundedCornerShape(50)).background(if (i == sel) p.text.copy(alpha = 0.14f) else Color.Transparent).padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Label(sys.name + " (" + sys.count + ")", size = FireType.BODY, color = if (i == sel) LocalPal.current.text else LocalPal.current.sub, weight = if (i == sel) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            HintKey("R1", true, dim = true)
            Spacer(Modifier.weight(1f))
            if (demo) Pill("Demo")
        }
        if (showGames) {
            val games = systems[sel].titles
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) { i ->
                    val g = games.getOrNull(i)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (g != null) {
                            Box(Modifier.fillMaxWidth().aspectRatio(0.8f).fireFocus(focusFirst && i == 0, FireFocusKind.Grow, 10.dp, p.fire, false).clip(RoundedCornerShape(10.dp))) {
                                FireMissingCover(g, p.fire, Modifier.fillMaxSize(), showTitle = false)
                            }
                            SubLabel(g, size = FireType.CAPS, maxLines = 1)
                        } else Spacer(Modifier.fillMaxWidth().aspectRatio(0.8f))
                    }
                }
            }
        }
    }
}

/** What the Start menu opens above: the Menu button, or "Start Menu" and its key. */
private val MENU_MARKS = setOf("menu", "hint-Start", "key-Start")
private val X_MARKS = setOf("hint-X", "key-X")

/** Marks an element that the tour can ring, and "Start Menu" or "X Options" for the menu that opens above it. It only reports its place while one of them is open. */
fun Modifier.tourTarget(vm: AppViewModel, key: String, /** A row of a list, whose neighbours stand close. */ row: Boolean = false): Modifier =
    if (vm.dialog !is Dlg.Tour && vm.dialog !is Dlg.QamTour && !((vm.dialog as? Dlg.Pick)?.menu == true && key in MENU_MARKS) && !(vm.dialog?.onX == true && key in X_MARKS)) this
    else this.onGloballyPositioned { vm.tourTargets[key] = it.boundsInRoot(); if (row) vm.tourRows[key] = true else vm.tourRows.remove(key) }

/**
 * The rings around [rects]: [pad] wider on every side, less when two would touch, and never past the screen edge.
 * [stroke] is the line width; half of it is drawn outside the ring.
 */
internal fun tourRings(rects: List<Rect>, pad: Float, stroke: Float, width: Float, height: Float): List<Rect> {
    var p = pad
    for (i in rects.indices) for (j in i + 1 until rects.size) {
        val a = rects[i]
        val b = rects[j]
        val gap = maxOf(a.left - b.right, b.left - a.right, maxOf(a.top - b.bottom, b.top - a.bottom))
        p = minOf(p, maxOf(0f, gap / 2 - stroke))
    }
    return rects.map { r -> Rect(maxOf(r.left - p, stroke), maxOf(r.top - p, stroke), minOf(r.right + p, width - stroke), minOf(r.bottom + p, height - stroke)) }
}

/** The hole [ring] around the hint [of] ends where the next hint begins and the one before ends: on a square screen they stand close. [others]: where all the hints are. */
internal fun hintHole(ring: Rect, of: Rect, others: Collection<Rect>): Rect = Rect(
    maxOf(ring.left, others.filter { it.right <= of.left + 0.5f }.maxOfOrNull { it.right } ?: ring.left), ring.top,
    minOf(ring.right, others.filter { it.left >= of.right - 0.5f }.minOfOrNull { it.left } ?: ring.right), ring.bottom,
)

/** What a tap on a game does in the view that is open. */
internal fun tapSays(s: app.hearth.home.Settings, upright: Boolean): String = when {
    s.gameStyle == 1 && !upright && s.gamePageFirst -> "Tap a game to open it"
    s.gameStyle == 1 || s.gameCards -> "Tap a game to play it"
    else -> "Tap a game to select it, tap it again to play"
}

@Composable
fun TourOverlay(vm: AppViewModel, cardMod: Modifier) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val fr = rememberAutoFocus(vm.tourStep)
    val step = vm.tourStep.coerceIn(0, TOUR_STEPS - 1)
    val empty = vm.libraryEmpty()
    val compact = !LocalController.current // touch wording when no controller is in use
    val last = step == TOUR_STEPS - 1
    var demoSel by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        InputBus.events.collect { pad ->
            when (pad) {
                Pad.START -> skips { vm.endTour() }
                Pad.R1 -> { app.hearth.home.Sounds.play(FireSound.Tab); demoSel = (demoSel + 1) % DEMO_SYSTEMS.size }
                Pad.L1 -> { app.hearth.home.Sounds.play(FireSound.Tab); demoSel = (demoSel + DEMO_SYSTEMS.size - 1) % DEMO_SYSTEMS.size }
                else -> {}
            }
        }
    }
    // what each card talks about: with a controller the hints, by touch the buttons
    val at = { key: String ->
        // the hints are ringed as one group
        if (key == "hints") vm.tourTargets.filterKeys { it.startsWith("hint-") }.values.reduceOrNull { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }
        else vm.tourTargets[key]
    }
    val keys = when (step) {
        1 -> listOf("platform")
        2 -> if (compact) listOf("add", "apps", "search", if (at("menu") != null) "menu" else "hint-Start")
        else listOf("add", if (at("hint-Y") != null) "hint-Y" else "search", "hint-Start")
        3 -> if (empty) emptyList() else if (compact) listOf("game") else listOf("game", "hints")
        else -> emptyList()
    }
    val dens = LocalDensity.current
    // the targets are measured on the whole window; with a simulated screen the overlay starts further in
    var origin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }.pointerInput(Unit) { detectTapGestures { } }) {
        val wPx = with(dens) { maxWidth.toPx() }
        val hPx = with(dens) { maxHeight.toPx() }
        val marks = keys.mapNotNull { k ->
            val r = at(k)?.translate(-origin) ?: return@mapNotNull null
            // a hint has no edge of its own: its ring gets some room around the word
            val room = with(dens) { 7.dp.toPx() }
            k to if (k.startsWith("hint")) Rect(r.left, r.top, r.right + room, r.bottom) else r
        }
        val rects = marks.map { it.second }
        // round a row of a list the hole must not reach into the next row
        val rowHole = with(dens) { FireTourSpec.HOLE_ROW.toPx() }
        val rings = tourRings(rects, with(dens) { FireSpec.EDGE.toPx() }, 0f, wPx, hPx).mapIndexed { i, ring ->
            val r = rects[i]
            val key = marks[i].first
            if (key.startsWith("hint-")) at(key)?.let { own -> hintHole(ring, own.translate(-origin), vm.tourTargets.filterKeys { it.startsWith("hint-") && it != key }.values.map { it.translate(-origin) }) } ?: ring
            else if (vm.tourRows[key] != true) ring
            else Rect(maxOf(r.left - rowHole, 0f), maxOf(r.top - rowHole, 0f), minOf(r.right + rowHole, wPx), minOf(r.bottom + rowHole, hPx))
        }
        FireTourVeil(p.fire, rects, rings, marks.map { (k, r) -> if (k == "platform" || k == "game") minOf(with(dens) { (if (vm.tourRows[k] == true) FireSpec.ROW_RADIUS else FireSpec.TILE_RADIUS).toPx() }, r.height / 2) else r.height / 2 })
        val cardW = minOf(FireTourSpec.CARD_WIDTH, maxWidth - 24.dp)
        val cardWpx = with(dens) { cardW.toPx() }
        val edge = with(dens) { 12.dp.toPx() }
        val camL = with(dens) { cameraStart().toPx() }
        val camR = with(dens) { cameraEnd().toPx() }
        val gapPx = with(dens) { 18.dp.toPx() }
        // the card sits next to its main element, below it when that is in the upper half. For a game it sits above the bottom bar,
        // and beside the game when there is room
        val game = marks.firstOrNull { it.first == "game" }?.second
        val bar = at("bar")?.translate(-origin)
        val anchor = if (game != null) bar else rects.firstOrNull()
        val room = TourRoom(wPx, edge, (bar?.top ?: hPx) - edge, edge + camL, wPx - edge - camR, gapPx, cardWpx, with(dens) { minOf(TOUR_LEAST, cardW).toPx() })
        val place: Modifier = if (anchor == null) Modifier.align(Alignment.Center) else {
            val x = (anchor.center.x - cardWpx / 2).coerceIn(edge + camL, maxOf(edge + camL, wPx - cardWpx - edge - camR))
            // the card is measured first, so it never leaves the screen
            Modifier.align(Alignment.TopStart).layout { m, c ->
                // the first platform and a game: the card stands beside it and covers neither it nor the bar
                val one = if (step == 1) anchor else game
                val spot = one?.let { item -> beside(item, room) { w -> m.maxIntrinsicHeight(w.toInt()).toFloat() } }
                // over a game without room beside it, the card stands right above the bar
                if (spot != null && (game == null || spot.left >= game.right || spot.right <= game.left)) {
                    val pl = m.measure(c.copy(minWidth = spot.width.toInt(), maxWidth = spot.width.toInt(), minHeight = 0))
                    // beside a game it stands low, near the hints it speaks of
                    val y = if (game != null) room.bottom - pl.height else spot.top
                    return@layout layout(pl.width, pl.height) { pl.place(spot.left.toInt(), y.toInt()) }
                }
                val pl = m.measure(c.copy(minWidth = cardWpx.toInt(), maxWidth = cardWpx.toInt(), minHeight = 0))
                val below = anchor.bottom + gapPx
                // on a square screen only a little is missing below: closer to what it marks, so that it ends above the bar
                val near = if (step == 1 && bar != null && below + pl.height > bar.top) maxOf(anchor.bottom + gapPx * 2 / 3, bar.top - pl.height - 1f) else below
                val y = (if (anchor.center.y < hPx / 2) near else anchor.top - gapPx - pl.height).coerceIn(edge, maxOf(edge, hPx - pl.height - edge))
                layout(pl.width, pl.height) { pl.place(x.toInt(), y.toInt()) }
            }
        }
        Column(
            (if (anchor == null) place.width(cardW) else place).testTag("tour-card").fireSolid(p.fire, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(20.dp).then(cardMod),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TourTop((step + 1).toString() + " OF " + TOUR_STEPS, step, TOUR_STEPS)
            when (step) {
                0 -> {
                    Mark(48.dp)
                    DTitle("Welcome to Hearth")
                    SubLabel(
                        if (empty) "Your library is empty, so the games in this tour are samples. They are not real. Hearth starts your emulators and has no games of its own."
                        else "Five short cards show the buttons that matter. You can see this tour again in Settings, System.",
                        size = FireType.BODY, maxLines = 6,
                    )
                }
                1 -> {
                    DTitle("Your platforms")
                    SubLabel(
                        if (empty || marks.isEmpty()) "Each platform you add is listed on this screen with its game count. Open one to see its games."
                        else "Each entry is a platform with its game count. " + (if (compact) "Tap one" else "Press " + LocalLetters.current.of("A") + " on one") + " to open its games.",
                        size = FireType.BODY, maxLines = 6,
                    )
                }
                2 -> {
                    DTitle("Search and menu")
                    SubLabel(
                        if (compact) "The marked buttons open your apps, search every platform and open the menu with Settings. Add platform sets up a new one."
                        else LocalLetters.current.of("Y") + " searches every platform at once. After the tour, Start opens the menu with Settings. Add platform sets up a new one.",
                        size = FireType.BODY, maxLines = 6,
                    )
                }
                3 -> {
                    DTitle("A game")
                    SubLabel(
                        if (compact) tapSays(d.settings, upright()) + ". Hold it for its menu: artwork, name and emulator."
                        else LocalLetters.current.of("A") + " plays it. " + LocalLetters.current.of("X") + " opens its menu: artwork, name and emulator. " + LocalLetters.current.of("Y") + " marks a favorite. L1 and R1 jump to the next platform.",
                        size = FireType.BODY, maxLines = 7,
                    )
                    if (empty) TourLibrary(DEMO_SYSTEMS, true, demoSel, showGames = true, focusFirst = true)
                }
                else -> {
                    if (empty) {
                        DTitle("Now add your games")
                        SubLabel(
                            "Put your games in one folder per platform, for example " + (d.settings.romRoot.ifBlank { "Hearth/Roms" }) + "/SNES. Hearth finds them the next time it opens. Hearth does not include games.",
                            size = FireType.BODY, maxLines = 8,
                        )
                    } else {
                        DTitle("You are set")
                        SubLabel("Settings has the rest. If a game does not start, Settings, System has Copy launch log, and the tour can be replayed there.", size = FireType.BODY, maxLines = 6)
                        if (BuildConfig.QAM) SubLabel("The quick menu has volume, Wi-Fi and running apps. Turn it on in Settings.", size = FireType.BODY, maxLines = 3)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            val made = remember(step) { app.hearth.home.Suite.find() }
            TourButtons {
                val later = last && empty && (made.isEmpty() || d.settings.romRoot.isBlank())
                // two buttons that stay on every card and only change their words: one that goes away would lose the focus, and what the card marks would flash
                if (step == 0 && !compact) StartSkips()
                else CButton(if (step == 0) "Skip tour" else if (later) "Later" else "Back", { if (step == 0) app.hearth.home.Sounds.play(FireSound.Back); if (step == 0 || later) vm.endTour() else vm.tourGo(step - 1) })
                // by touch there is no Start button, so every card can end the tour; the last one does it anyway
                if (compact && step > 0 && !last) CButton("Skip tour", { app.hearth.home.Sounds.play(FireSound.Back); vm.endTour() })
                if (!compact && step > 0 && !last) StartSkips()
                val (word, go) = when {
                    // the folder is there already: use it when none was chosen, else there is nothing left to do
                    last && empty && made.isNotEmpty() && d.settings.romRoot.isBlank() -> "Use the Hearth folder" to { vm.endTour(); if (made.size == 1) vm.useSuite(made[0].dir) else vm.dialog = Dlg.TwoFolders }
                    last && empty && made.isNotEmpty() -> "Done" to { vm.endTour() }
                    last && empty -> "Create folders" to { vm.endTour(); vm.dialog = Dlg.CreateFolder }
                    last -> "Start playing" to { vm.endTour() }
                    else -> "Next" to { vm.tourGo(step + 1) }
                }
                CButton(word, go, Modifier.focusRequester(fr), page = true)
            }
        }
    }
}

/**
 * The tour of the quick menu, in the style of the first tour: the screen is dimmed and a ring marks what each card explains.
 * The view model opens the menu on the right tab for each step. Start skips it, B steps back.
 */
@Composable
fun QamTourOverlay(vm: AppViewModel, cardMod: Modifier) {
    val p = LocalPal.current
    val fr = rememberAutoFocus(vm.qamTourStep)
    val step = vm.qamTourStep.coerceIn(0, QAM_TOUR_STEPS - 1)
    val last = step == QAM_TOUR_STEPS - 1
    val touch = !LocalController.current
    val upright = LocalUpright.current
    LaunchedEffect(Unit) { InputBus.events.collect { pad -> if (pad == Pad.START) skips { vm.endQamTour() } } }
    val key = when (step) { 0 -> "qam-button"; 1 -> "qam-rail"; 2, 3 -> "qam-content"; else -> null }
    val dens = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }.pointerInput(Unit) { detectTapGestures { } }) {
        val wPx = with(dens) { maxWidth.toPx() }
        val hPx = with(dens) { maxHeight.toPx() }
        // the menu's targets only count while it is open, so a ring never stays on a place that was left
        val target = key?.let { k -> vm.tourTargets[k]?.takeIf { k == "qam-button" || vm.qam }?.translate(-origin) }
            // the tab buttons with the same air on every side, clear of the screen's edge
            ?.let { r -> if (key == "qam-rail") r.inflate(with(dens) { 6.dp.toPx() }) else r }
        val rings = if (target != null) tourRings(listOf(target), with(dens) { (if (key == "qam-rail") 4.dp else FireSpec.EDGE).toPx() }, 0f, wPx, hPx)
            // the menu's hints stand right under its list: the light ends before them
            .map { r -> if (key == "qam-content") r.copy(bottom = minOf(r.bottom, target.bottom)) else r } else emptyList()
        FireTourVeil(p.fire, listOfNotNull(target), rings, listOfNotNull(target).map { r -> if (key == "qam-content") with(dens) { FireSpec.ROW_RADIUS.toPx() } else minOf(r.width, r.height) / 2 })
        val cardW = minOf(FireTourSpec.CARD_WIDTH, maxWidth - 24.dp)
        val cardWpx = with(dens) { cardW.toPx() }
        val edge = with(dens) { 12.dp.toPx() }
        val camL = with(dens) { cameraStart().toPx() }
        val camR = with(dens) { cameraEnd().toPx() }
        val gap = with(dens) { 18.dp.toPx() }
        // beside what is marked, on the side with room; held upright the menu fills the lower part, so the card goes to the top
        val place: Modifier = when {
            target == null -> Modifier.align(Alignment.Center)
            upright && vm.qam -> Modifier.align(Alignment.TopCenter).padding(top = 16.dp)
            // on 4:3 and a square screen the menu is a sheet too: the card stands above what it marks in an open tab, not over it
            (step == 2 || step == 3) && LocalCompact.current -> Modifier.align(Alignment.TopCenter).layout { m, c ->
                val pl = m.measure(c.copy(minWidth = cardWpx.toInt(), maxWidth = cardWpx.toInt(), minHeight = 0))
                layout(pl.width, pl.height) { pl.place(0, (target.top - 6.dp.toPx() - pl.height).coerceIn(4.dp.toPx(), edge).toInt()) }
            }
            else -> {
                val room = TourRoom(wPx, edge, hPx - edge, edge + camL, wPx - edge - camR, gap, cardWpx, with(dens) { minOf(TOUR_LEAST, cardW).toPx() })
                Modifier.align(Alignment.TopStart).layout { m, c ->
                    val spot = beside(target, room) { w -> m.maxIntrinsicHeight(w.toInt()).toFloat() }
                    val w = (spot?.width ?: cardWpx).toInt()
                    val pl = m.measure(c.copy(minWidth = w, maxWidth = w, minHeight = 0))
                    layout(pl.width, pl.height) { pl.place((spot?.left ?: room.left).toInt(), (spot?.top ?: ((hPx - pl.height) / 2)).toInt()) }
                }
            }
        }
        Column(
            (if (target == null || (upright && vm.qam)) place.width(cardW) else place).testTag("tour-card").fireSolid(p.fire, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(20.dp).then(cardMod),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TourTop("MENU " + (step + 1) + " OF " + QAM_TOUR_STEPS, step, QAM_TOUR_STEPS)
            when (step) {
                0 -> {
                    DTitle("The quick menu")
                    SubLabel(
                        if (touch) "The round button at the top right opens it."
                        else "Select opens it on every Hearth screen. By touch, the round button at the top right does.",
                        size = FireType.BODY, maxLines = 6,
                    )
                }
                1 -> {
                    DTitle("The tabs")
                    SubLabel(
                        if (touch) "Each round button is a tab. Tap one to switch."
                        else "Each round button is a tab. L1 and R1 switch between them. " + LocalLetters.current.of("B") + " goes back to them from a list.",
                        size = FireType.BODY, maxLines = 6,
                    )
                }
                2 -> {
                    DTitle("Quick settings")
                    SubLabel("Volume, brightness, Wi-Fi, Bluetooth, rotation lock and the theme, without leaving the screen you are on.", size = FireType.BODY, maxLines = 6)
                }
                3 -> {
                    DTitle("Activity")
                    SubLabel("Activity shows downloads, searches and your last starts. " + (if (touch) "Hold a game for its own options." else "A game's own options are under " + LocalLetters.current.of("X") + " on the game."), size = FireType.BODY, maxLines = 6)
                }
                else -> {
                    DTitle("Closing it")
                    SubLabel(
                        (if (touch) "Tap outside the menu to close it." else LocalLetters.current.of("B") + " closes it from the tabs, Select from everywhere.") +
                            " You can see this tour again in Settings, Controls.",
                        size = FireType.BODY, maxLines = 6,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            TourButtons {
                if (step == 0 && !touch) StartSkips()
                else CButton(if (step == 0) "Skip tour" else "Back", { if (step == 0) app.hearth.home.Sounds.play(FireSound.Back); if (step == 0) vm.endQamTour() else vm.qamTourGo(step - 1) })
                if (touch && step > 0 && !last) CButton("Skip tour", { app.hearth.home.Sounds.play(FireSound.Back); vm.endQamTour() })
                if (!touch && step > 0 && !last) StartSkips()
                CButton(if (last) "Done" else "Next", { if (last) vm.endQamTour() else vm.qamTourGo(step + 1) }, Modifier.focusRequester(fr), page = true)
            }
        }
    }
}

/** A one-time tip: a small banner over the bottom of the screen, like the tour's cards, not a dialog. */
@Composable
fun TipBanner(vm: AppViewModel, tip: Dlg.Tip, cardMod: Modifier) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    val title: String
    val body: String
    val actionLabel: String
    val action: () -> Unit
    if (tip.kind == 0) {
        title = "Better covers and backgrounds"
        body = "A free SteamGridDB or TheGamesDB key lets Hearth fill in covers and banners for you."
        actionLabel = "Add a key"
        action = {
            vm.closeTip(tip)
            vm.openSettingsPage(SettingsPages.ARTWORK)
        }
    } else {
        val name = d.systems.find { it.id == tip.systemId }?.name ?: "this platform"
        val cauldron = vm.emulatorsFor(tip.systemId).find { it.id == "cauldron" }
        val canInstall = cauldron != null && !vm.isInstalled(cauldron) && Installer.sources["cauldron"]?.repo != null
        title = "No emulator for $name"
        body = if (canInstall) "Hearth found games for $name but nothing to start them. Cauldron is Hearth's own emulator." else "Hearth found games for $name but no installed emulator to start them."
        actionLabel = if (canInstall) "Install Cauldron" else "Choose emulator"
        action = {
            vm.closeTip(tip)
            vm.dialog = if (canInstall) Dlg.InstallEmulator("cauldron") else Dlg.Emulator(tip.systemId, null)
        }
    }
    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = barRoom(vm) + FireSpec.EDGE).widthIn(max = 640.dp)
                .fireSolid(p.fire, RoundedCornerShape(FireSpec.CARD_RADIUS)).padding(horizontal = 18.dp, vertical = 14.dp).then(cardMod),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Label(title, size = FireType.ROW, weight = FontWeight.SemiBold)
                SubLabel(body, size = FireType.BODY, maxLines = 3)
            }
            CButton("Later", { vm.closeTip(tip) })
            CButton(actionLabel, action, Modifier.focusRequester(fr), page = true)
        }
    }
}
