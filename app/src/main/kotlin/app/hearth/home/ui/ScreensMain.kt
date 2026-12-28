package app.hearth.home.ui

import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.fireLongName
import app.hearth.home.ui.firelight.fireFocusFill
import app.hearth.home.ui.firelight.fireInk
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import app.hearth.home.ui.firelight.fireBarFade
import app.hearth.home.ui.firelight.fireListFade
import androidx.compose.ui.layout.layout
import app.hearth.home.ui.firelight.fireSetupCount
import app.hearth.home.ui.firelight.fireSetupNext
import app.hearth.home.ui.firelight.FireSetupLogo
import app.hearth.home.ui.firelight.FireSetupTask
import app.hearth.home.ui.firelight.FireOptionCard
import app.hearth.home.ui.firelight.fireCaps
import app.hearth.home.ui.firelight.FireKey
import app.hearth.home.ui.firelight.FireField
import app.hearth.home.ui.firelight.hearth.HearthAppTile
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.style.TextOverflow
import app.hearth.home.ui.firelight.FireApp
import app.hearth.home.ui.firelight.FireBrand
import app.hearth.home.ui.firelight.FireContinueTile
import app.hearth.home.ui.firelight.FireCover
import app.hearth.home.ui.firelight.FireEmberDot
import app.hearth.home.ui.firelight.FireFocusKind
import app.hearth.home.ui.firelight.fireFocus
import app.hearth.home.ui.firelight.fireGlass
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.FireTile
import app.hearth.home.ui.firelight.FireType
import app.hearth.home.ui.firelight.fireText
import app.hearth.home.ui.firelight.fireTitle
import app.hearth.home.ui.firelight.hearth.LocalItemFocused
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.home.AppInfo
import app.hearth.home.AppViewModel
import app.hearth.home.Catalog
import app.hearth.home.Dlg
import app.hearth.home.counted
import app.hearth.home.GameEntry
import app.hearth.home.LaunchEngine
import app.hearth.home.LaunchKind
import app.hearth.home.LaunchSpec
import app.hearth.home.Pad
import app.hearth.home.Screen
import app.hearth.home.Scanner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

// ======================= Platforms =======================

@Composable
fun PlatformsScreen(vm: AppViewModel) {
    if (vm.reorderMode) ReorderScreen(vm) else PlatformsNormal(vm)
}

