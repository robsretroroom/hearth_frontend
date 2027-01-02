package app.hearth.home.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.AppViewModel
import app.hearth.home.Dlg
import app.hearth.home.Screen
import app.hearth.home.Sounds
import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.FireWorkNow

/** Work that goes on behind the screen. [words] are read out at the sign, which shows [share]; [title], [detail] and [share] stand in the window behind it. */
internal class Work(val words: String, val share: Float?, val title: String, val detail: String)

private val counted = Regex("^(\\S+)(.*?)\\s*(\\d+) of (\\d+)$")

/** [busy] in a few words: "Covers SNES 3 of 112" is "Artwork 3 of 112", and "Looking for new games: SNES" has no platform. */
internal fun work(busy: String?, download: AppViewModel.Download?): Work? {
    if (download != null) {
        val part = download.progress?.coerceIn(0f, 1f)
        return Work("Downloading" + if (part == null) "" else " " + app.hearth.home.ui.firelight.fireDownloadPercent(part), part, "Downloading", download.name)
    }
    val line = busy?.trimEnd('…', '.', ' ')?.takeIf { it.isNotEmpty() } ?: return null
    val m = counted.find(line)
    if (m != null) {
        val (first, rest, n, all) = m.destructured
        // covers, backgrounds and logos are all artwork
        val what = if (first == "Covers" || first == "Backgrounds" || first == "Finding") "Artwork" else first
        val about = rest.trim().let { if (it == "files" || it == "artwork") "" else it }
        return Work("$what $n of $all", (all.toFloatOrNull() ?: 0f).let { if (it > 0f) ((n.toFloatOrNull() ?: 0f) / it).coerceIn(0f, 1f) else null }, what, (if (about.isEmpty()) "" else "$about, ") + "$n of $all")
    }
    val short = when {
        line.startsWith(AppViewModel.LOOKING) -> AppViewModel.LOOKING
        line.startsWith("Waiting") -> "Waiting for root"
        line.startsWith("Uninstalling") -> "Uninstalling"
        else -> line.substringBefore(" for ")
    }
    return Work(short, null, short, if (line.startsWith(AppViewModel.LOOKING + ":")) line.substringAfter(": ") else if (line == short) "This can take a moment" else line)
}

internal fun workNow(vm: AppViewModel): Work? = work(vm.busy, vm.download)

/** A screen that is narrow, not held upright and used only by touch has neither strip nor bar: there the sign stands in a pill at the bottom left. */
@Composable
internal fun signPill(): Boolean = !LocalShowsHints.current && !upright()

/** What the pill takes at the bottom of a page: 44 for a finger, and the edge below it. */
internal val PILL_ROOM = 44.dp + FireSpec.EDGE

/** How many of the pages on the screen leave room for the pill. Without one there is no pill: it would lie over something for good. */
internal val LocalPills = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableIntState?> { null }

/** The room a page that scrolls has at its end for the pill, always, whether work goes on or not; nothing where the sign stands elsewhere. A page with nothing in that corner calls it too, and needs no room. */
@Composable
internal fun pillRoom(): Dp {
    if (!signPill()) return 0.dp
    val pages = LocalPills.current
    androidx.compose.runtime.DisposableEffect(pages) { pages?.let { it.intValue++ }; onDispose { pages?.let { it.intValue-- } } }
    return PILL_ROOM
}

/** The sign in its pill, over [below], the height of the touch buttons. */
@Composable
internal fun SignPill(below: Dp, modifier: Modifier) {
    val work = app.hearth.home.ui.firelight.LocalFireWork.current ?: return
    if (signPill()) androidx.compose.foundation.layout.Box(modifier.padding(LocalCameraSides.current).padding(start = sidePad(), bottom = below + FireSpec.EDGE)) { app.hearth.home.ui.firelight.FireWorkPill(work) }
}

/** What the sign shows of the work that goes on, null for nothing. Not in the setup, which has its own, and not while a game starts. Where it stands: [CameraStrip], [HintBar], or the pill in AppRoot. */
@Composable
internal fun rememberWorkSign(vm: AppViewModel): FireWorkNow? {
    val now = workNow(vm)
    // one and the same as long as the app runs: a new one in the middle of a tap would lose the tap
    val open = remember(vm) { { Sounds.tap(FireSound.Select) { vm.dialog = Dlg.Work } } }
    // what is over at once shows nothing
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(now == null) { if (now != null) { kotlinx.coroutines.delay(300); on = true } else on = false }
    // Hearth's own update runs in its row while the System page is open
    val inRow = vm.download?.own == true && vm.current is Screen.Settings && vm.settingsDetail && vm.settingsPage == SettingsPages.SYSTEM
    if (now == null || !on || inRow || vm.current is Screen.FirstRun || vm.launching != null) return null
    // over an open window or a page for typing a tap would close it
    val tap: (() -> Unit)? = if (vm.dialog != null) null else open
    return FireWorkNow(now.words, LocalPal.current.fire, now.share, LocalAnim.current, tap)
}
