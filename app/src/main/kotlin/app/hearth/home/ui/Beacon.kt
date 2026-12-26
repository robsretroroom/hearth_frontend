package app.hearth.home.ui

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

/** Simple line icons, drawn from SVG path data on a 24 by 24 grid so no icon library is needed. */
object Icons {
    val apps = listOf("M4 4h6.5v6.5H4z", "M13.5 4H20v6.5h-6.5z", "M4 13.5h6.5V20H4z", "M13.5 13.5H20V20h-6.5z")
    val settings = listOf("M4 7h9M17 7h3M4 17h3M11 17h9", "M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val search = listOf("M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0", "M20 20l-4-4")
    val cards = listOf("M9 5h6a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z", "M3.5 8v8M20.5 8v8")
    val list = listOf("M4 6h16M4 12h16M4 18h16")
    val calendar = listOf("M6.5 5h11A2.5 2.5 0 0 1 20 7.5v10a2.5 2.5 0 0 1-2.5 2.5h-11A2.5 2.5 0 0 1 4 17.5v-10A2.5 2.5 0 0 1 6.5 5z", "M4 10h16M9 3v4M15 3v4")
    val tag = listOf("M4 12V5h7l9 9-7 7z", "M8.5 8.5h.01")
    val developer = listOf("M8 8l-4 4 4 4M16 8l4 4-4 4")
    val publisher = listOf("M4 20V9l8-5 8 5v11z", "M10 20v-6h4v6")
    val platform = listOf("M7 9h10a4 4 0 0 1 4 4v1a3 3 0 0 1-5.4 1.8L15 15H9l-.6.8A3 3 0 0 1 3 14v-1a4 4 0 0 1 4-4z", "M8 11.5v3M6.5 13h3", "M16 12.5h.01M18 13.5h.01")
    val plus = listOf("M12 5v14M5 12h14")
    /** A console with a plus: Add platform. */
    val addPlatform = listOf("M5 12h14a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z", "M12 3v6M9 6h6")
    /** A star, centred on the grid so it sits in the middle of a round button (the text characters sit low). */
    val star = listOf("M12 3.2l2.6 5.500 6 .8-4.400 4.200 1.100 6-5.300-2.900-5.300 2.900 1.100-6L3.400 9.500l6-.8z")
    val more = listOf("M5 12h.01M12 12h.01M19 12h.01")
    val layers = listOf("M12 4l8 4.5-8 4.5-8-4.5z", "M4 12.5l8 4.5 8-4.5", "M4 16.5l8 4.5 8-4.5")
    val close = listOf("M6 6l12 12M18 6L6 18")
    val back = listOf("M15 5l-7 7 7 7")
    /** Two stacked rounded squares: the Apps button. Different from the grid view icon. */
    val appsStack = listOf("M9 8.5A1.5 1.5 0 0 1 10.5 7h7A1.5 1.5 0 0 1 19 8.5v7a1.5 1.5 0 0 1-1.5 1.5h-7A1.5 1.5 0 0 1 9 15.5z", "M15 17v.5A1.5 1.5 0 0 1 13.5 19h-7A1.5 1.5 0 0 1 5 17.5v-7A1.5 1.5 0 0 1 6.5 9H7")
    val battery = listOf("M8.5 4h7a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2h-7a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M10 4V2.5h4V4")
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
fun CameraStrip() {
    if (!upright()) return
    val (time, level) = timeAndBattery()
    FireCameraStrip(time, level, LocalPal.current.fire, side = 28.dp, camera = LocalCamera.current, height = LocalTopInset.current)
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
    LaunchedEffect(at, tabs.size) {
        if (at < 0) return@LaunchedEffect
        snapshotFlow { state.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
        if (state.layoutInfo.visibleItemsInfo.none { it.index == at }) state.scrollToItem(at)
        val info = state.layoutInfo
        val item = info.visibleItemsInfo.find { it.index == at } ?: return@LaunchedEffect
        val start = item.offset - (if (at > 0) fadePx else 0f) - info.viewportStartOffset
        val end = item.offset + item.size + (if (at < tabs.lastIndex) fadePx else 0f) - info.viewportEndOffset
        val by = if (start < 0) start else if (end > 0) end else 0f
        if (by != 0f) { if (anim) state.animateScrollBy(by) else state.scrollBy(by) }
    }
    val fadeStart by animateFloatAsState(if (state.canScrollBackward) 1f else 0f, tween(if (anim) 160 else 0), label = "tabsStart")
    val fadeEnd by animateFloatAsState(if (state.canScrollForward) 1f else 0f, tween(if (anim) 160 else 0), label = "tabsEnd")
    // the D-pad goes from one platform to the next, also to one that is only half in view, and leaves the bar at its ends
    val reqs = remember(tabs.size) { List(tabs.size) { FocusRequester() } }
    fun next(i: Int): FocusRequester = if (state.layoutInfo.visibleItemsInfo.any { it.index == i }) reqs.getOrNull(i) ?: FocusRequester.Default else FocusRequester.Default
    // with the D-pad on the bar, the item with the focus stays clear of the fade as well
    val clear = remember(fadePx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
                if (offset < fadePx) offset - fadePx else if (offset + size > containerSize - fadePx) offset + size - (containerSize - fadePx) else 0f
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        val showKeys = !compact || LocalController.current
        if (showKeys) { HintKey("L1", false, dim = true); Spacer(Modifier.width(2.dp)) }
        // the kit's tab row as a list of its own, so any number of platforms scrolls; the active tab is quiet unless it has focus
        // held sideways it never grows past five entries; what does not fit fades out at the end it continues
        CompositionLocalProvider(LocalBringIntoViewSpec provides clear) { LazyRow(
            Modifier.weight(1f, fill = false).then(if (compact) Modifier else Modifier.widthIn(max = TABS_WIDTH)).height(46.dp).fireGlass(p.fire, RoundedCornerShape(50)).clip(RoundedCornerShape(50))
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
                        Modifier.height(36.dp).focusRequester(reqs[i]).focusProperties { left = next(i - 1); right = next(i + 1) }, RoundedCornerShape(50),
                        background = if (on) p.fire.text.copy(alpha = 0.14f) else null, contentAlignment = Alignment.Center,
                        onLongClick = { if (!tab.first.startsWith("__")) vm.open(Screen.SystemEdit(tab.first)) },
                    ) {
                        Label(tab.second, Modifier.padding(horizontal = 14.dp), 15, weight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                    }
                }
            }
        } }
        if (showKeys) { Spacer(Modifier.width(2.dp)); HintKey("R1", false, dim = true) }
    }
}

/**
 * The menu behind the Start button: Settings, Switch apps (with root), Change view, the screen's own [extras]
 * (Add game, Platform settings) and Add platform.
 */
fun openMenu(vm: AppViewModel, viewIcon: List<String>?, onView: (() -> Unit)?, extras: List<BarAction> = emptyList()) {
    val rootNow = vm.data.value.settings.rootGranted
    val items = buildList {
        add("Settings"); if (rootNow) add("Switch apps"); if (onView != null) add("Change view")
        extras.forEach { add(it.label) }
        add("Add platform")
    }
    val icons = items.map { n ->
        when (n) {
            "Settings" -> Icons.settings
            "Switch apps" -> Icons.layers
            "Change view" -> viewIcon ?: Icons.apps
            "Add platform" -> Icons.addPlatform
            else -> extras.firstOrNull { it.label == n }?.icon ?: Icons.more
        }
    }
    // the places of an earlier screen do not count: what opened the menu reports its own again
    vm.tourTargets.clear()
    vm.dialog = Dlg.Pick("Menu", items, -1, icons, menu = true) { i ->
        when (val n = items[i]) {
            "Settings" -> vm.open(Screen.Settings)
            "Switch apps" -> vm.openSwitcher()
            "Change view" -> onView?.invoke()
            "Add platform" -> vm.dialog = Dlg.AddSystem
            else -> extras.firstOrNull { it.label == n }?.onClick?.invoke()
        }
    }
}

/** From the bottom of the screen to the top of the buttons in the narrow bottom bar: 16 below them, 56 high. */
internal val MENU_BUTTON_TOP = 72.dp

class BarAction(val label: String, val icon: List<String>, val onClick: () -> Unit)

/**
 * The bottom bar. On a wide screen: Apps, the view button, then the controller hints. The extras (Platform settings, Add game) live in the menu.
 * On a narrow screen the same buttons plus Search sit in one row.
 * [viewIcon] null means the screen has no view button. Search is in the top row on a wide screen.
 */
@Composable
fun MainBar(
    vm: AppViewModel, hints: List<Pair<String, String>>, inert: Set<String>,
    viewIcon: List<String>?, onView: (() -> Unit)?, extras: List<BarAction> = emptyList(),
    showApps: Boolean = true,
) {
    val compact = LocalCompact.current
    val apps = BarAction("Apps", Icons.appsStack) { vm.open(Screen.Apps) }
    // Settings, the app switcher, the view and Add platform live behind one menu: the Start button, or this button on a narrow screen.
    val more = BarAction("Menu", Icons.more) { openMenu(vm, viewIcon, onView, extras) }
    val view = if (viewIcon != null && onView != null) BarAction("View", viewIcon, onView) else null
    val search = BarAction("Search", Icons.search) { vm.open(Screen.Search) }
    if (compact && LocalController.current) {
        // a handheld with a small, almost square screen: icon buttons for Apps and Search, then the controller hints that fit
        // (the menu and the view button sit behind Start)
        Row(Modifier.fillMaxWidth().tourTarget(vm, "bar").height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showApps) HButton(apps.onClick, icon = apps.icon, size = 42.dp)
            HButton(search.onClick, Modifier.tourTarget(vm, "search"), icon = search.icon, size = 42.dp)
            Spacer(Modifier.weight(1f))
            BarHints(vm, hints, inert)
        }
    } else if (compact) {
        Row(Modifier.fillMaxWidth().tourTarget(vm, "bar").padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOfNotNull(if (showApps) apps else null, search, view).plus(more).forEach {
                HButton(it.onClick, Modifier.weight(1f).tourTarget(vm, it.label.lowercase()), icon = it.icon, label = it.label, stacked = true, size = 56.dp)
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().tourTarget(vm, "bar").height(56.dp).padding(horizontal = 28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showApps) HButton(apps.onClick, Modifier.tourTarget(vm, "apps"), icon = apps.icon, label = apps.label, size = 42.dp)
            if (view != null) HButton(view.onClick, icon = view.icon, size = 42.dp)
            Spacer(Modifier.weight(1f))
            BarHints(vm, hints, inert)
        }
    }
}

/** The controller hints of the bottom bar. The tour can ring them as one group; the space after the last one stays outside. */
@Composable
private fun BarHints(vm: AppViewModel, hints: List<Pair<String, String>>, inert: Set<String>) {
    HintItems(hints, inert, Modifier.tourTarget(vm, "hints"))
}

/** Date, genre, developer and publisher as small label and value columns. */
@Composable
fun MetaColumns(items: List<Pair<String, String>>, size: Int = 16) {
    val p = LocalPal.current
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        items.forEach { (k, v) ->
            Column {
                Label(k, size = 12, color = LocalPal.current.sub)
                Label(v, size = size, weight = FontWeight.SemiBold)
            }
        }
    }
}

/** The same details as one line with small icons, for a selected list row. */
@Composable
fun MetaLine(items: List<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEach { Label(it, size = 13, color = LocalPal.current.sub, weight = FontWeight.Medium) }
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
