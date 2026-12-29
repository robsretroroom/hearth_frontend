package app.hearth.home.ui

import app.hearth.home.AppViewModel
import app.hearth.home.Dlg
import app.hearth.home.Settings
import app.hearth.home.ui.firelight.FireView
import app.hearth.home.ui.firelight.FireViewWindow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester

/** The view of the games. It is stored as it always was, in three settings, so an older backup keeps what was chosen. */
fun gameView(s: Settings): FireView = when {
    s.gameStyle == 1 -> FireView.Showcase
    s.gameCards -> FireView.Cards
    s.gameGrid -> FireView.Grid
    else -> FireView.List
}

fun withGameView(s: Settings, v: FireView): Settings =
    if (v == FireView.Showcase) s.copy(gameStyle = 1) else s.copy(gameStyle = 0, gameGrid = v == FireView.Grid, gameCards = v == FireView.Cards)

/** What "View" offers on a screen, and what is on now. */
class ViewChoice(val now: FireView, val views: List<FireView>, val pick: (FireView) -> Unit)

/** The games of every platform. */
fun gameViews(vm: AppViewModel) = ViewChoice(gameView(vm.data.value.settings), FireView.values().toList()) { v -> vm.set { withGameView(it, v) } }

private fun twoViews(grid: Boolean, put: (Boolean) -> Unit) = ViewChoice(if (grid) FireView.Grid else FireView.List, listOf(FireView.Grid, FireView.List)) { put(it == FireView.Grid) }
fun platformViews(vm: AppViewModel) = twoViews(vm.data.value.settings.platformGrid) { g -> vm.set { it.copy(platformGrid = g) } }
fun appViews(vm: AppViewModel) = twoViews(vm.data.value.settings.appsGrid) { g -> vm.set { it.copy(appsGrid = g) } }

/** The words under the names are about games, so the two views of the platforms and the apps go without. */
val ViewChoice.lines: Boolean get() = FireView.Showcase in views

fun openViews(vm: AppViewModel, c: ViewChoice) { vm.dialog = Dlg.View(c) }

/** The kit's window "View". It has no buttons: choosing closes it, and so do B, Back and a tap beside it. The focus starts on the current view. */
@Composable
internal fun ViewWindow(vm: AppViewModel, c: ViewChoice, inside: Modifier) {
    val fr = rememberAutoFocus()
    var at by remember { mutableStateOf<Int?>(null) }
    val mods = c.views.mapIndexed { i, v ->
        (if (v == c.now) Modifier.focusRequester(fr) else Modifier).kitItem({ on -> if (on) at = i else if (at == i) at = null }) { vm.dialog = null; c.pick(v) }
    }
    FireViewWindow(c.views, c.now, at, LocalPal.current.fire, inside, c.lines, LocalAnim.current, { mods[it] })
}
