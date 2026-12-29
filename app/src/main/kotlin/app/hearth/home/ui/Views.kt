package app.hearth.home.ui

import app.hearth.home.AppViewModel
import app.hearth.home.Dlg
import app.hearth.home.Settings
import app.hearth.home.ui.firelight.FireIcons

/** How games are shown: the same views, words and places as in the other Firelight apps. The cards are only Hearth's. */
enum class GameView(val title: String, val words: String, val icon: List<String>) {
    Grid("Grid", "Covers with their names", FireIcons.grid),
    // these two icons move into the kit later
    List("List", "Names, state and play time", listOf("M9 6h11M9 12h11M9 18h11", "M4.5 6h.01M4.5 12h.01M4.5 18h.01")),
    Showcase("Showcase", "One row of covers over the game's picture", listOf("M3 6h9v12H3z", "M15 8h2.5v8H15z", "M20.5 9.5v5")),
    Cards("Cards", "One large cover with its details", FireIcons.cards),
}

/** The view of the games. It is stored as it always was, in three settings, so an older backup keeps what was chosen. */
fun gameView(s: Settings): GameView = when {
    s.gameStyle == 1 -> GameView.Showcase
    s.gameCards -> GameView.Cards
    s.gameGrid -> GameView.Grid
    else -> GameView.List
}

fun withGameView(s: Settings, v: GameView): Settings =
    if (v == GameView.Showcase) s.copy(gameStyle = 1) else s.copy(gameStyle = 0, gameGrid = v == GameView.Grid, gameCards = v == GameView.Cards)

/** What "View" offers on a screen, and what is on now. */
class ViewChoice(val now: GameView, val views: List<GameView>, val pick: (GameView) -> Unit)

/** The games of every platform. */
fun gameViews(vm: AppViewModel) = ViewChoice(gameView(vm.data.value.settings), GameView.values().toList()) { v -> vm.set { withGameView(it, v) } }

private fun twoViews(grid: Boolean, put: (Boolean) -> Unit) = ViewChoice(if (grid) GameView.Grid else GameView.List, listOf(GameView.Grid, GameView.List)) { put(it == GameView.Grid) }
fun platformViews(vm: AppViewModel) = twoViews(vm.data.value.settings.platformGrid) { g -> vm.set { it.copy(platformGrid = g) } }
fun appViews(vm: AppViewModel) = twoViews(vm.data.value.settings.appsGrid) { g -> vm.set { it.copy(appsGrid = g) } }

/** The window "View". The words under the names are about games, so the two views of the platforms and the apps go without. */
fun openViews(vm: AppViewModel, c: ViewChoice) {
    vm.dialog = Dlg.Pick("View", c.views.map { it.title }, c.views.indexOf(c.now), subs = if (GameView.Showcase in c.views) c.views.map { it.words } else null, coals = true) { c.pick(c.views[it]) }
}
