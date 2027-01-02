package app.hearth.home.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import app.hearth.home.ui.firelight.FireWorkEmber
import app.hearth.home.ui.firelight.fireTap
import app.hearth.home.ui.firelight.fireText
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.FireSound
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import app.hearth.home.ui.firelight.fireSideFade
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.animateScrollBy
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshotFlow
import app.hearth.home.ui.firelight.FireCameraStrip
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.hearth.home.Dlg
import app.hearth.home.ui.firelight.FireIcons
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.home.AppViewModel
import app.hearth.home.Catalog
import app.hearth.home.Screen
import app.hearth.home.SystemCfg
import app.hearth.home.ui.firelight.FireStatus
import app.hearth.home.ui.firelight.fireGlass
import kotlinx.coroutines.delay
import java.util.Date
import app.hearth.home.ui.firelight.FireType
import androidx.compose.ui.unit.sp
import app.hearth.home.ui.firelight.FireTouchBar
import app.hearth.home.ui.firelight.FireTouchItem
import app.hearth.home.ui.firelight.FireBarButton
import app.hearth.home.ui.firelight.hearth.LocalItemFocused

/** Simple line icons, drawn from SVG path data on a 24 by 24 grid so no icon library is needed. */
object Icons {
    val settings = listOf("M4 7h9M17 7h3M4 17h3M11 17h9", "M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val search = listOf("M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0", "M20 20l-4-4")
    val platform = listOf("M7 9h10a4 4 0 0 1 4 4v1a3 3 0 0 1-5.4 1.8L15 15H9l-.6.8A3 3 0 0 1 3 14v-1a4 4 0 0 1 4-4z", "M8 11.5v3M6.5 13h3", "M16 12.5h.01M18 13.5h.01")
    val plus = listOf("M12 5v14M5 12h14")
    /** A console with a plus: Add platform. */
    val addPlatform = listOf("M5 12h14a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z", "M12 3v6M9 6h6")
    /** A star, centred on the grid so it sits in the middle of a round button (the text characters sit low). */
    val star = listOf("M12 3.2l2.6 5.500 6 .8-4.400 4.200 1.100 6-5.300-2.900-5.300 2.900 1.100-6L3.400 9.500l6-.8z")
    val more = listOf("M5 12h.01M12 12h.01M19 12h.01")
    val layers = listOf("M12 4l8 4.5-8 4.5-8-4.5z", "M4 12.5l8 4.5 8-4.5", "M4 16.5l8 4.5 8-4.5")
    val close = listOf("M6 6l12 12M18 6L6 18")
    val eye = listOf("M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val back = listOf("M15 5l-7 7 7 7")
    /** Two stacked rounded squares: the Apps button. Different from the grid view icon. */
    val appsStack = listOf("M9 8.5A1.5 1.5 0 0 1 10.5 7h7A1.5 1.5 0 0 1 19 8.5v7a1.5 1.5 0 0 1-1.5 1.5h-7A1.5 1.5 0 0 1 9 15.5z", "M15 17v.5A1.5 1.5 0 0 1 13.5 19h-7A1.5 1.5 0 0 1 5 17.5v-7A1.5 1.5 0 0 1 6.5 9H7")
}

@Composable
fun SvgIcon(paths: List<String>, modifier: Modifier = Modifier, size: Dp = 20.dp, color: Color = LocalPal.current.text, stroke: Float = 1.8f, filled: Boolean = false) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            parsed.forEach {
                if (filled) drawPath(it, color)
                drawPath(it, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** The time the clock in the header shows. The picture tests set a fixed one, so a picture only changes when the screen does. */
val LocalClock = staticCompositionLocalOf<() -> Long> { { System.currentTimeMillis() } }

/** Clock and battery level, refreshed twice a minute. */
@Composable
private fun timeAndBattery(): Pair<String, Int?> {
    val now = LocalClock.current
    val ctx = LocalContext.current
    var time by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(-1) }
    LaunchedEffect(Unit) {
        while (true) {
            time = android.text.format.DateFormat.getTimeFormat(ctx).format(Date(now()))
            level = batteryLevel(ctx)
            delay(30_000)
        }
    }
    return time to level.takeIf { it >= 0 }
}

/** Held upright: the time and the battery beside the camera, first on every screen. The background goes on behind it. */
@Composable
fun CameraStrip(/** Work that goes on, when the header below has no room for its sign: then an ember stands left of the battery. */ work: app.hearth.home.ui.firelight.FireWorkNow? = null) {
    if (!upright()) return
    val (time, level) = timeAndBattery()
    val fire = LocalPal.current.fire
    val high = LocalTopInset.current
    val camera = LocalCamera.current
    if (work == null) { FireCameraStrip(time, level, fire, side = 28.dp, camera = camera, height = high); return }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        FireCameraStrip(time, level, fire, side = 28.dp, camera = camera, height = high)
        // where the kit's strip has the time and the battery: both move aside for a camera in a corner
        val gap = app.hearth.home.ui.firelight.FIRE_CAMERA_GAP
        val start = if (camera != null && camera.left < maxWidth / 4) camera.right + gap else 28.dp
        val end = if (camera != null && camera.right > maxWidth * 3 / 4) maxWidth - camera.left + gap else 28.dp
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val style = fireText(FireType.SMALL, fire.text, FontWeight.SemiBold)
        val dens = LocalDensity.current
        fun wide(t: String) = with(dens) { measurer.measure(t, style, softWrap = false, maxLines = 1).size.width.toDp() }
        // 44 high where there is room, and never as low as a button or the tabs in the header, which begin 5 below the strip
        val area = minOf(44.dp, high + 5.dp)
        val top = ((high - area) / 2).coerceAtLeast(0.dp)
        val battery = if (level == null) 0.dp else wide("$level%") + 10.dp
        Box(Modifier.align(Alignment.TopStart).requiredStrip(top, area).width(start + wide(time) + 12.dp).workTap(work, spoken = false))
        Box(Modifier.align(Alignment.TopEnd).requiredStrip(top, area).width(end + battery + 8.dp + 12.dp).testTag("work-sign").workTap(work)) {
            Box(Modifier.height((high - top * 2).coerceAtMost(area)).padding(start = 12.dp), contentAlignment = Alignment.Center) { FireWorkEmber(app.hearth.home.ui.firelight.FireWork.Working, fire, animate = work.animate) }
        }
    }
}

/** An area for the finger that is higher than the strip it belongs to. It takes no room. */
private fun Modifier.requiredStrip(top: Dp, high: Dp): Modifier = this.layout { m, c ->
    val p = m.measure(c.copy(minHeight = high.roundToPx(), maxHeight = high.roundToPx()))
    layout(p.width, 0) { p.place(0, top.roundToPx()) }
}

/** A tap opens the window of the work. Read out it says all the words ("Artwork 48 of 112"). No focus stop, as the kit's sign. */
internal fun Modifier.workTap(work: app.hearth.home.ui.firelight.FireWorkNow, /** False for a second area of the same sign. */ spoken: Boolean = true): Modifier =
    this.fireTap(null, work.onTap).clearAndSetSemantics {
        if (spoken) {
            contentDescription = work.words
            work.onTap?.let { tap -> role = androidx.compose.ui.semantics.Role.Button; onClick { tap(); true } }
        }
    }

@Composable
fun StatusBar() {
    val p = LocalPal.current
    val (time, level) = timeAndBattery()
    // display only: Select and the round button beside it open the Quick Access Menu
    FireStatus(time, level, p.fire)
}


private fun batteryLevel(ctx: Context): Int {
    val i: Intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return -1
    val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    return if (l < 0 || s <= 0) -1 else l * 100 / s
}

/** The widest the platform bar gets on a wide screen: Favorites, Recent and three platforms. */
private val TABS_WIDTH = 384.dp
/** The back button in a header and the gap after it. */
internal val BACK_ROOM = 56.dp
private val TABS_FADE = 34.dp

/** Platform tabs. L1 and R1 switch the platform, and a finger can tap a tab. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlatformTabs(vm: AppViewModel, systems: List<SystemCfg>, activeId: String) {
    val p = LocalPal.current
    val compact = LocalCompact.current
    // the bar stays where it was when the platform changes: the new screen starts from the place the last one left
    val state = rememberLazyListState(vm.tabsPlace.first, vm.tabsPlace.second)
    LaunchedEffect(state) { snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }.collect { (i, o) -> vm.tabsPlace = i to o } }
    val tabs = vm.cycleIds().map { id ->
        when (id) {
            "__fav" -> id to "Favorites"
            "__recent" -> id to "Recent"
            else -> id to (systems.find { it.id == id }?.let { Catalog.shortName(it) } ?: id)
        }
    }
    val at = tabs.indexOfFirst { it.first == activeId }
    val anim = LocalAnim.current
    val fadePx = with(LocalDensity.current) { TABS_FADE.toPx() }
    // moves only as far as needed: the open platform always stands clear of the faded ends
    val room by remember(state) { androidx.compose.runtime.derivedStateOf { state.layoutInfo.viewportSize.width } }
    LaunchedEffect(at, tabs.size, room) {
        if (at < 0) return@LaunchedEffect
        snapshotFlow { state.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
        if (state.layoutInfo.visibleItemsInfo.none { it.index == at }) state.scrollToItem(at)
        val info = state.layoutInfo
        val item = info.visibleItemsInfo.find { it.index == at } ?: return@LaunchedEffect
        val start = item.offset - (if (at > 0) fadePx else 0f) - info.viewportStartOffset
        val end = item.offset + item.size + (if (at < tabs.lastIndex) fadePx else 0f) - info.viewportEndOffset
        // a name that is too long for the bar: its beginning is in view, and only its end fades
        val by = if (start < 0) start else if (end > 0) minOf(end, start) else 0f
        if (by != 0f) { if (anim) state.animateScrollBy(by) else state.scrollBy(by) }
    }
    // while a window is open the back button is gone and the bar is wider, which can push its end along. Afterwards it stands where it stood
    val away by androidx.compose.runtime.rememberUpdatedState(LocalBack.current == null)
    val stood = remember(state) { arrayOf(at to vm.tabsPlace) }
    LaunchedEffect(state, at) { snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }.collect { if (!away) stood[0] = at to it } }
    LaunchedEffect(away) { val (of, place) = stood[0]; if (!away && of == at) state.scrollToItem(place.first, place.second) }
    val fadeStart by animateFloatAsState(if (state.canScrollBackward) 1f else 0f, tween(if (anim) 160 else 0), label = "tabsStart")
    val fadeEnd by animateFloatAsState(if (state.canScrollForward) 1f else 0f, tween(if (anim) 160 else 0), label = "tabsEnd")
    // the D-pad goes from one platform to the next, also to one that is only half in view, and leaves the bar at its ends
    val reqs = remember(tabs.size) { List(tabs.size) { FocusRequester() } }
    fun next(i: Int): FocusRequester = if (state.layoutInfo.visibleItemsInfo.any { it.index == i }) reqs.getOrNull(i) ?: FocusRequester.Default else FocusRequester.Default
    // with the D-pad on the bar, the item with the focus stays clear of the fade as well
    val clear = remember(fadePx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
                if (offset < fadePx) offset - fadePx else if (offset + size > containerSize - fadePx) minOf(offset + size - (containerSize - fadePx), offset - fadePx) else 0f
        }
    }
    // L1 and R1 stand beside the bar where every platform has room between them, whichever is open. That never changes while the page is used: it goes by the
    // longest name, and by the room that is left with the widest time and a full battery. On a phone held upright the time isn't in the header, and they always stay
    val showKeys = LocalShowsHints.current
    val need = tabsNeed(tabs)
    val always = upright()
    val clock = LocalHeaderClock.current
    // while a window is open the back button is gone, and its room doesn't count
    val lent = if (LocalBack.current == null) BACK_ROOM else 0.dp
    Layout({
        HintKey("L1", false, dim = true)
        // the kit's tab row as a list of its own, so any number of platforms scrolls; the active tab is quiet unless it has focus
        // held sideways it never grows past five entries; what does not fit fades out at the end it continues
        CompositionLocalProvider(LocalBringIntoViewSpec provides clear) { LazyRow(
            (if (compact) Modifier else Modifier.widthIn(max = TABS_WIDTH)).height(46.dp).fireGlass(p.fire, RoundedCornerShape(50)).clip(RoundedCornerShape(50))
                .fireSideFade({ fadeStart }, { fadeEnd }, TABS_FADE), state = state,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(tabs, key = { _, s -> s.first }) { i, tab ->
                val on = tab.first == activeId
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // the thin line between Recent and Favorites and the platforms
                    if (i > 0 && !tab.first.startsWith("__") && tabs[i - 1].first.startsWith("__")) Box(Modifier.padding(horizontal = 6.dp).width(1.dp).height(20.dp).background(p.line))
                    FocusBox(
                        { if (!on) app.hearth.home.Sounds.play(FireSound.Tab); vm.switchPlatform(tab.first) },
                        Modifier.height(36.dp).focusRequester(reqs[i]).then(if (on) Modifier.focusRequester(vm.tabFocus) else Modifier).focusProperties { left = next(i - 1); right = next(i + 1) }, RoundedCornerShape(50),
                        background = if (on) p.fire.text.copy(alpha = 0.14f) else null, contentAlignment = Alignment.Center,
                        onLongClick = { if (!tab.first.startsWith("__")) vm.open(Screen.SystemEdit(tab.first)) },
                    ) {
                        Label(tab.second, Modifier.padding(horizontal = 14.dp), FireType.BODY, weight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                    }
                }
            }
        } }
        HintKey("R1", false, dim = true)
    }) { (l1, bar, r1), c ->
        val loose = c.copy(minWidth = 0, minHeight = 0)
        val l = l1.measure(loose); val r = r1.measure(loose); val gap = 2.dp.roundToPx()
        val keys = l.width + r.width + gap * 2
        val beside = showKeys && (always || !c.hasBoundedWidth || c.maxWidth - clock.grows() - lent.roundToPx() >= need + keys)
        val b = bar.measure(if (beside && c.hasBoundedWidth) loose.copy(maxWidth = (c.maxWidth - keys).coerceAtLeast(0)) else loose)
        val high = if (beside) maxOf(l.height, b.height, r.height) else b.height
        layout(if (beside) b.width + keys else b.width, high) {
            fun mid(h: Int) = Alignment.CenterVertically.align(h, high)
            if (beside) { l.place(0, mid(l.height)); b.place(l.width + gap, mid(b.height)); r.place(l.width + gap * 2 + b.width, mid(r.height)) } else b.place(0, 0)
        }
    }
}

/** What the bar needs so that each of [tabs] can stand in it whole and clear of its faded ends, in pixels. */
@Composable
private fun tabsNeed(tabs: List<Pair<String, String>>): Int {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = fireText(FireType.BODY, Color.Unspecified, FontWeight.SemiBold)
    val dens = LocalDensity.current
    return remember(tabs, style, dens) {
        with(dens) {
            tabs.indices.maxOfOrNull { i ->
                val line = i > 0 && !tabs[i].first.startsWith("__") && tabs[i - 1].first.startsWith("__")
                val fades = (if (i > 0) TABS_FADE else 5.dp) + (if (i < tabs.lastIndex) TABS_FADE else 5.dp)
                measurer.measure(tabs[i].second, style, softWrap = false, maxLines = 1).size.width + (28.dp + (if (line) 13.dp else 0.dp) + fades).roundToPx()
            } ?: 0
        }
    }
}

/** The time and the battery in a header: how wide they are now, and how wide they can get. In pixels. Measured in the same pass before the platform tabs, which fill what is left. */
class HeaderClock(private val widest: Int) {
    private var now = -1
    fun grows() = if (now < 0) 0 else (widest - now).coerceAtLeast(0)
    val measured = Modifier.layout { m, c -> val p = m.measure(c); now = p.width; layout(p.width, p.height) { p.place(0, 0) } }
}
val LocalHeaderClock = androidx.compose.runtime.compositionLocalOf { HeaderClock(0) }

/** [HeaderClock] with the widest time of the chosen format (12 or 24 hours) and a battery of 100%, as [FireStatus] draws them. */
@Composable
internal fun rememberHeaderClock(): HeaderClock {
    val ctx = LocalContext.current
    val is24 = android.text.format.DateFormat.is24HourFormat(ctx)
    val measurer = androidx.compose.ui.text.rememberTextMeasurer(0)
    val bold = fireText(FireType.BODY, Color.Unspecified, FontWeight.SemiBold)
    val plain = fireText(FireType.BODY, Color.Unspecified)
    val dens = LocalDensity.current
    return remember(is24, bold, plain, dens) {
        // every page has a header of its own: what was measured once is kept
        val key = listOf(is24, java.util.Locale.getDefault(), bold, dens.density, dens.fontScale)
        val wide = if (widestClock?.first == key) widestClock!!.second else {
            fun of(t: String, s: androidx.compose.ui.text.TextStyle) = measurer.measure(t, s, softWrap = false, maxLines = 1).size.width
            val digits = (0..9).map { of("$it$it$it$it", bold) }
            val minute = (0..5).maxBy { digits[it] } * 10 + (0..9).maxBy { digits[it] }
            val format = android.text.format.DateFormat.getTimeFormat(ctx)
            val day = java.util.Calendar.getInstance().apply { set(2026, 0, 15, 0, minute, 0) }
            val time = (0..23).maxOf { h -> day.set(java.util.Calendar.HOUR_OF_DAY, h); of(format.format(day.time), bold) }
            (time + of("100%", plain) + with(dens) { 8.dp.roundToPx() + 12.dp.roundToPx() }).also { widestClock = key to it }
        }
        HeaderClock(wide)
    }
}
private var widestClock: Pair<List<Any>, Int>? = null

/**
 * The menu behind the Start button, in the same order in every Firelight app: Settings, View and Sort by with the current one, Look for new games, Platform
 * settings, Add platform. What is only there in some cases (Switch apps with root, Add game, Add apps) comes below. A row that does nothing here is left out.
 * [games]: which games are on the page, a platform's id, "__recent", "__fav", or "" for all of them on Home; null where there are none to sort or to look for.
 */
fun openMenu(vm: AppViewModel, view: ViewChoice, extras: List<BarAction> = emptyList(), games: String? = null) {
    val (platform, more) = extras.partition { it.label == PLATFORM_SETTINGS }
    val items = buildList {
        add(BarAction("Settings", Icons.settings) { vm.open(Screen.Settings) })
        add(BarAction("View", view.now.icon) { openViews(vm, view) })
        // Recent and Favorites have an order of their own
        if (games != null && !games.startsWith("__")) add(BarAction(SORT_BY, FireIcons.sortBy) { openSort(vm) })
        // Android's apps are picked, not looked for
        if (games != null && games != "android") add(BarAction(LOOK_FOR_GAMES, FireIcons.lookForGames) { if (games.isEmpty() || games.startsWith("__")) vm.rescan() else vm.rescanSystem(games) })
        addAll(platform)
        add(BarAction("Add platform", Icons.addPlatform) { vm.dialog = Dlg.AddSystem })
        // the quick menu shows the running apps too
        if (vm.data.value.settings.rootGranted && !vm.quickMenu) add(BarAction("Switch apps", Icons.layers) { vm.openSwitcher() })
        addAll(more)
    }
    // the places of an earlier screen do not count: what opened the menu reports its own again
    vm.tourTargets.clear()
    vm.dialog = Dlg.Pick("Menu", items.map { it.label }, -1, items.map { it.icon }, menu = true, values = items.map { if (it.label == "View") view.now.title else if (it.label == SORT_BY) sortNames[vm.data.value.settings.sort.coerceIn(0, 2)] else null }) { items[it].onClick() }
}

internal const val PLATFORM_SETTINGS = "Platform settings"
/** The one name for scanning, in every app. */
internal const val LOOK_FOR_GAMES = "Look for new games"
internal const val SORT_BY = "Sort by"
/** The ways to sort games, in the order in which they are saved. */
internal val sortNames = listOf("A to Z", "Last played", "Most played")
private fun openSort(vm: AppViewModel) { vm.dialog = Dlg.Pick(SORT_BY, sortNames, vm.data.value.settings.sort.coerceIn(0, 2)) { i -> vm.set { it.copy(sort = i) } } }

/** From the bottom of the screen to the top of the buttons in the narrow bottom bar: 16 below them, 56 high. */
internal val MENU_BUTTON_TOP = 72.dp

/** How high the bar at the bottom of this page is: the hints, the row of touch buttons, or none. What stands above it keeps [FireSpec.EDGE] of room. */
@Composable
internal fun barRoom(vm: AppViewModel): Dp = if (LocalShowsHints.current) FireSpec.BAR else if (vm.touchBars > 0) app.hearth.home.ui.firelight.FireTouchSpec.HEIGHT else 0.dp

class BarAction(val label: String, val icon: List<String>, val onClick: () -> Unit)

/**
 * The bottom bar: Hearth's own button "Apps", then the controller hints, where a finger can tap "Start Menu". The view and the extras (Platform settings,
 * Add game) live in the menu, the search in the header. On a phone without a controller Apps, Search and Menu fill the row instead.
 */
@Composable
fun MainBar(
    vm: AppViewModel, hints: List<Pair<String, String>>, inert: Set<String>,
    view: ViewChoice, extras: List<BarAction> = emptyList(),
    showApps: Boolean = true, /** See [openMenu]. */ games: String? = null,
) {
    val p = LocalPal.current
    val anim = LocalAnim.current
    val apps = BarAction("Apps", Icons.appsStack) { vm.open(Screen.Apps) }
    if (LocalCompact.current && !LocalController.current) {
        // Settings, the app switcher, the view and Add platform live behind one menu: the Start button, or this button
        val items = listOfNotNull(if (showApps) apps else null, BarAction("Search", Icons.search) { vm.open(Screen.Search) }, BarAction("Menu", Icons.more) { openMenu(vm, view, extras, games) })
        var at by remember { mutableStateOf<Int?>(null) }
        val mods = items.mapIndexed { i, b -> Modifier.tourTarget(vm, b.label.lowercase()).kitItem({ on -> if (on) at = i else if (at == i) at = null }, onClick = b.onClick) }
        androidx.compose.runtime.DisposableEffect(vm) { vm.touchBars++; onDispose { vm.touchBars-- } }
        FireTouchBar(items.map { FireTouchItem(it.label, it.icon) }, p.fire, Modifier.tourTarget(vm, "bar"), at, anim) { mods[it] }
        return
    }
    // the places of the hints of an earlier screen do not count for the ring round all of them
    remember { vm.tourTargets.keys.filter { it.startsWith("hint-") }.forEach { vm.tourTargets.remove(it) } }
    HintBar(hints, inert, modifier = Modifier.tourTarget(vm, "bar")) {
        if (showApps) FocusBox(apps.onClick, Modifier.tourTarget(vm, "apps"), RoundedCornerShape(50), plain = true) {
            FireBarButton(apps.label, apps.icon, p.fire, LocalItemFocused.current, animate = anim)
        }
    }
}

/** Date, genre, developer and publisher as small label and value columns. */
@Composable
fun MetaColumns(items: List<Pair<String, String>>, size: androidx.compose.ui.unit.TextUnit = FireType.ROW) {
    val p = LocalPal.current
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        items.forEach { (k, v) ->
            Column {
                Label(k, size = FireType.CAPS, color = LocalPal.current.sub)
                Label(v, size = size, weight = FontWeight.SemiBold)
            }
        }
    }
}

/** [MetaColumns] on a narrow screen: beside each other where they fit, else two by two. */
@Composable
fun MetaFacts(items: List<Pair<String, String>>, size: androidx.compose.ui.unit.TextUnit = FireType.BODY, between: Dp = 20.dp) {
    val sub = LocalPal.current.sub
    androidx.compose.ui.layout.Layout({ items.forEach { (k, v) -> Column { Label(k, size = FireType.CAPS, color = sub); Label(v, size = size, weight = FontWeight.SemiBold) } } }) { parts, c ->
        val gap = between.roundToPx()
        val line = 8.dp.roundToPx()
        val one = parts.sumOf { it.maxIntrinsicWidth(androidx.compose.ui.unit.Constraints.Infinity) } + gap * (parts.size - 1) <= c.maxWidth
        val each = if (one) c.maxWidth else (c.maxWidth - gap) / 2
        val all = parts.map { it.measure(androidx.compose.ui.unit.Constraints(maxWidth = each.coerceAtLeast(0))) }
        val rows = if (one) listOf(all) else all.chunked(2)
        layout(c.maxWidth, rows.sumOf { r -> r.maxOf { it.height } } + line * (rows.size - 1)) {
            var y = 0
            rows.forEach { r ->
                var x = 0
                r.forEach { it.place(x, y); x += if (one) it.width + gap else each + gap }
                y += r.maxOf { it.height } + line
            }
        }
    }
}

/** The same details as one line with small icons, for a selected list row. */
@Composable
fun MetaLine(items: List<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEach { Label(it, size = FireType.SMALL, color = LocalPal.current.sub, weight = FontWeight.Medium) }
    }
}

fun agoText(ms: Long): String {
    if (ms <= 0) return ""
    val m = (System.currentTimeMillis() - ms) / 60_000
    return when {
        m < 1 -> "just now"
        m < 60 -> "$m min ago"
        m < 60 * 24 -> (m / 60).toString() + " h ago"
        else -> (m / (60 * 24)).toString() + " d ago"
    }
}