/** X or A picks a platform up, up and down move it, A drops it, B is done. A finger can use the arrows. */
@Composable
private fun ReorderScreen(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    var held by remember { mutableStateOf<String?>(null) }
    var cur by remember { mutableStateOf<String?>(null) }
    PadEffect(vm) { if (it == Pad.X) held = if (held == null) cur else null }
    Frame(
        "Order of platforms", listOf("A" to (if (held == null) "Pick up" else "Drop"), "B" to "Done"), // X does the same as A, so it has no hint
        trailing = { CButton("Done", { vm.reorderMode = false }, page = true) },
    ) {
        LazyColumn(Modifier.fillMaxSize().fireBarFade(), contentPadding = PaddingValues(horizontal = sidePad(), vertical = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(d.systems, key = { _, s -> s.id }) { i, s ->
                val isHeld = held == s.id
                FocusBox(
                    { held = if (isHeld) null else s.id },
                    (if (i == 0) Modifier.focusRequester(fr) else Modifier).fillMaxWidth().onPreviewKeyEvent { e ->
                        if (!isHeld) return@onPreviewKeyEvent false
                        val up = e.key == Key.DirectionUp || e.key == Key.DirectionLeft
                        val down = e.key == Key.DirectionDown || e.key == Key.DirectionRight
                        if (!up && !down) return@onPreviewKeyEvent false
                        if (e.type == KeyEventType.KeyDown) vm.moveSystem(s.id, if (up) -1 else 1)
                        true
                    },
                    background = p.surface, onFocus = { cur = s.id },
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(32.dp)) { if (isHeld) FireEmberDot(true, p.fire, size = 10.dp, strong = true) else Label((i + 1).toString(), size = 17, color = LocalPal.current.sub) }
                        Column(Modifier.weight(1f)) {
                            BasicText(s.name, style = fireTitle(20.sp, LocalPal.current.text, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            SubLabel(if (isHeld) "Picked up. Move it with up and down, " + LocalLetters.current.of("A") + " drops it" else (counted(d.games[s.id].orEmpty().size, "game")), maxLines = 1)
                        }
                        Label("▲", Modifier.clip(RoundedCornerShape(50)).clickable { vm.moveSystem(s.id, -1) }.padding(horizontal = 14.dp, vertical = 8.dp), 16, LocalPal.current.sub)
                        Label("▼", Modifier.clip(RoundedCornerShape(50)).clickable { vm.moveSystem(s.id, 1) }.padding(horizontal = 14.dp, vertical = 8.dp), 16, LocalPal.current.sub)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformsNormal(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    // back from reordering, the focus is on the button that opened it, at once; else on the first entry
    val fromReorder = remember { vm.reorderFromButton.also { vm.reorderFromButton = false } }
    val reorderFr = remember { FocusRequester() }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (fromReorder) runCatching { reorderFr.requestFocus() }
        delay(80)
        runCatching { (if (fromReorder) reorderFr else fr).requestFocus() }
    }
    val grid = d.settings.platformGrid
    val fav = remember(d.games, d.meta) { vm.favorites() }
    val rec = remember(d.games, d.meta) { vm.recent() }

    /** [short] is the line on a tile, [sub] the longer one in the list. */
    data class Tile(val id: String, val name: String, val sub: String, val short: String, val ok: Boolean?, val game: GameEntry? = null)
    val last = d.settings.lastGameId?.let { id -> vm.allVisible().find { it.id == id } }
    val tiles = buildList {
        if (last != null) add(Tile("__continue", "Continue", last.title + "  ·  " + (d.systems.find { it.id == last.systemId }?.name ?: ""), "", null, last))
        if (rec.isNotEmpty() && d.settings.showRecent) add(Tile("__recent", "Recent", counted(rec.size, "game"), counted(rec.size, "game"), null))
        if (fav.isNotEmpty() && d.settings.showFavorites) add(Tile("__fav", "Favorites", counted(fav.size, "game"), counted(fav.size, "game"), null))
        d.systems.forEach { s ->
            val emu = Catalog.all(d).find { it.id == s.emulatorId }
            val n = d.games[s.id].orEmpty().count { d.meta[it.id]?.hidden != true }
            val ok = emu != null && vm.isInstalled(emu)
            val which = if (emu == null) "No emulator yet" else if (ok) emu.name else emu.name + " is not installed"
            add(Tile(s.id, s.name, counted(n, "game") + "  ·  " + which, if (ok) counted(n, "game") else "No emulator yet", ok))
        }
    }

    fun openTile(t: Tile) { val g = t.game; if (g != null) vm.openGame(g) else vm.open(Screen.Games(t.id)) }
    fun tileSettings(t: Tile): (() -> Unit)? = if (t.id.startsWith("__")) null else ({ vm.open(Screen.SystemEdit(t.id)) })

    PadEffect(vm) {
        when (it) {
            Pad.Y -> vm.open(Screen.Search)
            Pad.START -> openMenu(vm, if (grid) Icons.apps else Icons.list, { vm.set { s -> s.copy(platformGrid = !s.platformGrid) } })
            else -> {}
        }
    }

    // the card view held sideways: the wide Continue card, then the other tiles in columns of two, scrolling sideways
    val sideways = grid && !upright()
    // the wide cover of the game played last, for the Continue card
    LaunchedEffect(last?.id) { if (last != null && grid) vm.ensureArt(last) }

    val hints = buildList {
        // without a platform there is no library to go to, and A presses the button on the screen
        val none = d.systems.isEmpty()
        add("A" to (if (none) "Select" else "Open")); add("Y" to "Search")
        if (!none) add("B" to "Library")
        add("Start" to "Menu")
    }
    // Showcase: behind the list, the background of the focused entry's last-played game, the same way as on the game screens
    var focusedTile by remember { mutableStateOf<String?>(null) }
    val showcase = d.settings.gameStyle == 1
    val hero = remember(showcase, focusedTile, tiles, d.meta) {
        if (!showcase) null else {
            val t = tiles.find { it.id == focusedTile } ?: tiles.firstOrNull()
            val pool = when {
                t == null -> emptyList()
                t.game != null -> listOf(t.game)
                t.id == "__recent" -> rec
                t.id == "__fav" -> fav
                else -> d.games[t.id].orEmpty().filter { d.meta[it.id]?.hidden != true }
            }
            // last played first, then the list order, so a platform not played yet uses its first game with a picture
            pool.withIndex().sortedWith(compareBy({ -(d.meta[it.value.id]?.lastPlayed ?: 0L) }, { it.index }))
                .firstNotNullOfOrNull { fileOf(d.meta[it.value.id]?.hero) }
        }
    }
    Box(Modifier.fillMaxSize()) {
    if (showcase) {
        // as in the library: the background follows after a short pause, so moving on quickly does not flicker, and fades. The same picture does not fade
        val anim = LocalAnim.current
        var shownHero by remember { mutableStateOf(hero) }
        LaunchedEffect(hero) { if (hero != shownHero) { if (anim) delay(300); shownHero = hero } }
        androidx.compose.animation.Crossfade(shownHero, animationSpec = androidx.compose.animation.core.tween(if (anim) 300 else 0), label = "homeBg") { Backdrop(it, d.settings.bgBlur) }
    }
    Frame(
        "Hearth",
        hints,
        headerCenter = {
            FireBrand(FireApp.Hearth, "Hearth", p.fire)
        },
        status = true,
        hasTrailing = false,
        onSearch = { vm.open(Screen.Search) },
        bar = {
            MainBar(
                vm, hints, emptySet(),
                if (grid) Icons.apps else Icons.list, { vm.set { s -> s.copy(platformGrid = !s.platformGrid) } },
            )
        },
        bleed = sideways && tiles.isNotEmpty() && d.systems.isNotEmpty(),
    ) {
        if (d.systems.isEmpty()) {
            // nothing found yet: the folders exist but hold no games, or no folder was chosen
            EmptyState(
                "No platforms yet",
                if (d.settings.romRoot.isBlank()) "Choose the folder that holds your games, or add a platform yourself."
                else "Copy your games into the platform folders in " + d.settings.romRoot.substringAfter("/storage/").let { "…/" + it.substringAfter('/', it) } + ", then press Rescan. Hearth adds each platform it finds games for.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CButton("Rescan", { vm.rescan() }, Modifier.focusRequester(fr), page = true)
                    HButton({ vm.dialog = Dlg.AddSystem }, Modifier.tourTarget(vm, "add"), icon = Icons.addPlatform, label = "Add platform", size = 44.dp)
                }
                Spacer(Modifier.height(4.dp))
                CButton("Choose another folder", {
                    vm.pickFolder?.invoke { path -> vm.useRoms(path) }
                })
            }
        } else if (tiles.isEmpty()) {
            EmptyState("No platforms yet", "Add a platform and point it at the folder with your games.") {
                CButton("Add a platform", { vm.dialog = Dlg.AddSystem }, Modifier.focusRequester(fr), page = true)
            }
        } else Column(Modifier.fillMaxSize()) {
          Box(Modifier.weight(1f)) {
           if (sideways) HomeRow(tiles.size, last != null, Modifier.fillMaxSize()) { i, tileModifier, height ->
               val t = tiles[i]
               FocusBox({ openTile(t) }, (if (i == 0) Modifier.focusRequester(fr).tourTarget(vm, "tile") else Modifier).then(tileModifier), plain = true, onFocus = { focusedTile = t.id }, onLongClick = tileSettings(t)) {
                   val on = LocalItemFocused.current
                   if (t.game != null) ContinueCard(vm, t.game, on, Modifier.fillMaxSize(), height)
                   else FireTile(t.name, t.short, p.fire, on, Modifier.fillMaxSize(), t.ok, LocalAnim.current)
               }
           } else if (grid) {
            // the canvas's tiles at Hearth's own size: four to a row on a handheld, three on a 4:3 one (four would split the longer names), the Continue tile two wide
            val wide = LocalScreenSize.current.width
            val columns = if (wide < 700.dp) (if (upright()) 2 else 3) else if (wide < 1000.dp) 4 else 5
            val tileH = if (columns == 5) 150.dp else 122.dp
            LazyVerticalGrid(
                GridCells.Fixed(columns), Modifier.fillMaxSize().fireBarFade(),
                contentPadding = PaddingValues(horizontal = sidePad(), vertical = FireSpec.EDGE),
                horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
            ) {
                itemsIndexed(tiles, span = { _, t -> GridItemSpan(if (t.game != null) 2 else 1) }) { i, t ->
                    // the Continue card: its wide picture across the screen, with the words below it
                    val cardH = (wide - sidePad() * 2) / WIDE + CONTINUE_WORDS
                    FocusBox({ openTile(t) }, (if (i == 0) Modifier.focusRequester(fr).tourTarget(vm, "tile") else Modifier).fillMaxWidth().height(if (t.game != null) cardH else tileH), plain = true, onFocus = { focusedTile = t.id }, onLongClick = tileSettings(t)) {
                        val on = LocalItemFocused.current
                        if (t.game != null) {
                            ContinueCard(vm, t.game, on, Modifier.fillMaxSize(), cardH)
                        } else FireTile(t.name, t.short, p.fire, on, Modifier.fillMaxSize(), t.ok, LocalAnim.current)
                    }
                }
            }
           } else {
            LazyColumn(Modifier.fillMaxSize().fireBarFade(), contentPadding = PaddingValues(horizontal = sidePad(), vertical = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(tiles) { i, t ->
                    FocusBox({ openTile(t) }, (if (i == 0) Modifier.focusRequester(fr).tourTarget(vm, "tile") else Modifier).fillMaxWidth(), background = p.surface, onFocus = { focusedTile = t.id }, onLongClick = tileSettings(t)) {
                        val q = LocalPal.current
                        Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(t.name, style = fireTitle(20.sp, q.text, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                BasicText(t.sub, style = fireText(FireType.SMALL, q.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (t.ok != null) { Spacer(Modifier.width(12.dp)); FireEmberDot(t.ok, p.fire) }
                        }
                    }
                }
            }
           }
          }
          // always the same place: centred, just above the bottom bar
          Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
              HButton({ vm.dialog = Dlg.AddSystem }, Modifier.tourTarget(vm, "add"), icon = Icons.addPlatform, label = "Add platform")
              if (d.systems.size > 1) HButton({ vm.reorderFromButton = true; vm.reorderMode = true }, Modifier.focusRequester(reorderFr), label = "Reorder")
          }
        }
    }
    }
}

/** Room for the words of the Continue card: CONTINUE, up to two lines of the title, when it was played. */
private val CONTINUE_WORDS = 104.dp

/**
 * The Continue card: the wide picture of the game played last at the top, the words below it. [height] is the card's height:
 * the picture keeps its shape, as wide as the card, and gives way when the words need the room.
 */
@Composable
private fun ContinueCard(vm: AppViewModel, g: GameEntry, on: Boolean, modifier: Modifier, height: Dp) {
    val d by vm.data.collectAsState()
    val f = LocalPal.current.fire
    val m = d.meta[g.id]
    val sys = d.systems.find { it.id == g.systemId }
    val caps = if (sys != null) "Continue · " + Catalog.shortName(sys) else "Continue"
    val sub = listOfNotNull(
        m?.lastPlayed?.takeIf { it > 0 }?.let { "Played " + agoText(it) },
        m?.plays?.takeIf { it > 1 }?.let { "$it times" },
    ).joinToString("  ·  ")
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    val hasPicture = remember(m?.wide, m?.hero, m?.cover) { listOf(m?.wide, m?.hero).any { p -> p != null && File(p).exists() } || vm.coverOf(g) != null }
    if (!hasPicture) {
        // no picture at all: just the words, on the kit's tile
        FireContinueTile(caps, g.title, sub, f, on, modifier, titleSize = 30f, animate = LocalAnim.current)
        return
    }
    BoxWithConstraints(
        modifier.fireFocus(on, FireFocusKind.Grow, FireSpec.TILE_RADIUS, f, LocalAnim.current).clip(shape)
            .fireFocusFill(on, f, shape, LocalAnim.current, Modifier.fireGlass(f, shape)),
    ) {
        val picture = minOf(maxWidth / WIDE, height - CONTINUE_WORDS)
        Column(Modifier.fillMaxSize()) {
            WidePicture(vm, g, sys?.artRatio ?: "2:3", Modifier.fillMaxWidth().height(picture))
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.Center) {
                BasicText(caps.uppercase(), style = fireCaps(fireInk(on, f.onFocusAccent, f.accent, LocalAnim.current)), maxLines = 1)
                BasicText(g.title, Modifier.padding(top = 3.dp, bottom = 3.dp), style = fireTitle(22.sp, fireInk(on, f.onFocus, f.text, LocalAnim.current)), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (sub.isNotEmpty()) BasicText(sub, style = fireText(FireType.SMALL, fireInk(on, f.onFocusSub, f.sub, LocalAnim.current)), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * The start page's tiles held sideways: the Continue card first ([hasBig]), then columns of two. The columns are sized so that a part of
 * the next one always shows at the right edge while there is more; when everything fits, nothing scrolls.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HomeRow(count: Int, hasBig: Boolean, modifier: Modifier, item: @Composable (index: Int, modifier: Modifier, height: Dp) -> Unit) {
    BoxWithConstraints(modifier) {
        val gap = FireSpec.GAP
        val start = sidePad() + cameraStart()
        val end = sidePad() + cameraEnd()
        val h = maxHeight - FireSpec.EDGE * 2
        val clear = maxWidth - cameraStart() - cameraEnd()
        // as wide as its picture wants to be, but the other tiles keep about half of the screen
        val big = if (!hasBig) 0.dp else minOf((h - CONTINUE_WORDS) * WIDE, clear * (if (clear < 700.dp) 0.50f else 0.44f))
        // the room to the right of the Continue card, up to the screen's edge or the camera
        val room = maxWidth - start - cameraEnd() - (if (hasBig) big + gap else 0.dp)
        val columns = ((count - (if (hasBig) 1 else 0)) + 1) / 2
        val whole = ((room / (158.dp + gap)).toInt()).coerceAtLeast(1)
        val peek = 0.3f
        val tileW = if (columns <= whole) minOf((room - sidePad() - gap * (columns - 1)) / columns.coerceAtLeast(1), 210.dp)
        else (room - gap * whole) / (whole + peek)
        val dens = LocalDensity.current
        // a focused tile stops clear of the camera, with the edge of the next column still in view
        val before = with(dens) { start.toPx() }
        val after = with(dens) { (cameraEnd() + gap + tileW * peek).toPx() }
        val spec = remember(before, after) {
            object : androidx.compose.foundation.gestures.BringIntoViewSpec {
                override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = when {
                    size + before + after > containerSize || offset < before -> offset - before
                    offset + size > containerSize - after -> offset + size - (containerSize - after)
                    else -> 0f
                }
            }
        }
        CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides spec) {
            LazyHorizontalGrid(
                GridCells.Fixed(2), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = start, end = end, top = FireSpec.EDGE, bottom = FireSpec.EDGE),
                horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                items(count, span = { i -> GridItemSpan(if (hasBig && i == 0) 2 else 1) }) { i ->
                    val isBig = hasBig && i == 0
                    item(i, Modifier.fillMaxHeight().width(if (isBig) big else tileW), if (isBig) h else (h - gap) / 2)
                }
            }
        }
    }
}

// ======================= Games =======================

@Composable
fun GamesScreen(vm: AppViewModel, s: Screen.Games) {
    val d by vm.data.collectAsState()
    if (d.settings.gameStyle == 1 && !s.hidden) { ShowcaseScreen(vm, s); return }
    val p = LocalPal.current
    val compact = LocalCompact.current
    val sys = vm.systemCfg(s.systemId)
    val special = s.systemId.startsWith("__")
    val title = when (s.systemId) {
        "__fav" -> "Favorites"
        "__recent" -> "Recent"
        else -> (sys?.name ?: "Games") + if (s.hidden) " · hidden" else ""
    }
    val games: List<GameEntry> = remember(d, s) {
        when (s.systemId) {
            "__fav" -> vm.favorites()
            "__recent" -> vm.recent()
            else -> vm.gamesOf(s.systemId, s.hidden)
        }
    }
    val cards = d.settings.gameCards && games.isNotEmpty()
    val grid = d.settings.gameGrid && !cards && games.isNotEmpty()
    // Favorites and Recent mix platforms: grid and cards use one shape, the list keeps each cover's own platform shape
    val ratio = if (special) d.settings.favCoverShape else (sys?.artRatio ?: "3:4")
    fun ratioOf(g: GameEntry): String = if (special) (d.systems.find { it.id == g.systemId }?.artRatio ?: "3:4") else ratio
    val reqs = remember { HashMap<Int, FocusRequester>() }
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val rowState = rememberLazyListState()
    var fi by remember { mutableStateOf(0) }
    val fr = rememberAutoFocus()
    // Grid and list by touch: the first tap selects a game, the second starts it, so a wrong tap never starts one. A game that had the
    // focus is selected already. By touch nothing has the focus, so the selected game is shown as if it had it
    var picked by remember(s.systemId, s.hidden) { mutableStateOf<String?>(null) }
    fun press(i: Int, g: GameEntry) {
        if (!vm.byTouch || picked == g.id) { vm.openGame(g); return }
        picked = g.id
        fi = i
        runCatching { reqs[i]?.requestFocus() }
    }

    suspend fun focusIdx(i: Int) {
        if (i !in games.indices) return
        if (cards) { fi = i; delay(60); runCatching { reqs[-1]?.requestFocus() }; return }
        if (grid) gridState.scrollToItem(i) else listState.scrollToItem(i)
        delay(90)
        runCatching { reqs[i]?.requestFocus() }
    }

    // Focus: only the Home button or gesture jumps to the game played last. Everything else (B, search, settings,
    // switching platform) returns to the game that was focused on this platform before, or to the first one.
    var restored by remember(s.systemId) { mutableStateOf(false) }
    LaunchedEffect(vm.homeTick, s.systemId) {
        if (games.isNotEmpty()) {
            val lastId = if (vm.jumpToLast && d.settings.returnToGame) d.settings.lastGameId else null
            val target = lastId?.let { id -> games.indexOfFirst { it.id == id } }?.takeIf { it >= 0 }
                ?: vm.focusMemory[s.systemId]?.let { id -> games.indexOfFirst { it.id == id } }?.takeIf { it >= 0 }
                ?: 0
            vm.jumpToLast = false
            focusIdx(target)
        }
        restored = true
    }
    LaunchedEffect(fi, restored) {
        if (restored) games.getOrNull(fi)?.let { vm.focusMemory[s.systemId] = it.id }
    }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val isPc = sys?.id == "pc" && !s.hidden
    // Add game and Platform settings sit in the Start menu
    val extras = buildList {
        if (isPc) add(BarAction("Add game", Icons.plus) { vm.dialog = Dlg.AddPcGame })
        if (sys?.id == "android") add(BarAction("Add apps", Icons.plus) { vm.dialog = Dlg.AddApps })
        if (!special && !s.hidden) add(BarAction("Platform settings", Icons.platform) { vm.open(Screen.SystemEdit(s.systemId)) })
    }
    PadEffect(vm) { pad ->
        val g = games.getOrNull(fi)
        when (pad) {
            Pad.X -> {
                if (g != null) vm.dialog = Dlg.GameMenu(g)
            }
            Pad.Y -> {
                if (g != null) vm.toggleFavorite(g)
            }
            Pad.START -> openMenu(vm, if (cards) Icons.cards else if (grid) Icons.apps else Icons.list, { vm.cycleGameView() }, extras)
            Pad.SELECT -> {}
            Pad.L1, Pad.R1 -> {
                if (!s.hidden) vm.stepPlatform(s.systemId, pad == Pad.R1)
            }
        }
    }

    // Y only shows while a game is focused, and is struck through when that game is a favorite already
    val focusedGame = games.getOrNull(fi)
    val focusedFav = focusedGame != null && d.meta[focusedGame.id]?.favorite == true
    val hints = if (games.isEmpty()) buildList {
        // nothing to play and no options: A presses the button on the screen, where there is one
        if (!special && !s.hidden) add("A" to "Select")
        add("B" to "Systems"); add("Start" to "Menu")
    } else buildList {
        add("A" to "Play"); add("X" to "Options")
        if (focusedGame != null) add("Y" to (if (focusedFav) "~Favorite" else "Favorite"))
        add("B" to "Systems"); add("Start" to "Menu")
    }

    Frame(
        title,
        hints,
        trailing = {},
        onSearch = { vm.open(Screen.Search) },
        headerCenter = {
            if (!s.hidden && (special || sys != null)) PlatformTabs(vm, d.systems, s.systemId)
            else Label(title, size = 30, weight = FontWeight.SemiBold)
        },
        status = !upright(),
        hasTrailing = false,
        bar = {
            MainBar(vm, hints, emptySet(), if (cards) Icons.cards else if (grid) Icons.apps else Icons.list, { vm.cycleGameView() }, extras)
        },
    ) {
        if (games.isEmpty()) {
            EmptyState(
                if (s.hidden) "Nothing hidden" else "No games found",
                if (special) "Play something or mark a game as a favorite and it shows up here."
                else "Check that the folder is right and that the file types match, then scan again.",
            ) {
                if (!special && !s.hidden) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CButton("Platform settings", { vm.open(Screen.SystemEdit(s.systemId)) }, Modifier.focusRequester(fr), page = true)
                        CButton("Scan again", { vm.rescan() })
                    }
                    Spacer(Modifier.height(4.dp))
                    CButton("Scan report", { vm.showScanReport(s.systemId) })
                }
            }
        } else if (cards) {
            GameCards(vm, games, ratio, special, fi, { fi = it }, reqs, rowState) { i -> scope.launch { focusIdx(i) } }
        } else if (grid) {
            LazyVerticalGrid(
                GridCells.Adaptive(coverColumn(ratio, 120.dp, 160.dp, 200.dp)), Modifier.fillMaxSize().fireBarFade(), state = gridState,
                contentPadding = PaddingValues(horizontal = sidePad(), vertical = FireSpec.EDGE),
                horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
            ) {
                itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
                    val m = d.meta[g.id]
                    val req = reqs.getOrPut(i) { FocusRequester() }
                    FocusBox(
                        { press(i, g) }, Modifier.fillMaxWidth().focusRequester(req).then(if (i == 0) Modifier.tourTarget(vm, "game") else Modifier),
                        plain = true, shown = vm.byTouch && picked == g.id, onFocus = { fi = i; picked = g.id }, onLongClick = { vm.dialog = Dlg.GameMenu(g) },
                    ) {
                        // the title only shows on the selected cover, so the grid stays calm
                        FireCover(g.title, p.fire, LocalItemFocused.current, Modifier.fillMaxWidth().aspectRatio(ratioValue(ratio)), showTitle = fi == i, animate = LocalAnim.current) {
                            CoverArt(remember(m?.cover) { vm.coverOf(g) }, g.title, ratio, Modifier.fillMaxWidth(), uniform = special, radius = 0.dp, missingTitle = fi != i)
                            if (m?.favorite == true) FavStar(Modifier.align(Alignment.TopEnd).padding(8.dp), 18.dp)
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxSize().padding(start = sidePad(), end = sidePad(), top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                val panel = RoundedCornerShape(FireSpec.TILE_RADIUS)
                LazyColumn(
                    Modifier.weight(1f).fillMaxHeight().fireGlass(p.fire, panel).clip(panel), state = listState,
                    contentPadding = PaddingValues(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
                        val m = d.meta[g.id]
                        val req = reqs.getOrPut(i) { FocusRequester() }
                        FocusBox(
                            { press(i, g) }, Modifier.fillMaxWidth().focusRequester(req).then(if (i == 0) Modifier.tourTarget(vm, "game") else Modifier).heightIn(min = 46.dp),
                            shown = vm.byTouch && picked == g.id, onFocus = { fi = i; picked = g.id }, onLongClick = { vm.dialog = Dlg.GameMenu(g) }, contentAlignment = Alignment.CenterStart,
                        ) {
                            val q = LocalPal.current
                            val details = listOfNotNull(m?.released, m?.genre, m?.developer, m?.publisher)
                            // the selected game stands taller: its title in the serif, its facts under it
                            val tall = fi == i && !compact
                            Row(Modifier.padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (tall && details.isNotEmpty()) 12.dp else 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (compact) {
                                    CoverArt(remember(m?.cover) { vm.coverOf(g) }, g.title, ratioOf(g), Modifier.height(40.dp), radius = 6.dp)
                                    Spacer(Modifier.width(4.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (m?.favorite == true) { FavStar(size = 15.dp); Spacer(Modifier.width(8.dp)) }
                                        BasicText(
                                            g.title, Modifier.weight(1f, fill = false).fireLongName(LocalItemFocused.current, LocalAnim.current), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            style = if (tall) fireTitle(21.sp, q.text) else fireText(17.sp, q.text),
                                        )
                                    }
                                    if (tall && details.isNotEmpty()) MetaLine(details)
                                }
                                if (g.discs > 1) Pill(g.discs.toString() + " discs")
                                if (special) SubLabel(d.systems.find { it.id == g.systemId }?.let { Catalog.shortName(it) } ?: "", maxLines = 1)
                            }
                        }
                    }
                }
                if (!compact) {
                    // the cover of the selected game sits to the right of the list, with when and how often it was played under it
                    val shown = games.getOrNull(fi)
                    if (shown != null) {
                        val r = ratioValue(ratioOf(shown))
                        // what is left between the header and the bar, without the line under the cover
                        val room = LocalScreenSize.current.height - LocalTopInset.current - FireSpec.HEADER - FireSpec.BAR - 14.dp - 32.dp
                        val coverW = minOf(room * r, 240.dp)
                        Column(Modifier.width(coverW), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            CoverArt(remember(shown.id, d.meta[shown.id]?.cover) { vm.coverOf(shown) }, shown.title, ratioOf(shown), Modifier.width(coverW), radius = 18.dp)
                            val m = d.meta[shown.id]
                            val last = m?.lastPlayed ?: 0L
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FireEmberDot(last > 0, p.fire)
                                BasicText(
                                    if (last <= 0) "Not played yet" else when (val n = m?.plays ?: 0) { 0 -> "Last played"; 1 -> "Played once"; else -> "Played $n times" },
                                    Modifier.padding(start = 8.dp).weight(1f), style = fireText(FireType.SMALL, p.sub), maxLines = 1,
                                )
                                if (last > 0) BasicText(agoText(last), style = fireText(FireType.SMALL, p.sub), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A stack of covers: the selected game in front, the next ones peeking out to the right, and its details beside the stack.
 * The d-pad moves through the stack, A starts the game, X opens the options.
 */
@Composable
private fun GameCards(
    vm: AppViewModel, games: List<GameEntry>, ratio: String, uniform: Boolean, fi: Int, onFi: (Int) -> Unit,
    reqs: HashMap<Int, FocusRequester>, rowState: androidx.compose.foundation.lazy.LazyListState, onSelect: (Int) -> Unit,
) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val compact = LocalCompact.current
    val at = fi.coerceIn(0, games.lastIndex)
    val g = games.getOrNull(at) ?: return
    val m = d.meta[g.id]
    val side = sidePad()
    val info = listOfNotNull(
        if (g.discs > 1) g.discs.toString() + " discs" else null,
        vm.emulatorFor(g)?.name,
        m?.lastPlayed?.takeIf { it > 0 }?.let { "played " + agoText(it) },
    ).joinToString("  ·  ")
    val meta = listOfNotNull(
        m?.released?.let { "Release date" to it }, m?.genre?.let { "Genre" to it },
        m?.developer?.let { "Developer" to it }, m?.publisher?.let { "Publisher" to it },
    )
    val summary = m?.summary
    val deckReq = reqs.getOrPut(-1) { FocusRequester() }
    LaunchedEffect(Unit) { delay(120); runCatching { deckReq.requestFocus() } }

    // a swipe sideways moves to the next or the previous game
    val swipe = Modifier.pointerInput(at, games.size) {
        var dx = 0f
        detectHorizontalDragGestures(
            onDragStart = { dx = 0f },
            onDragEnd = {
                // the cards wrap around: past the last one comes the first
                if (dx < -80f && games.size > 1) onSelect(if (at < games.lastIndex) at + 1 else 0)
                else if (dx > 80f && games.size > 1) onSelect(if (at > 0) at - 1 else games.lastIndex)
            },
            onHorizontalDrag = { _, amount -> dx += amount },
        )
    }

    @Composable
    fun Deck(cardH: Dp, off: Dp, modifier: Modifier) {
        val peek = 3
        val cardW = cardH * ratioValue(ratio)
        Box(modifier.width(cardW + off * peek).height(cardH).then(swipe)) {
            // the cards behind, farthest first, each a little smaller and fainter
            // the stack is a loop: the next games come first, and the farthest card is the game just left
            val behind = minOf(peek, games.size - 1)
            for (k in behind downTo 1) {
                val idx = if (k == behind) (at - 1 + games.size) % games.size else (at + k) % games.size
                val x = games[idx]
                val h = cardH * (1f - 0.07f * k)
                Box(Modifier.align(Alignment.CenterStart).offset(x = off * k).alpha(1f - 0.2f * k).clickable { onSelect(idx) }) {
                    CoverArt(remember(x.id, d.meta[x.id]?.cover) { vm.coverOf(x) }, x.title, ratio, Modifier.height(h), uniform = uniform, radius = 14.dp)
                }
            }
            FocusBox(
                { vm.openGame(g) },
                Modifier.align(Alignment.CenterStart).focusRequester(deckReq).height(cardH).tourTarget(vm, "game")
                    .onPreviewKeyEvent { e ->
                        val left = e.key == Key.DirectionLeft
                        val right = e.key == Key.DirectionRight
                        if (!left && !right) return@onPreviewKeyEvent false
                        if (e.type == KeyEventType.KeyDown) {
                            if (games.size > 1) {
                                if (right) onFi(if (at < games.lastIndex) at + 1 else 0)
                                if (left) onFi(if (at > 0) at - 1 else games.lastIndex)
                                // the deck is one focus target, so the move sound is played here
                                app.hearth.home.Sounds.step(true)
                            } else app.hearth.home.Sounds.step(false)
                        }
                        true
                    },
                plain = true, onLongClick = { vm.dialog = Dlg.GameMenu(g) },
            ) {
                CoverArt(
                    remember(g.id, m?.cover) { vm.coverOf(g) }, g.title, ratio,
                    Modifier.height(cardH).fireFocus(LocalItemFocused.current, FireFocusKind.Grow, 14.dp, p.fire, LocalAnim.current), uniform = uniform, radius = 14.dp,
                )
            }
        }
    }

    val emuName = vm.emulatorFor(g)?.name
    val details = listOfNotNull(
        emuName?.let { "Emulator" to it },
        regionOf(g.path)?.let { "Region" to it },
        // a PC game from GameNative points at a placeholder file, so its name and size mean nothing
        fileInfo(g.path)?.takeIf { !isPcGame(vm, g) }?.let { "File" to it },
        if (g.discs > 1) "Discs" to g.discs.toString() else null,
    )
    val fav = m?.favorite == true

    if (compact) {
      BoxWithConstraints(Modifier.fillMaxSize()) {
        // a wide cover shape (16:9) gets a lower deck so it fits the width
        // on a phone the deck takes the room there is and Play sits at the bottom, near the thumb; the room for the words is a fixed amount,
        // so the deck keeps its size from game to game. A short screen keeps the smaller deck and scrolls
        val tall = upright() && maxHeight >= 620.dp
        val phoneH = minOf(if (tall) maxHeight - 390.dp else 250.dp, (maxWidth - side * 2 - 66.dp) / ratioValue(ratio)).coerceAtLeast(110.dp)
        Column((if (tall) Modifier.fillMaxSize() else Modifier.fillMaxSize().verticalScroll(rememberScrollState())).padding(horizontal = side, vertical = 8.dp)) {
            if (tall) Spacer(Modifier.weight(1f))
            Deck(phoneH, 22.dp, Modifier.align(Alignment.CenterHorizontally))
            Spacer(if (tall) Modifier.weight(1f) else Modifier.height(14.dp))
            SubLabel((at + 1).toString() + " / " + games.size, size = 13, maxLines = 1)
            Label(g.title, size = 22, weight = FontWeight.SemiBold, maxLines = 2)
            if (info.isNotEmpty()) SubLabel(info, Modifier.padding(top = 2.dp), 13, 2)
            // an info grid, two columns
            val grid2 = meta.take(4).chunked(2)
            grid2.forEach { rowItems ->
                Row(Modifier.padding(top = 8.dp)) {
                    rowItems.forEach { (k, v) ->
                        Column(Modifier.weight(1f)) { Label(k, size = 12, color = LocalPal.current.sub); Label(v, size = 15, maxLines = 1) }
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (!summary.isNullOrBlank()) {
                Label(summary, Modifier.padding(top = 12.dp), 15, LocalPal.current.text.copy(alpha = 0.85f), maxLines = 3)
                Label("More", Modifier.clip(RoundedCornerShape(50)).clickable { vm.dialog = Dlg.Info(g.title, summary) }.padding(vertical = 4.dp), 14, LocalPal.current.accent, FontWeight.SemiBold)
            }
            // Play exists only here: a phone held upright has no controller
            Row(Modifier.padding(top = 14.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                HButton({ vm.play(g) }, Modifier.weight(1f), label = "Play", kind = BtnKind.Page, size = 48.dp)
                HButton({ vm.toggleFavorite(g) }, icon = Icons.star, iconFilled = fav, iconColor = if (fav) favColor() else null, size = 48.dp)
                HButton({ vm.dialog = Dlg.GameMenu(g) }, icon = Icons.more, size = 48.dp)
            }
        }
      }
    } else {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // the cover stack takes at most about 45% of the width, so a 16:9 cover shrinks instead of pushing the details out
            val cardH = minOf((maxHeight - 32.dp).coerceIn(170.dp, 340.dp), (maxWidth * 0.45f - 66.dp) / ratioValue(ratio)).coerceAtLeast(110.dp)
            val small = cardH < 250.dp
            Row(
                Modifier.fillMaxSize().padding(horizontal = side, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Deck(cardH, if (small) 22.dp else 30.dp, Modifier)
                Column(Modifier.weight(1f).height(cardH)) {
                    SubLabel((at + 1).toString() + " / " + games.size, size = 14, maxLines = 1)
                    Label(g.title, size = if (small) 24 else 30, weight = FontWeight.SemiBold, maxLines = 2)
                    if (info.isNotEmpty()) SubLabel(info, Modifier.padding(top = 2.dp), 14, 1)
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(if (small) 6.dp else 12.dp))
                        MetaColumns(meta, if (small) 15 else 16)
                    }
                    if (!summary.isNullOrBlank()) {
                        Label(summary, Modifier.padding(top = if (small) 6.dp else 10.dp), 15, LocalPal.current.text.copy(alpha = 0.85f), maxLines = 4)
                        Label("More", Modifier.clip(RoundedCornerShape(50)).clickable { vm.dialog = Dlg.Info(g.title, summary) }.padding(vertical = 2.dp), 14, LocalPal.current.accent, FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    if (details.isNotEmpty()) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                        Spacer(Modifier.height(8.dp))
                        MetaColumns(details, 15)
                    }
                }
            }
        }
    }
}

/** The region from the file name, for example "(USA)" or "(Europe)". Null when the name has none. */
private fun regionOf(path: String): String? {
    if (path.startsWith("manual:")) return null
    val name = File(path).nameWithoutExtension
    val known = listOf("USA", "Europe", "Japan", "World", "Korea", "China", "Australia", "Brazil", "France", "Germany", "Spain", "Italy", "Asia", "Canada")
    val found = Regex("\\(([^)]*)\\)").findAll(name).flatMap { it.groupValues[1].split(',').map { x -> x.trim() } }.filter { it in known }.toList()
    return found.firstOrNull()?.let { if (found.size > 1) found.take(2).joinToString(", ") else it }
}

/** A game of the PC platform. Its file is only a placeholder for GameNative or another PC launcher. */
internal fun isPcGame(vm: AppViewModel, g: GameEntry): Boolean = (vm.systemCfg(g.systemId)?.catalogId ?: g.systemId) == "pc"

/** "SFC · 4 MB": the file type and its size. Null for entries that are not a single file. */
private fun fileInfo(path: String): String? {
    if (path.startsWith("manual:")) return null
    val f = File(path)
    if (!f.isFile) return null
    val mb = f.length() / (1024.0 * 1024.0)
    val size = if (mb >= 1024) String.format("%.1f GB", mb / 1024) else if (mb >= 10) String.format("%.0f MB", mb) else String.format("%.1f MB", mb)
    return f.extension.uppercase() + "  ·  " + size
}

// ======================= Apps =======================

@Composable
fun AppsScreen(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    val grid = d.settings.appsGrid
    var focusedApp by remember { mutableStateOf<AppInfo?>(null) }

    PadEffect(vm) {
        when (it) {
            Pad.Y -> vm.open(Screen.Search)
            Pad.X -> focusedApp?.let { vm.dialog = Dlg.AppMenu(it) }
            Pad.START -> openMenu(vm, if (grid) Icons.apps else Icons.list, { vm.set { x -> x.copy(appsGrid = !x.appsGrid) } })
            else -> {}
        }
    }

    Frame(
        "Apps", listOf("A" to "Open", "X" to "Options", "B" to "Back", "Start" to "Menu"),
        hasTrailing = false,
        status = true,
        onSearch = { vm.open(Screen.Search) },
        bar = {
            MainBar(
                vm, listOf("A" to "Open", "X" to "Options", "B" to "Back", "Start" to "Menu"), emptySet(),
                if (grid) Icons.apps else Icons.list, { vm.set { x -> x.copy(appsGrid = !x.appsGrid) } }, showApps = false,
            )
        },
    ) {
        if (grid) {
            LazyVerticalGrid(
                GridCells.Adaptive(96.dp), Modifier.fillMaxSize().fireBarFade(),
                contentPadding = PaddingValues(horizontal = sidePad(), vertical = FireSpec.EDGE),
                horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
            ) {
                itemsIndexed(vm.apps, key = { _, a -> a.pkg }) { i, a ->
                    FocusBox({ vm.openApp(a.pkg) }, (if (i == 0) Modifier.focusRequester(fr) else Modifier).fillMaxWidth(), plain = true, onFocus = { focusedApp = a }, onLongClick = { vm.dialog = Dlg.AppMenu(a) }) {
                        HearthAppTile(a.label, p.fire, LocalItemFocused.current, Modifier.fillMaxWidth(), LocalAnim.current) { AppIcon(a.pkg, 52.dp) }
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().firePanel(), contentPadding = PaddingValues(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(vm.apps, key = { _, a -> a.pkg }) { i, a ->
                    FocusBox({ vm.openApp(a.pkg) }, (if (i == 0) Modifier.focusRequester(fr) else Modifier).fillMaxWidth(), onFocus = { focusedApp = a }, onLongClick = { vm.dialog = Dlg.AppMenu(a) }) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(a.pkg, 32.dp)
                            Spacer(Modifier.width(12.dp))
                            Label(a.label, Modifier.weight(1f).fireLongName(LocalItemFocused.current, LocalAnim.current), 18)
                            SubLabel(a.pkg, maxLines = 1, size = 12)
                        }
                    }
                }
            }
        }
    }
}

// ======================= Search =======================

@Composable
fun SearchScreen(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val results = remember(vm.query, d) { vm.search(vm.query) }
    val fr = rememberAutoFocus()
    var shift by remember { mutableStateOf(false) }
    // a full QWERTY: letters, digits and every symbol key, each with its shifted partner
    val plain = listOf("1234567890", "qwertyuiop", "asdfghjkl;", "zxcvbnm,./", "-=[]\\'`")
    val shifted = listOf("!@#$%^&*()", "QWERTYUIOP", "ASDFGHJKL:", "ZXCVBNM<>?", "_+{}|\"~")
    val keyRows = if (shift) shifted else plain
    // the keys sound like Ember's, quieter than anything else that is pressed
    fun key(s: FireSound, act: () -> Unit) { app.hearth.home.Sounds.play(s); act() }
    fun type(c: Char) = key(FireSound.Key) { vm.query += c; shift = false }
    fun delete() = key(FireSound.KeyDelete) { vm.query = vm.query.dropLast(1) }
    fun clear() = key(FireSound.KeyDelete) { vm.query = "" }
    fun turnShift() = key(FireSound.Key) { shift = !shift }

    // Which keyboard. Without a controller a narrow screen uses Android's. Held upright a finger always gets it, also with a controller
    // connected or built in: when it opened the search, or when it touches the field. Opened with a button, Hearth's own keys stand
    // there, because Android's can't be used with a controller.
    var finger by remember { mutableStateOf(vm.byTouch) }
    val touchSearch = (LocalCompact.current && !LocalController.current) || (upright() && finger)

    // the search starts empty every time
    DisposableEffect(Unit) { onDispose { vm.query = "" } }
    PadEffect(vm) {
        // Android's keyboard has these keys itself, and no hint names them then
        if (!touchSearch) when (it) {
            Pad.X -> delete()
            Pad.Y -> { if (vm.query.isNotEmpty()) key(FireSound.KeySpace) { vm.query += " " } }
            Pad.L1 -> turnShift()
            Pad.SELECT -> clear()
            else -> {}
        }
    }

    val screen = LocalScreenSize.current
    val pad = sidePad()
    // a screen held upright puts the results under the keys, a sideways one beside them
    val below = upright() && !touchSearch
    // keys: 38 units from 800 units wide, else 30 with tighter gaps (the Retroid Classic and 4:3 handhelds)
    val bigKeys = screen.width >= 800.dp
    val keyDp = if (bigKeys) 38.dp else 30.dp
    val keyGap = if (bigKeys) 4.dp else 2.dp
    val keysW = keyDp * 10 + keyGap * 9
    val resultsW = if (touchSearch || below) screen.width - pad * 2 else screen.width - pad * 2 - keysW - 24.dp
    val field = remember { FocusRequester() }
    // there is only something to play while results are on the screen
    val found = vm.query.isNotBlank() && results.isNotEmpty()
    val results2 = @Composable { mod: Modifier ->
        if (vm.query.isBlank()) {
            EmptyState("Search every platform", if (touchSearch) "Type a title above." else if (below) "Pick letters above. Results show up here." else "Pick letters on the left. Results show up here.")
        } else if (results.isEmpty()) {
            EmptyState("Nothing found", "No game title contains \"" + vm.query + "\".")
        } else {
            val order = d.systems.map { it.id }
            val groups = results.groupBy { it.systemId }.toList().sortedBy { order.indexOf(it.first).let { i -> if (i < 0) 999 else i } }
            Column(mod.fireGlass(p.fire, RoundedCornerShape(FireSpec.TILE_RADIUS)).clip(RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(horizontal = 10.dp)) {
                BasicText(counted(results.size, "game").uppercase(), Modifier.padding(start = 14.dp, top = 14.dp, bottom = 4.dp), style = fireCaps(p.sub), maxLines = 1)
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    groups.forEach { (sid, list) ->
                        val name = d.systems.find { it.id == sid }?.name ?: sid
                        itemsIndexed(list, key = { _, g -> g.id }) { _, g ->
                            FocusBox({ vm.openGame(g) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), onLongClick = { vm.dialog = Dlg.GameMenu(g) }, contentAlignment = Alignment.CenterStart) {
                                val q = LocalPal.current
                                Row(Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (resultsW >= 220.dp) CoverArt(remember(d.meta[g.id]?.cover) { vm.coverOf(g) }, g.title, d.systems.find { it.id == g.systemId }?.artRatio ?: "3:4", Modifier.height(46.dp), radius = 8.dp)
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        BasicText(g.title, Modifier.fireLongName(LocalItemFocused.current, LocalAnim.current), style = fireText(FireType.ROW, q.text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        BasicText(name, style = fireText(FireType.SMALL, q.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Frame(
        "Search", if (touchSearch) listOfNotNull(if (found) "A" to "Play" else null, "B" to "Back") else buildList {
            // Delete, Space and Clear only do something once there is text
            val typed = vm.query.isNotEmpty()
            add("A" to (if (found) "Type or play" else "Type"))
            if (typed) { add("X" to "Delete"); add("Y" to "Space") }
            add("B" to "Back"); add("L1" to "Shift")
            if (typed) add("Select" to "Clear")
        },
        // the field stands in the title's place; with the phone's own keyboard it is a real text field, right below
        headerCenter = if (touchSearch) null else ({ FireField(vm.query, "Type a title", p.fire, false, Modifier.fillMaxWidth().fingerOnly(if (upright()) ({ finger = true }) else null), height = 42.dp) }),
        quickMenu = false,
    ) {
        if (touchSearch) {
            // on a phone the system keyboard is the better tool
            LaunchedEffect(Unit) { delay(150); runCatching { field.requestFocus() } }
            Column(Modifier.fillMaxSize().padding(horizontal = pad)) {
                Box(Modifier.fillMaxWidth().fireGlass(p.fire, RoundedCornerShape(50)).padding(horizontal = 20.dp, vertical = 13.dp)) {
                    if (vm.query.isEmpty()) Label("Type a title", size = 18, color = LocalPal.current.sub)
                    // the cursor stands after what was already typed with Hearth's own keys
                    fun atEnd(t: String) = androidx.compose.ui.text.input.TextFieldValue(t, androidx.compose.ui.text.TextRange(t.length))
                    var typed by remember { mutableStateOf(atEnd(vm.query)) }
                    androidx.compose.foundation.text.BasicTextField(
                        value = if (typed.text == vm.query) typed else atEnd(vm.query), onValueChange = { typed = it; vm.query = it.text },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = p.text, fontSize = 18.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(p.accent),
                        modifier = Modifier.fillMaxWidth().focusRequester(field),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) { results2(Modifier.fillMaxSize()) }
            }
        } else {
            val keyboard = @Composable {
                Column(Modifier.width(keysW)) {
                    // the kit's keys: five rows and a row of wide ones fit even on a short landscape screen
                    keyRows.forEachIndexed { r, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(keyGap), modifier = Modifier.padding(bottom = keyGap)) {
                            row.forEachIndexed { c, ch ->
                                FocusBox({ type(ch) }, if (r == 0 && c == 0) Modifier.focusRequester(fr) else Modifier, plain = true) {
                                    FireKey(ch.toString(), p.fire, LocalItemFocused.current, size = keyDp, animate = LocalAnim.current)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                        val wide = keysW - keyGap * 3
                        @Composable
                        fun Wide(label: String, part: Float, lit: Boolean = false, onClick: () -> Unit) = FocusBox(onClick, plain = true) {
                            FireKey(label, p.fire, LocalItemFocused.current, size = 40.dp, width = wide * part, lit = lit, animate = LocalAnim.current)
                        }
                        Wide("Shift", 0.2f, shift) { turnShift() }
                        Wide("Space", 0.42f) { key(FireSound.KeySpace) { vm.query += " " } }
                        Wide("Delete", 0.2f) { delete() }
                        Wide("Clear", 0.18f) { clear() }
                    }
                }
            }
            if (below) {
                Column(Modifier.fillMaxSize().padding(horizontal = pad), horizontalAlignment = Alignment.CenterHorizontally) {
                    keyboard()
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.weight(1f).fillMaxWidth()) { results2(Modifier.fillMaxSize()) }
                }
            } else {
                Row(Modifier.fillMaxSize().padding(start = pad, end = pad, top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    keyboard()
                    Box(Modifier.weight(1f).fillMaxHeight()) { results2(Modifier.fillMaxSize()) }
                }
            }
        }
    }
}

// ======================= Platform settings =======================

@Composable
fun SystemEditScreen(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val sys = vm.systemCfg(id)
    val fr = rememberAutoFocus()
    if (sys == null) { EmptyState("Platform removed", "Go back."); return }
    val emu = Catalog.all(d).find { it.id == sys.emulatorId }
    val games = d.games[id].orEmpty()
    val folderOk = sys.folder.isNotBlank() && File(sys.folder).let { it.isDirectory && it.canRead() }
    val ratios = app.hearth.home.COVER_SHAPES
    val hiddenN = vm.gamesOf(id, true).size

    Frame(
        sys.name, listOf("A" to "Select", "B" to "Back"),
        trailing = {
            if (id != "android") CButton("Sync · " + games.size, { vm.syncSystem(id) }, page = true)
        },
    ) {
        LazyColumn(Modifier.fillMaxSize().firePanel(), contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            item { SectionTitle("Setup") }
            if (id == "android") item {
                SettingRow("Add apps", "Choose installed apps to show as games here", games.size.toString(), Modifier.focusRequester(fr)) { vm.dialog = Dlg.AddApps }
            }
            if (id != "android") item {
                SettingRow(
                    if (id == "pc") "GameNative export folder" else "ROM folder",
                    sys.folder.ifBlank { "Not set" } + if (id == "pc") "\nUse GameNative's frontend export, then pick the folder it writes to. If each store has its own folder, pick their common parent." else "",
                    modifier = Modifier.focusRequester(fr),
                ) {
                    vm.pickFolder?.invoke { path ->
                        vm.updateSystem(id) { it.copy(folder = path) }
                        vm.syncSystem(id)
                    }
                }
            }
            if (id != "android") item { SettingRow("Emulator", emu?.let { if (vm.isInstalled(it)) "Installed" else "Not installed" }, emu?.name ?: "None") { vm.dialog = Dlg.Emulator(id, null) } }
            if (id != "android") item {
                val vl = vm.variantsForSystem(id)
                val cur = vl.find { it.id == sys.launchVariant } ?: vl.first()
                SettingRow("Launch method", if (sys.customLaunch != null) "A custom command overrides this" else "If games only open the emulator, try another one", cur.label) { vm.dialog = Dlg.LaunchMethod(null, id) }
            }
            if (id != "android") item { SettingRow("Custom launch command", if (sys.customLaunch != null) "In use for this platform" else "Advanced. Built in for this emulator", "Edit") { vm.open(Screen.LaunchEdit(id)) } }

            item { SectionTitle("Library") }
            if (id != "android") item { ToggleRow("Combine multi disc games", "One entry for games with an .m3u playlist", sys.multiDisc) { v -> vm.updateSystem(id) { it.copy(multiDisc = v) } } }
            item { SettingRow("Hidden games", if (hiddenN == 0) "None" else "$hiddenN hidden", "Show") { vm.open(Screen.Games(id, true)) } }

            item { SectionTitle("Artwork") }
            item { DropRow(vm, "Box art shape", "Used for covers on this platform", ratios, ratios.indexOf(sys.artRatio).coerceAtLeast(0)) { i -> vm.updateSystem(id) { it.copy(artRatio = ratios[i]) } } }
            item { SettingRow("Get missing artwork", "Asks " + vm.currentScraper().name + " first" + if (d.settings.scraperFallback) ", then the other sources" else "", "Start") { vm.getMissingArt(id) } }
            item { SettingRow("Get missing details", "From TheGamesDB, IGDB and ScreenScraper", "Start") { vm.getMissingDetails(id) } }
            item { SettingRow("Get again", "Artwork you chose yourself stays", "Artwork & details \u203A") { vm.askAgain(sys.name) { what -> vm.getAgain(id, what) } } }
            if (id != "android") item { SettingRow("Scan report", "Shows what the scan sees in this folder, for when games are missing") { vm.showScanReport(id) } }

            if (id != "android") item { SectionTitle("Status") }
            if (id != "android") item {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CheckLine("Emulator installed", emu != null && vm.isInstalled(emu), emu?.name ?: "Choose an emulator")
                    CheckLine("Folder can be read", folderOk, if (folderOk) sys.folder else "Check the folder and the All files access permission")
                    CheckLine("Games found", games.isNotEmpty(), counted(games.size, "game"))
                    if (emu != null) {
                        val how = when (emu.kind) {
                            LaunchKind.DIRECT -> if (emu.verified) "Starts the game directly" else "Starts the game directly. Not verified on a device yet"
                            LaunchKind.SHORTCUT -> "Uses home screen shortcuts. Hearth must be the home app"
                            LaunchKind.LEARNED -> "Uses shortcuts, or one you teach it per game"
                            LaunchKind.OPEN_ONLY -> "Only opens the app"
                        }
                        CheckLine("Launch method", emu.verified, how)
                        if (emu.note.isNotBlank()) SubLabel(emu.note, maxLines = 4)
                    }
                    if (emu?.id == "retroarch") SubLabel("Hearth cannot see RetroArch's cores. If a game does not start, install the core inside RetroArch.", maxLines = 3)
                }
            }

            item { SectionTitle("Danger zone") }
            item {
                SettingRow("Remove platform", "Games stay on your device. Only Hearth forgets them") {
                    vm.dialog = Dlg.Confirm("Remove " + sys.name + "?", "Hearth forgets this platform, its covers and favorites. Your files are not touched.") { app.hearth.home.Sounds.play(FireSound.Back); vm.removeSystem(id) }
                }
            }
        }
    }
}

@Composable
private fun CheckLine(title: String, ok: Boolean, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        FireEmberDot(ok, LocalPal.current.fire)
        Column {
            Label(title, size = 16, weight = FontWeight.SemiBold)
            SubLabel(detail, size = 13, maxLines = 2)
        }
    }
}

// ======================= Launch command editor =======================

@Composable
fun LaunchEditScreen(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val sys = vm.systemCfg(id) ?: return
    val emu = Catalog.all(d).find { it.id == sys.emulatorId }
    val base: LaunchSpec = sys.customLaunch ?: emu?.spec ?: LaunchSpec()
    var mode by remember { mutableStateOf(0) }
    val fr = rememberAutoFocus()

    fun save(spec: LaunchSpec) = vm.updateSystem(id) { it.copy(customLaunch = spec) }

    Frame("Launch command · " + sys.name, listOf("A" to "Edit", "B" to "Back")) {
        LazyColumn(Modifier.fillMaxSize().firePanel(), contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            item {
                Segmented(listOf("Form", "Command line"), mode, { mode = it }, Modifier.padding(vertical = 6.dp), focus = fr)
            }
            item {
                SubLabel(
                    "Hearth turns this into an Android intent and starts it. It is never run as a shell command, so only the options listed here are understood.",
                    Modifier.padding(horizontal = 14.dp, vertical = 4.dp), 14, 3,
                )
            }
            if (mode == 1) {
                item { SectionTitle("Command") }
                item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).fireGlass(LocalPal.current.fire, RoundedCornerShape(FireSpec.ROW_RADIUS)).padding(14.dp)) {
                        Label(LaunchEngine.specToCommand(base), size = 14, maxLines = 8)
                    }
                }
                item {
                    SettingRow("Edit command", "For example: am start -n pkg/.Activity -e ROM {file.path}", "Edit") {
                        vm.dialog = Dlg.Text("Launch command", LaunchEngine.specToCommand(base)) { text ->
                            val spec = LaunchEngine.parseCommand(text)
                            if (spec == null) vm.fail("No package found. Use -n package/activity or -p package.") else save(spec)
                        }
                    }
                }
            } else {
                item { SectionTitle("Target") }
                item { SettingRow("Package", "Use {pkg} for the emulator chosen above", base.packageName) { vm.dialog = Dlg.Text("Package", base.packageName) { v -> save(base.copy(packageName = v.trim().ifBlank { "{pkg}" })) } } }
                item { SettingRow("Activity", "Starts with a dot to add the package name", base.activity ?: "Not set") { vm.dialog = Dlg.Text("Activity", base.activity ?: "") { v -> save(base.copy(activity = v.trim().ifBlank { null })) } } }
                item { SettingRow("Action", null, base.action ?: "Not set") { vm.dialog = Dlg.Text("Action", base.action ?: "") { v -> save(base.copy(action = v.trim().ifBlank { null })) } } }
                item { SettingRow("Data", "For example {file.uri}", base.data ?: "Not set") { vm.dialog = Dlg.Text("Data", base.data ?: "") { v -> save(base.copy(data = v.trim().ifBlank { null })) } } }
                item { SettingRow("MIME type", null, base.mime ?: "Not set") { vm.dialog = Dlg.Text("MIME type", base.mime ?: "") { v -> save(base.copy(mime = v.trim().ifBlank { null })) } } }
                item { SectionTitle("Extras") }
                itemsIndexed(base.extras) { i, e ->
                    SettingRow(e.key, "Type: " + e.type, e.value.take(26)) {
                        vm.dialog = Dlg.Confirm("Remove extra \"" + e.key + "\"?", "It will no longer be sent to the emulator.") { app.hearth.home.Sounds.play(FireSound.Back); save(base.copy(extras = base.extras.filterIndexed { n, _ -> n != i })) }
                    }
                }
                item {
                    SettingRow("Add extra", "Key and value, as text") {
                        vm.dialog = Dlg.Text("Extra as key=value", "") { v ->
                            val k = v.substringBefore('=').trim()
                            if (k.isNotBlank() && v.contains('=')) save(base.copy(extras = base.extras + app.hearth.home.Extra(k, v.substringAfter('=').trim())))
                            else vm.fail("Write it as key=value")
                        }
                    }
                }
            }
            item { SectionTitle("Placeholders") }
            item {
                SubLabel(
                    "{file.path} {file.uri} {file.name} {file.stem} {rom.dir} {core} {disc.m3u} {pkg} {game.id} {game.source} {game.extra} {game.title}",
                    Modifier.padding(horizontal = 14.dp), 13, 4,
                )
            }
            item { SectionTitle("Reset") }
            item {
                SettingRow("Use the built in command again", if (sys.customLaunch == null) "Already in use" else "Removes your custom command") {
                    vm.updateSystem(id) { it.copy(customLaunch = null) }
                    vm.say("Back to the built in command")
                }
            }
        }
    }
}

// ======================= First run =======================

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FirstRunScreen(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    // the steps in order. Hearth always has something to bring over, so "Extras" is never empty
    val steps = SETUP_STEPS
    val step = d.settings.firstRunStep.coerceIn(0, steps.lastIndex)
    val setStep = { n: Int -> vm.firstRunStep = n.coerceIn(0, steps.lastIndex) }
    val next = { setStep(step + 1) }
    // B (controller or system back) goes one step back through AppViewModel.back()
    var access by remember { mutableStateOf(vm.hasStorageAccess()) }
    val fr = rememberAutoFocus(step)
    LaunchedEffect(step) { while (steps[step] == "Games") { access = vm.hasStorageAccess(); delay(800) } }
    val compactScreen = LocalCompact.current
    val pal = LocalPal.current
    // opened from Settings, the first step leads back there
    val goesBack = step > 0 || vm.stack.size > 1
    // the buttons under a step: Back first, then the step's own. The focus stays where each step puts it
    val buttons = @Composable { own: @Composable androidx.compose.foundation.layout.FlowRowScope.() -> Unit ->
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (goesBack) CButton("Back", { vm.setupBack() })
            own()
        }
    }
    Column(Modifier.fillMaxSize().padding(LocalCameraSides.current)) {
      CameraStrip()
      Row(Modifier.weight(1f).fillMaxWidth()) {
        // the arch on the left: its flame grows with every step that is done
        if (!compactScreen) SetupSide(steps, step)
        Column(Modifier.weight(1f).fillMaxHeight().padding(start = if (compactScreen) 24.dp else 40.dp, end = if (compactScreen) 24.dp else 40.dp, top = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.Center) {
            BasicText(fireSetupCount(step, steps.size), style = fireCaps(pal.accent), maxLines = 1)
            Spacer(Modifier.height(8.dp))
            when (steps[step]) {
                "Welcome" -> {
                    if (compactScreen) Mark(64.dp)
                    Label("Hearth", size = 40, weight = FontWeight.SemiBold)
                    SubLabel("Your retro games, gathered in one warm place. Hearth starts your emulators, keeps your library tidy and gets artwork. Everything stays on your device.", Modifier.padding(vertical = 10.dp), 16, 4)
                    // without a controller there is no button to learn
                    if (LocalController.current) {
                        val known = d.settings.confirmLetter.isNotBlank()
                        val nextFr = remember { FocusRequester() }
                        androidx.compose.runtime.DisposableEffect(Unit) { vm.focusOnceChosen = nextFr; onDispose { if (vm.focusOnceChosen === nextFr) vm.focusOnceChosen = null } }
                        // the focus starts on it until it is learned, then on Next
                        SetupCards(
                            listOf(SetupCard("Confirm button", if (known) LocalLetters.current.confirms + " confirms. Press here to change it" else "Press here, then press the button you use to confirm") { vm.askConfirmButton() }),
                            if (known) null else fr, 0,
                        )
                        buttons { CButton("Next", { next() }, Modifier.focusRequester(nextFr).then(if (known) Modifier.focusRequester(fr) else Modifier), page = true) }
                    } else buttons { CButton("Next", { next() }, Modifier.focusRequester(fr), page = true) }
                }
                "Games" -> {
                    Label("Where are your games?", size = 28, weight = FontWeight.SemiBold, maxLines = 2)
                    SubLabel("Allow file access first, then choose the folder with one folder per platform, for example Roms/snes.", Modifier.padding(vertical = 10.dp), 16, 4)
                    val root = d.settings.romRoot
                    val rootDone = root.isNotBlank() && root != vm.missingRoms
                    // a Hearth folder from an earlier install or an earlier try is offered, so it is not created twice
                    val there = remember(root, d.settings.suiteFolder, access) { app.hearth.home.Suite.find() }
                    val found = there.filter { it.dir.path != d.settings.suiteFolder }
                    // chosen between two: the card says which, and the focus goes on to Next. After "Not now" it keeps asking
                    val kept = there.find { d.settings.suiteChosen && it.dir.path == d.settings.suiteFolder }
                    val nextFr = remember { FocusRequester() }
                    androidx.compose.runtime.DisposableEffect(Unit) { vm.focusOnceChosen = nextFr; onDispose { if (vm.focusOnceChosen === nextFr) vm.focusOnceChosen = null } }
                    val backups = remember(access, d.settings.suiteFolder) { if (access) (there.map { it.dir } + null).flatMap { app.hearth.home.Backup.list(it) }.distinctBy { it.name }.sortedByDescending { it.name }.take(3) else emptyList() }
                    val cards = buildList {
                        add(SetupCard("File access", if (access) "Allowed. Nothing is uploaded" else "Hearth reads your games. Nothing is uploaded", FireSetupTask(access, next = !access)) { vm.requestStorageAccess() })
                        add(
                            SetupCard(
                                "Games folder",
                                if (rootDone) root + "  ·  " + (if (d.systems.isEmpty()) "no games yet" else app.hearth.home.counted(d.systems.size, "platform")) else if (root.isNotBlank()) "The one from your backup is not on this device. Choose it" else "Choose the folder with your games",
                                FireSetupTask(rootDone, next = access && !rootDone),
                            ) { vm.pickFolder?.invoke { path -> vm.useRoms(path) } },
                        )
                        // two of them: Hearth asks which one to keep, it never chooses by itself
                        if (there.size > 1 && kept != null) add(SetupCard("Hearth folder chosen", "On " + kept.at + ". Press to change") { vm.dialog = Dlg.TwoFolders })
                        else if (there.size > 1) add(SetupCard("Two Hearth folders found", "Choose which one to keep") { vm.dialog = Dlg.TwoFolders })
                        else found.forEach { pl -> add(SetupCard("Use the Hearth folder", "The one on " + pl.at + ". Only what is missing is added") { vm.useSuite(pl.dir) }) }
                        if (there.isEmpty()) add(SetupCard("Create a Hearth folder", "No games yet? One empty folder for every platform", quiet = true) { vm.dialog = Dlg.CreateFolder })
                        if (backups.isNotEmpty()) add(SetupCard("Restore a backup", "Found: " + app.hearth.home.Backup.day(backups.first()), quiet = true) {
                            fun ask(f: java.io.File) {
                                vm.dialog = Dlg.Confirm("Restore this backup?", "Your current platforms, favorites and settings are replaced. The folder of your games stays, and the setup goes on.", danger = true) { vm.restore(f) }
                            }
                            if (backups.size == 1) ask(backups[0])
                            else vm.dialog = Dlg.Pick("Restore a backup", backups.map { app.hearth.home.Backup.day(it) }, 0, subs = backups.map { it.name.removeSuffix(".json").takeLast(6).let { t -> "Saved at " + t.take(2) + ":" + t.drop(2).take(2) } }) { ask(backups[it]) }
                        })
                    }
                    val done = access && rootDone
                    // the focus is on what comes next, also when that changes while the step is open
                    val first = remember { cards.indexOfFirst { it.task?.next == true } }
                    LaunchedEffect(access, rootDone) { if (step == d.settings.firstRunStep && vm.dialog == null) { delay(80); runCatching { (if (done) nextFr else fr).requestFocus() } } }
                    SetupCards(cards, fr, cards.indexOfFirst { it.task?.next == true }.let { if (it >= 0) it else first.coerceAtLeast(0) })
                    buttons { CButton(fireSetupNext(true, done), { next() }, Modifier.focusRequester(nextFr), page = done) }
                }
                "Artwork" -> {
                    Label("Artwork and details", size = 28, weight = FontWeight.SemiBold, maxLines = 2)
                    SubLabel("Covers come by themselves. With a free key, Hearth finds more and better ones.", Modifier.padding(vertical = 10.dp), 16, 4)
                    val keys = app.hearth.home.ui.keyRows(vm, d.settings, setup = true)
                    val done = keys.any { it.lit }
                    // the other sources stand behind one row until it is pressed
                    var more by remember { mutableStateOf(false) }
                    val moreFr = remember { FocusRequester() }
                    LaunchedEffect(more) { if (more) { delay(60); runCatching { moreFr.requestFocus() } } }
                    val list = rememberScrollState()
                    CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides rememberAir(26.dp)) { Column(Modifier.weight(1f, fill = false).fireGlass(pal.fire, RoundedCornerShape(FireSpec.CARD_RADIUS)).fireListFade(list).verticalScroll(list).padding(6.dp)) {
                        keys.take(1).forEach { r -> SettingRow(r.title, r.sub, r.state, if (!done) Modifier.focusRequester(fr) else Modifier, lit = r.lit) { r.edit() } }
                        if (!more) SettingRow("More sources", "TheGamesDB, IGDB and ScreenScraper", "\u203A") { more = true }
                        else keys.drop(1).forEachIndexed { i, r -> SettingRow(r.title, r.sub, r.state, if (i == 0) Modifier.focusRequester(moreFr) else Modifier, lit = r.lit) { r.edit() } }
                    } }
                    Spacer(Modifier.height(14.dp))
                    buttons { CButton(fireSetupNext(true, done), { next() }, if (done) Modifier.focusRequester(fr) else Modifier, page = done) }
                }
                "Extras" -> {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    var canWrite by remember { mutableStateOf(android.provider.Settings.System.canWrite(ctx)) }
                    LaunchedEffect(step) { while (true) { canWrite = android.provider.Settings.System.canWrite(ctx); delay(800) } }
                    Label("A few extras", size = 28, weight = FontWeight.SemiBold, maxLines = 2)
                    SubLabel("All optional. You find them in Settings too.", Modifier.padding(vertical = 10.dp), 16, 2)
                    val menu = app.hearth.home.BuildConfig.QAM || LocalFakeQam.current
                    val cards = buildList {
                        add(SetupCard("Bring something over", "From ES-DE, Pegasus or a folder of images", FireSetupTask(vm.importedInSetup)) {
                            vm.dialog = Dlg.Pick(
                                "Bring something over", listOf("ES-DE", "Pegasus", "Folder of images"), -1,
                                subs = listOf("Pick the ES-DE folder. Favorites and covers come over", "Pick the folder with metadata.pegasus.txt. Launch commands come over", "Pictures named like the games become covers"),
                            ) { i -> vm.pickFolder?.invoke { vm.importedInSetup = true; vm.importFrom(listOf("esde", "pegasus", "media")[i], it) } }
                        })
                        if (vm.rootAvailable) add(SetupCard("Root access", if (d.settings.rootGranted) "Granted. The Switch button is on" else "Lists your running apps and closes them", FireSetupTask(d.settings.rootGranted)) { if (!d.settings.rootGranted) vm.requestRoot() })
                        if (menu) add(SetupCard("Brightness control", if (canWrite) "Allowed" else "For the slider in the quick menu. Android asks once", FireSetupTask(canWrite)) {
                            runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:" + ctx.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        })
                    }.let { l -> val at = l.indexOfFirst { it.task?.done == false }; l.mapIndexed { i, c -> if (i == at) c.copy(task = FireSetupTask(false, next = true)) else c } }
                    val done = cards.all { it.task?.done == true }
                    // a switch and no task: it does not count for Skip or Next
                    val quick = SetupCard("Quick Access Menu", if (d.settings.qam) "On. Select opens it. Press here to turn it off" else "Off. Press here to turn it on. Select then opens it", FireSetupTask(d.settings.qam)) {
                        app.hearth.home.Sounds.switched(); vm.set { x -> x.copy(qam = !x.qam) }
                    }
                    SetupCards(if (menu) cards + quick else cards, fr, 0)
                    buttons { CButton(fireSetupNext(true, done), { next() }, page = done) }
                }
                "Look" -> {
                    Label("Make it yours", size = 28, weight = FontWeight.SemiBold, maxLines = 2)
                    SubLabel("Pick a theme and an accent. Everything else is in Settings, whenever you want it.", Modifier.padding(vertical = 10.dp), 16, 2)
                    SetupBody {
                        Segmented(THEME_NAMES, d.settings.theme.ordinal, { i -> vm.set { it.copy(theme = app.hearth.home.ThemeMode.values()[i]) } }, focus = fr)
                        Spacer(Modifier.height(14.dp))
                        AccentRow(vm, 6)
                    }
                    Spacer(Modifier.height(16.dp))
                    buttons { CButton("Next", { next() }, page = true) }
                }
                else -> {
                    // the closing summary: what is done, and what is left for Settings. A row jumps back to its step.
                    val keyed = app.hearth.home.ui.keyRows(vm, d.settings).any { it.state == "Set" }
                    val gamesDone = d.settings.romRoot.isNotBlank() && d.settings.romRoot != vm.missingRoms && d.systems.isNotEmpty()
                    Label("The fire is lit.", size = 28, weight = FontWeight.SemiBold)
                    SubLabel("Anything marked Later is in Settings whenever you want it.", Modifier.padding(vertical = 10.dp), 16, 2)
                    SetupBody {
                        val files = vm.hasStorageAccess()
                        SettingRow("Games", if (!files) "File access is missing. Settings, System" else if (gamesDone) "Games folder found, " + app.hearth.home.counted(d.systems.size, "platform") else "No games found yet. Settings, Library", if (gamesDone && files) "Done" else "Later") { setStep(steps.indexOf("Games")) }
                        SettingRow("Artwork", if (keyed) "Libretro and your own keys" else "Libretro only. Add SteamGridDB in Settings, Artwork", if (keyed) "Done" else "Later") { setStep(steps.indexOf("Artwork")) }
                        val brought = vm.importedInSetup || vm.restoredInSetup
                        SettingRow("Extras", if (vm.importedInSetup) "Brought over from another frontend" else if (brought) "Your backup is restored" else "Nothing brought over. Settings, Backup", if (brought) "Done" else "Later") { setStep(steps.indexOf("Extras")) }
                    }
                    Spacer(Modifier.height(10.dp))
                    buttons {
                        CButton("Start Hearth", { vm.finishFirstRun() }, Modifier.focusRequester(fr), page = true)
                        CButton("Use Hearth as home app", { vm.openHomeSettings() })
                    }
                }
            }
        }
      }
      HintBar(if (goesBack) listOf("A" to "Select", "B" to "Back") else listOf("A" to "Select"))
    }
}

/** The setup's steps, also their names in the panel. */
internal val SETUP_STEPS = listOf("Welcome", "Games", "Artwork", "Extras", "Look", "Done")

/** A card of a setup step: with [task] a task with its ember, [quiet] an alternative beside the tasks. */
private data class SetupCard(val title: String, val sub: String, val task: FireSetupTask? = null, val quiet: Boolean = false, val act: () -> Unit)

/** The cards of a step, two to a row. [fr] goes to the one at [at]. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.SetupCards(cards: List<SetupCard>, fr: FocusRequester? = null, at: Int = -1) {
    val f = LocalPal.current.fire
    val two = LocalCompact.current
    Spacer(Modifier.height(6.dp))
    SetupBody(FireSpec.GAP) {
        cards.chunked(2).forEachIndexed { r, row ->
            // two cards beside each other are equally high
            Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                row.forEachIndexed { c, card ->
                    FocusBox(card.act, Modifier.weight(1f).fillMaxHeight().then(if (fr != null && r * 2 + c == at) Modifier.focusRequester(fr) else Modifier), plain = true) {
                        if (two) NarrowOptionCard(card, f, LocalItemFocused.current, LocalAnim.current)
                        else FireOptionCard(card.title, card.sub, f, LocalItemFocused.current, Modifier.fillMaxSize(), LocalAnim.current, task = card.task, quiet = card.quiet)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}

/** How far a setup step's list reaches over its own room on every side, for the glow of a card. */
private val SETUP_BLEED = 14.dp

/**
 * What stands between a setup step's text and its buttons. When it does not fit it scrolls, follows the controller and fades out softly where it goes on;
 * the title above and Back, Skip and Next below stay where they are.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.SetupBody(gap: Dp = 0.dp, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val state = rememberScrollState()
    CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides rememberAir(26.dp)) {
        Column(
            Modifier.weight(1f, fill = false)
                // a card with the focus grows and glows over its edge, and the edge of a list would cut that off
                .layout { m, c ->
                    val b = SETUP_BLEED.roundToPx()
                    val pl = m.measure(c.copy(minWidth = 0, minHeight = 0, maxWidth = c.maxWidth + 2 * b, maxHeight = if (c.hasBoundedHeight) c.maxHeight + 2 * b else c.maxHeight))
                    layout((pl.width - 2 * b).coerceIn(c.minWidth, c.maxWidth), (pl.height - 2 * b).coerceAtLeast(c.minHeight)) { pl.place(-b, -b) }
                }
                .fireListFade(state).verticalScroll(state).padding(SETUP_BLEED),
            verticalArrangement = Arrangement.spacedBy(gap), content = content,
        )
    }
}

/** The kit's option card for a narrow screen, where two beside each other leave little room: the same, but the title may take two lines. The kit's own cuts it off. */
@Composable
private fun NarrowOptionCard(card: SetupCard, pal: app.hearth.home.ui.firelight.FirePal, focused: Boolean, animate: Boolean) {
    val dim = card.quiet || (card.task != null && !card.task.next)
    val shape = RoundedCornerShape(FireSpec.CARD_RADIUS)
    Column(
        Modifier.fillMaxSize().fireFocus(focused, FireFocusKind.Grow, FireSpec.CARD_RADIUS, pal, animate).clip(shape)
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape)).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (card.task != null) FireEmberDot(card.task.done, pal)
            BasicText(card.title, style = fireText(17.sp, fireInk(focused, pal.onFocus, if (dim) pal.sub else pal.text, animate), FontWeight.SemiBold), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        BasicText(card.sub, style = fireText(FireType.SMALL, fireInk(focused, pal.onFocusSub, if (dim) pal.sub.copy(alpha = 0.75f) else pal.sub, animate)), maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** The left side of the setup: the tiled arch with a flame that grows with each step, and the list of steps. */
@Composable
private fun SetupSide(labels: List<String>, step: Int) {
    val f = LocalPal.current.fire
    // the kit's panel at Hearth's own size: the logo, whose flame grows with each step, and the steps as embers
    Column(
        Modifier.padding(start = FireSpec.EDGE, top = FireSpec.EDGE, bottom = FireSpec.EDGE).width(236.dp).fillMaxHeight().fireGlass(f, RoundedCornerShape(24.dp)),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        FireSetupLogo(FireApp.Hearth, f, step, labels.size, animate = LocalAnim.current)
        Column {
            labels.forEachIndexed { j, name ->
                Row(Modifier.height(22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.width(10.dp), contentAlignment = Alignment.Center) { FireEmberDot(j <= step, f, size = if (j == step) 10.dp else 8.dp, strong = j == step) }
                    Label(name, size = 14, color = if (j == step) f.text else if (j < step) f.sub else f.sub.copy(alpha = 0.55f), weight = if (j == step) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}
