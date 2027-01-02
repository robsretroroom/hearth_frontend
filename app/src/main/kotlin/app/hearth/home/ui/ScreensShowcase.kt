package app.hearth.home.ui

import androidx.compose.foundation.combinedClickable
import app.hearth.home.ui.firelight.fireListFade
import app.hearth.home.ui.firelight.FireLogoSpec
import app.hearth.home.ui.firelight.FireGameWords
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.BasicText
import app.hearth.home.ui.firelight.fireTitle
import app.hearth.home.ui.firelight.FireBanner
import app.hearth.home.ui.firelight.FireBannerSpec
import app.hearth.home.ui.firelight.fireGlow
import app.hearth.home.ui.firelight.FireArtLabel
import app.hearth.home.ui.firelight.fireHalos
import app.hearth.home.ui.firelight.hearth.LocalFire
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.hearth.home.ui.firelight.FireFact
import app.hearth.home.ui.firelight.FireGameUpright
import app.hearth.home.ui.firelight.fireFocus
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.FireLogoBox
import app.hearth.home.ui.firelight.FireIcons
import app.hearth.home.ui.firelight.FireFocusKind
import app.hearth.home.ui.firelight.FireEmberDot
import app.hearth.home.ui.firelight.FireBackdrop
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import app.hearth.home.ui.firelight.fireText
import kotlin.math.roundToInt
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.hearth.home.AppViewModel
import app.hearth.home.Dlg
import app.hearth.home.GameEntry
import app.hearth.home.Pad
import app.hearth.home.Screen
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File
import app.hearth.home.ui.firelight.FireType
import app.hearth.home.ui.firelight.FireVeil
import app.hearth.home.ui.firelight.fireBlur
import app.hearth.home.ui.firelight.fireGameTitle
import app.hearth.home.ui.firelight.FireWideSpec

internal fun fileOf(path: String?): File? = path?.let { File(it) }?.takeIf { it.exists() }


/** The picture behind a screen: a hero (or the cover when there is no hero), blurred or sharp, with a scrim so text stays readable. */
@Composable
internal fun Backdrop(hero: File?, blur: Int) {
    val p = LocalPal.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Without a picture this is the plain warm room. The picture keeps its own resolution (no shrinking to a small size). The blur setting
    // softens it with a real blur done in a Transformation, not a blur effect: blur effects left dark bands and edges on some devices.
    FireBackdrop(
        p.fire,
        art = if (hero == null) null else ({
            val req = coil.request.ImageRequest.Builder(ctx).data(hero).allowHardware(false).size(coil.size.Size.ORIGINAL)
            AsyncImage(
                model = if (blur <= 0) req.build() else req.transformations(BlurTransformation(blur)).build(), contentDescription = null, contentScale = ContentScale.Crop,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )
            // one even veil over the whole picture, so text reads on any artwork
            FireVeil(p.fire)
        }),
    )
}

// ======================= game page =======================

/** "Played 2 h ago · 3 times · Cauldron" */
private fun playedLine(vm: AppViewModel, g: GameEntry, m: app.hearth.home.GameMeta?): String {
    val last = m?.lastPlayed?.takeIf { it > 0 }?.let { agoText(it) }
    val times = m?.plays ?: 0
    return listOfNotNull(
        if (last != null) "Played $last" else "Not played yet", if (times > 1) "$times times" else null,
        vm.emulatorFor(g)?.name ?: (if (g.systemId == "android") "Android app" else "No emulator"),
        if (g.discs > 1) g.discs.toString() + " discs" else null,
    ).joinToString("  ·  ")
}

/** The page of one game: hero art, logo, Play, details. A opens it from every list. */
@Composable
fun GamePageScreen(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val room = LocalPal.current
    val compact = LocalCompact.current
    val g = vm.gameById(id)
    if (g == null) {
        LaunchedEffect(id) { vm.back() }
        return
    }
    LaunchedEffect(g.id) { vm.ensureArt(g) }
    val m = d.meta[g.id]
    val hero = remember(m?.hero) { fileOf(m?.hero) }
    // held sideways the words lie right on the sharp picture
    val onArt = hero != null && !upright()
    val p = remember(room, onArt) { if (onArt) room.onArt() else room }
    // where the name or the logo begins, as a share of the height: the picture begins to melt just above it
    var nameTop by remember(g.id) { mutableStateOf(0.46f) }
    val atName = Modifier.onGloballyPositioned { nameTop = it.positionInRoot().y / it.findRootCoordinates().size.height.coerceAtLeast(1) }
    val logo = remember(m?.logo) { fileOf(m?.logo) }
    val cover = remember(m?.cover) { vm.coverOf(g) }
    val sys = vm.systemCfg(g.systemId)
    val fr = rememberAutoFocus()
    // width of the Play / favorite / more row: the logo may be about as wide as that row, so it never sticks out far past the buttons
    var actionsPx by remember { mutableStateOf(0) }
    val actionsDp = with(androidx.compose.ui.platform.LocalDensity.current) { if (actionsPx > 0) actionsPx.toDp().value else 258f }

    PadEffect(vm) {
        when (it) {
            Pad.X -> vm.dialog = Dlg.GameMenu(g)
            Pad.Y -> vm.toggleFavorite(g)
            else -> {}
        }
    }

    val meta = listOfNotNull(
        m?.released?.let { "Release date" to it }, m?.genre?.let { "Genre" to it },
        m?.developer?.let { "Developer" to it }, m?.publisher?.let { "Publisher" to it },
    )
    val last = m?.lastPlayed?.takeIf { it > 0 }?.let { agoText(it) }
    // where the hints begin, measured: the last line may go as far as that
    val hintsAt = remember { androidx.compose.runtime.mutableStateMapOf<String, Float>() }
    val marks = LocalTourMark.current
    val hintMarks = remember(marks) { { key: String -> marks(key).then(if (key.startsWith("hint-")) Modifier.onGloballyPositioned { hintsAt[key] = it.positionInRoot().x } else Modifier) } }

    androidx.compose.runtime.CompositionLocalProvider(LocalPal provides p, LocalFire provides p.fire, LocalTourMark provides hintMarks) { Box(Modifier.fillMaxSize()) {
        // held upright only a narrow strip of the wide picture would show, far too big: there it is the soft one of Showcase and the start page
        if (upright()) Backdrop(hero, d.settings.bgBlur) else {
            // held sideways it is sharp and in its own colours at the top, gets more transparent on its way down, and its colours shine on behind the words
            Backdrop(null, 0)
            if (hero != null) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val dark = p.dark
                FireBanner(
                    nameTop = { nameTop },
                    glow = {
                        AsyncImage(
                            remember(hero, dark) { coil.request.ImageRequest.Builder(ctx).data(hero).allowHardware(false).size(640).transformations(GlowTransformation(dark)).build() }, null, Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds, filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                        )
                    },
                ) {
                    AsyncImage(
                        remember(hero) { coil.request.ImageRequest.Builder(ctx).data(hero).allowHardware(false).size(coil.size.Size.ORIGINAL).build() }, null, Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop, alignment = FireBannerSpec.ALIGN, filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                    )
                }
            }
        }
        Frame(
            "", listOf("A" to "Play", "X" to "Options", "Y" to (if (m?.favorite == true) "~Favorite" else "Favorite"), "B" to "Back"),
            headerCenter = { if (onArt && sys != null) FireArtLabel(p.fire) { SubLabel(sys.name, size = FireType.BODY, maxLines = 1) } else SubLabel(sys?.name ?: "", size = FireType.BODY, maxLines = 1) },
            status = !upright(), hasTrailing = false, onArt = onArt,
            // on a picture its last line stands where the sign would be
            sign = false,
        ) {
            val fav = m?.favorite == true
            val played = playedLine(vm, g, m)
            // the widest the logo may be: from 7 units before Play to 7 units after the "..." button
            val edge = 7f
            val logoSize = if (logo == null) null else app.hearth.home.ui.firelight.fireLogoSize(remember(logo) { logoRatio(logo) }, (actionsDp + 2 * edge).dp, compact)
            /** [scale]: how much of its size a logo keeps, [lines]: how many a written name may have. */
            @Composable
            fun Title(scale: Float, lines: Int) {
                if (logo != null && logoSize != null) {
                    // logos come in every shape and often have empty margins: trim the margins, then size by area
                    val size = if (scale == 1f) logoSize else logoSize * scale
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    Box(atName.offset(x = (-edge).dp).size(size).testTag("game-logo"), contentAlignment = Alignment.Center) {
                        // the same soft halo as behind a written name, in the logo's own shape
                        if (onArt) {
                            val lh = size.height.value
                            val tint = p.fire.bg.toArgb()
                            AsyncImage(
                                remember(logo, tint) { coil.request.ImageRequest.Builder(ctx).data(logo).transformations(TrimTransformation, HaloTransformation(tint)).build() },
                                null, Modifier.requiredSize((size.width.value + 2 * HaloTransformation.PAD * lh).dp, (lh * (1 + 2 * HaloTransformation.PAD)).dp), contentScale = ContentScale.Fit,
                            )
                        }
                        AsyncImage(
                            coil.request.ImageRequest.Builder(ctx).data(logo).transformations(TrimTransformation).build(),
                            g.title, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, alignment = Alignment.CenterStart,
                        )
                    }
                }
                else {
                    val size = fireGameTitle(g.title, compact)
                    val halos = if (onArt) fireHalos(p.fire) else null
                    Box(atName) {
                        if (halos != null) Label(g.title, Modifier.clearAndSetSemantics { }, size, weight = FontWeight.SemiBold, maxLines = lines, shadow = halos.first)
                        Label(g.title, size = size, weight = FontWeight.SemiBold, maxLines = lines, shadow = halos?.second)
                    }
                }
            }

            @Composable
            fun Actions() {
                Row(Modifier.onSizeChanged { actionsPx = it.width }, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    HButton({ vm.play(g) }, Modifier.focusRequester(fr), icon = FireIcons.play, iconFilled = true, label = "Play", kind = BtnKind.Page, size = 48.dp)
                    HButton({ vm.toggleFavorite(g) }, icon = Icons.star, iconFilled = fav, iconColor = if (fav) favColor() else null, size = 48.dp)
                    HButton({ vm.dialog = Dlg.GameMenu(g) }, icon = Icons.more, size = 48.dp)
                }
            }

            @Composable
            fun Played(modifier: Modifier) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FireEmberDot(last != null, p.fire)
                SubLabel(played, size = FireType.SMALL, maxLines = 1)
            }

            if (upright()) {
                val shape = sys?.artRatio ?: "2:3"
                FireGameUpright(
                    g.title, meta.map { (k, v) -> FireFact(k, v) }, m?.summary, played, p.fire, lit = last != null, aspect = ratioValue(shape),
                    // the same height as in Showcase: there Play sits above the row of buttons, or above the hints
                    bottom = if (compact && !LocalController.current) 96.dp else 14.dp,
                    logoBox = { w, h ->
                        FireLogoBox(g.title, p.fire, w, h, titleSize = FireType.GAME_TITLE.value, logoAspect = if (logo == null) null else 1f, center = true, logo = {
                            // trimmed of its empty margins, as big as the box allows
                            AsyncImage(
                                coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current).data(logo).transformations(TrimTransformation).build(),
                                g.title, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, alignment = Alignment.Center,
                            )
                        })
                    },
                    cover = if (cover != null) ({ mod -> CoverArt(cover, g.title, shape, mod, radius = FireSpec.TILE_RADIUS) }) else null,
                ) {
                    HButton({ vm.play(g) }, Modifier.weight(1f).focusRequester(fr), icon = FireIcons.play, iconFilled = true, label = "Play", kind = BtnKind.Page, size = FireWideSpec.BUTTON)
                    HButton({ vm.toggleFavorite(g) }, icon = Icons.star, iconFilled = fav, iconColor = if (fav) favColor() else null, size = FireWideSpec.BUTTON)
                    HButton({ vm.dialog = Dlg.GameMenu(g) }, icon = Icons.more, size = FireWideSpec.BUTTON)
                }
            } else if (compact) {
                // 4:3 and square: as on a wide screen the words stand low. The text about the game gives way, so when it was played is always in view
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Bottom) {
                    val narrow = LocalScreenSize.current.width < 600.dp
                    if (hero == null) CoverArt(cover, g.title, sys?.artRatio ?: "2:3", Modifier.fillMaxHeight(if (sys?.artRatio == "4:3" || narrow) 0.5f else 0.7f).align(Alignment.Bottom), radius = 18.dp)
                    GameWords(
                        Modifier.weight(1f), logoSize?.height, { scale, lines -> Title(scale, lines) }, { Actions() },
                        if (meta.isEmpty()) null else ({ MetaFacts(meta) }), m?.summary, { Played(Modifier.testTag("game-played")) }, gap = 12.dp, inner = 12.dp, apart = false,
                    )
                }
            } else {
                Row(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.Bottom) {
                    // a 4:3 cover stays lower, so the words beside it keep their room
                    if (hero == null) CoverArt(cover, g.title, sys?.artRatio ?: "2:3", Modifier.fillMaxHeight(if (sys?.artRatio == "4:3") 0.62f else 0.8f).align(Alignment.Bottom), radius = 18.dp)
                    // on a picture the words stand lower, down to the height of the hints, so more of it stays free. The last line is beside them then and has
                    // all the room up to them; where it doesn't fit there whole, the words end above the hints
                    val dens = androidx.compose.ui.platform.LocalDensity.current
                    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
                    val lineStyle = fireText(FireType.SMALL, p.sub)
                    val needs = remember(played, dens) { with(dens) { measurer.measure(played, lineStyle, maxLines = 1, softWrap = false).size.width.toDp() } + 16.dp }
                    val first = hintsAt.values.minOrNull()
                    val beside = (if (first == null) LocalScreenSize.current.width - 400.dp else with(dens) { first.toDp() } - cameraStart()) - 28.dp - FireSpec.EDGE
                    val lower = if (onArt && needs <= beside) 36.dp else 0.dp
                    GameWords(
                        Modifier.weight(1f).offset(y = lower), logoSize?.height, { scale, lines -> Title(scale, lines) }, { Actions() },
                        if (meta.isEmpty()) null else ({ MetaFacts(meta, FireType.ROW, 28.dp) }), m?.summary, { Played(Modifier.testTag("game-played")) },
                        gap = 16.dp, inner = 10.dp, apart = true, share = if (hero != null) 0.62f else 0.8f, above = lower,
                    )
                }
            }
        }
    } }
}

/** What the words of a game's page give way with: how many lines the description has, how much of its size the logo keeps, and how many lines a written name has. */
internal data class GameFit(val about: Int, val logo: Float, val name: Int = 2)

/** The least a logo gets while the description can still give way. */
internal const val LOGO_LEAST = 2f / 3f

/**
 * The buttons and the last line are always whole. What gives way, in this order: the description from three lines to two, the logo down to two thirds, the
 * description to one line and to none. Only when even that is not enough, the logo gets smaller still, or the name one line. Everything in pixels: [room] is
 * what there is, [height] how high it all is with so many lines of the description, a logo of full size and a name of so many lines; [logo] the logo's height, 0 without one.
 */
internal fun gameFit(room: Int, logo: Int, height: (about: Int, name: Int) -> Int): GameFit {
    fun over(about: Int, name: Int = 2) = height(about, name) - room
    for (n in listOf(3, 2)) if (over(n) <= 0) return GameFit(n, 1f)
    if (logo > 0) {
        val keep = logo - over(2)
        if (keep >= logo * LOGO_LEAST) return GameFit(2, keep.toFloat() / logo)
        val saved = logo - (logo * LOGO_LEAST).toInt()
        for (n in listOf(1, 0)) if (over(n) <= saved) return GameFit(n, LOGO_LEAST)
        return GameFit(0, ((logo - over(0)).toFloat() / logo).coerceIn(0.2f, LOGO_LEAST))
    }
    for (n in listOf(1, 0)) if (over(n) <= 0) return GameFit(n, 1f)
    return GameFit(0, 1f, 1)
}

/**
 * The words of a game's page held sideways, from the bottom up, in the height there is (see [gameFit]). [logo] is the logo's height, null for a written name.
 * [gap] stands between the title, the buttons and what follows, [inner] between the facts, the description and the last line; [apart]: without facts both stand before
 * what comes after the buttons, else only the first. [share]: how much of the width the part below the buttons has. [above]: room over the top, for a page whose words are moved down by as much.
 */
@Composable
private fun GameWords(
    modifier: Modifier, logo: Dp?, title: @Composable (scale: Float, lines: Int) -> Unit, actions: @Composable () -> Unit, facts: (@Composable () -> Unit)?, about: String?,
    played: @Composable () -> Unit, gap: Dp, inner: Dp, apart: Boolean, share: Float = 1f, above: Dp = 0.dp,
) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = fireText(FireType.BODY, LocalPal.current.text.copy(alpha = 0.88f))
    androidx.compose.ui.layout.SubcomposeLayout(modifier) { c ->
        val wide = androidx.compose.ui.unit.Constraints(maxWidth = c.maxWidth)
        val part = androidx.compose.ui.unit.Constraints(maxWidth = (c.maxWidth * share).roundToInt())
        fun one(slot: String, within: androidx.compose.ui.unit.Constraints, what: @Composable () -> Unit) = subcompose(slot, what).map { it.measure(within) }.firstOrNull()
        // rounded one by one, as two spaces
        val first = gap.roundToPx() + if (apart) inner.roundToPx() else 0
        val between = inner.roundToPx()
        val buttons = one("actions", wide, actions); val fact = facts?.let { one("facts", part, it) }; val last = one("played", wide, played)
        // a written name is measured with two lines; only a page without any room left gives it one
        val name = if (logo == null) one("name", wide) { title(1f, 2) } else null
        val tops = logo?.roundToPx() ?: name?.height ?: 0
        val text = about?.takeIf { it.isNotBlank() }
        val lines = IntArray(4) { n -> if (n == 0 || text == null) 0 else measurer.measure(text, style, overflow = TextOverflow.Ellipsis, maxLines = n, constraints = part).size.height }
        val single by lazy { one("name1", wide) { title(1f, 1) } }
        fun below(n: Int): Int = (if (fact != null) gap.roundToPx() + fact.height else 0) +
            (if (lines[n] > 0) (if (fact != null) between else first) + lines[n] else 0) +
            (if (fact != null || lines[n] > 0) between else first) + (last?.height ?: 0)
        val fit = gameFit(c.maxHeight + above.roundToPx(), if (logo == null) 0 else tops) { n, _ -> tops + gap.roundToPx() + (buttons?.height ?: 0) + below(n) }
        val head = if (logo != null) one("logo", wide) { title(fit.logo, 2) } else if (fit.name == 1) single else name
        val words = if (text == null || fit.about == 0) null else one("about", part) { BasicText(text, Modifier.testTag("game-about"), style = style, maxLines = fit.about, overflow = TextOverflow.Ellipsis) }
        val all = listOfNotNull(
            head?.let { it to 0 }, buttons?.let { it to gap.roundToPx() }, fact?.let { it to gap.roundToPx() },
            words?.let { it to (if (fact != null) between else first) }, last?.let { it to (if (fact != null || words != null) between else first) },
        )
        val h = all.sumOf { (p, before) -> p.height + before }
        val own = minOf(h, c.maxHeight)
        layout(c.maxWidth, own) {
            // it stands on its lower edge: what is too much goes up into [above]
            var y = own - h
            for ((p, before) in all) { y += before; p.placeRelative(0, y); y += p.height }
        }
    }
}

// ======================= showcase =======================

internal const val WIDE = 460f / 215f

/**
 * The Showcase style of the games screen. Landscape: a blurred background that follows the focused game and one row that
 * scrolls sideways: the game played last as a wide capsule first, then 2:3 covers. Portrait: a carousel of covers.
 * A opens the game page (when that is on), B comes back to the same game.
 */
@Composable
fun ShowcaseScreen(vm: AppViewModel, s: Screen.Games) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val compact = LocalCompact.current
    val special = s.systemId.startsWith("__")
    val sys = vm.systemCfg(s.systemId)
    val title = when (s.systemId) {
        "__fav" -> "Favorites"
        "__recent" -> "Recent"
        else -> sys?.name ?: "Games"
    }
    val base: List<GameEntry> = remember(d, s) {
        when (s.systemId) {
            "__fav" -> vm.favorites()
            "__recent" -> vm.recent()
            else -> vm.gamesOf(s.systemId, false)
        }
    }
    // the game played last comes first, as the wide capsule, when it belongs to this list
    val lastId = d.settings.lastGameId
    val lastGame = lastId?.let { id -> base.find { it.id == id } }
    val games: List<GameEntry> = remember(base, lastGame?.id) { if (lastGame != null) listOf(lastGame) + base.filter { it.id != lastGame.id } else base }

    var idx by remember(s.systemId) { mutableStateOf(0) }
    var restored by remember(s.systemId) { mutableStateOf(false) }
    val fr = rememberAutoFocus(s.systemId)

    // Focus: only Home jumps to the game played last. Everything else returns to the game that was focused on this platform.
    LaunchedEffect(vm.homeTick, s.systemId, games.size) {
        if (games.isNotEmpty() && !restored) {
            val fromHome = vm.jumpToLast && d.settings.returnToGame
            val target = (if (fromHome) 0 else null)
                ?: vm.focusMemory[s.systemId]?.let { id -> games.indexOfFirst { it.id == id } }?.takeIf { it >= 0 }
                ?: 0
            vm.jumpToLast = false
            idx = target
        }
        if (games.isNotEmpty()) restored = true
    }
    LaunchedEffect(vm.homeTick) {
        // Home pressed while this screen is already showing
        if (restored && vm.jumpToLast && d.settings.returnToGame) { idx = 0; vm.jumpToLast = false }
    }
    val at = idx.coerceIn(0, (games.size - 1).coerceAtLeast(0))
    val g = games.getOrNull(at)
    LaunchedEffect(at, restored, games.size) { if (restored) games.getOrNull(at)?.let { vm.focusMemory[s.systemId] = it.id } }

    // the menu of a game closed and the game is gone from this list: the one in its place is shown already; without any the focus goes to the tab
    AfterMenu(vm, games) { at -> if (games.isEmpty()) runCatching { vm.tabFocus.requestFocus() } else idx = at }
    // sorted in another way: the same game stays selected
    var sorted by remember { mutableStateOf(d.settings.sort) }
    LaunchedEffect(d.settings.sort) {
        if (sorted == d.settings.sort) return@LaunchedEffect
        sorted = d.settings.sort
        vm.focusMemory[s.systemId]?.let { id -> games.indexOfFirst { it.id == id } }?.takeIf { it >= 0 }?.let { idx = it }
    }

    // the background follows the focused game after a short pause, so scrolling quickly does not flicker
    val anim = LocalAnim.current
    var bgId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(g?.id) {
        if (g != null) { vm.ensureArt(g); if (anim) delay(300); bgId = g.id }
    }
    val bgGame = games.find { it.id == bgId } ?: g

    val isPc = s.systemId == "pc"
    val extras = buildList {
        if (isPc) add(BarAction("Add game", Icons.plus) { vm.dialog = Dlg.AddPcGame })
        if (s.systemId == "android") add(BarAction("Add apps", Icons.plus) { vm.dialog = Dlg.AddApps })
        if (!special) add(BarAction(PLATFORM_SETTINGS, Icons.platform) { vm.open(Screen.SystemEdit(s.systemId)) })
    }
    PadEffect(vm) { pad ->
        when (pad) {
            Pad.X -> if (g != null) vm.dialog = Dlg.GameMenu(g)
            Pad.Y -> if (g != null) vm.toggleFavorite(g)
            Pad.START -> openMenu(vm, gameViews(vm), extras, s.systemId)
            Pad.L1, Pad.R1 -> {
                vm.stepPlatform(s.systemId, pad == Pad.R1)
            }
            else -> {}
        }
    }

    val showFav = g != null && d.meta[g.id]?.favorite == true
    val noArt = !vm.canFetchArt() && d.meta.values.none { it.hero != null }
    val hints = buildList {
        // without games, or without artwork, A presses the button on the screen; Favorites and Recent have none when they are empty
        if (g == null) { if (!special) add("A" to "Select") }
        else add("A" to (if (noArt) "Select" else if (d.settings.gamePageFirst && !upright()) "Open" else "Play"))
        // without artwork no game is on the screen, only the button
        if (g != null && !noArt) { add("X" to "Options"); add("Y" to (if (showFav) "~Favorite" else "Favorite")) }
        add("B" to "Platforms"); add("Start" to "Menu")
    }

    Box(Modifier.fillMaxSize()) {
        Crossfade(bgGame?.id, animationSpec = androidx.compose.animation.core.tween(if (anim) 300 else 0), label = "showcaseBg") { gid ->
            val gm = gid?.let { d.meta[it] }
            val gg = games.find { it.id == gid }
            Backdrop(fileOf(gm?.hero), d.settings.bgBlur)
        }
        Frame(
            title, hints,
            headerCenter = { PlatformTabs(vm, d.systems, s.systemId) },
            status = !upright(),
            hasTrailing = false,
            onSearch = { vm.open(Screen.Search) },
            bar = { MainBar(vm, hints, emptySet(), gameViews(vm), extras, games = s.systemId) },
            // the row of covers goes on to the edges, also beside the camera
            bleed = !upright() && g != null && !noArt,
        ) {
            if (games.isEmpty()) {
                if (special) NoneYet(s.systemId == "__fav") else NoGames(vm, s.systemId, fr)
            } else if (noArt) {
                EmptyState("Showcase looks best with artwork", "It shows a large background picture of each game. Those come from SteamGridDB, which needs a free key. For another look, open the menu and choose View.") {
                    CButton("Add SteamGridDB key", { vm.openSettingsPage(SettingsPages.ARTWORK) }, Modifier.focusRequester(fr), page = true)
                }
            } else if (g != null) {
                val ratio = if (special) d.settings.favCoverShape else (sys?.artRatio ?: "2:3")
                if (upright()) ShowcasePortrait(vm, games, at, { idx = it }, ratio, lastGame?.id, special, fr)
                else ShowcaseLandscape(vm, s.systemId, games, at, { idx = it }, ratio, lastGame?.id, special, fr)
            }
        }
    }
}

/** The sign on the cover of the game played last, at the bottom left. It goes while the game's name lies there. */
@Composable
internal fun LastPlayedChip(modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Box(modifier.clip(RoundedCornerShape(50)).background(p.accent).padding(horizontal = 10.dp, vertical = 3.dp)) {
        Label("Last played", size = FireType.CAPS, color = p.onAccent, weight = FontWeight.SemiBold)
    }
}

/** A game's wide picture: its wide cover, else its background, else the cover on a blurred copy of itself, else its name. */
@Composable
internal fun WidePicture(vm: AppViewModel, g: GameEntry, ratio: String, modifier: Modifier = Modifier) {
    val d by vm.data.collectAsState()
    val m = d.meta[g.id]
    val wide = remember(m?.wide, m?.hero) { fileOf(m?.wide) ?: fileOf(m?.hero) }
    val cover = remember(g.id, m?.cover) { vm.coverOf(g) }
    Box(modifier) {
        when {
            wide != null -> AsyncImage(wide, g.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            cover != null -> {
                AsyncImage(coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current).data(cover).allowHardware(false).transformations(BlurTransformation(20)).build(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                AsyncImage(cover, g.title, Modifier.fillMaxHeight().aspectRatio(ratioValue(ratio)).align(Alignment.Center), contentScale = ContentScale.Crop)
            }
            else -> Label(g.title, Modifier.align(Alignment.Center).padding(16.dp), FireType.COVER_NAME, LocalPal.current.sub, maxLines = 3)
        }
    }
}

/** One row that scrolls sideways. The focused game sits at the left edge; the ones before it have scrolled out. */
@Composable
private fun ShowcaseLandscape(
    vm: AppViewModel, /** The list on screen, for remembering the selected game. */ place: String, games: List<GameEntry>, at: Int, onAt: (Int) -> Unit, ratio: String, lastId: String?, special: Boolean,
    fr: androidx.compose.ui.focus.FocusRequester,
) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val g = games[at]
    val m = d.meta[g.id]
    val rowState = rememberLazyListState()
    var rowFocused by remember { mutableStateOf(false) }
    val anim = LocalAnim.current
    LaunchedEffect(at) { runCatching { if (anim) rowState.animateScrollToItem(at) else rowState.scrollToItem(at) } }
    val input = androidx.compose.ui.platform.LocalInputModeManager.current
    val info = listOfNotNull(
        (at + 1).toString() + " / " + games.size,
        vm.emulatorFor(g)?.name ?: (if (g.systemId == "android") "Android app" else "No emulator"),
        if (special) d.systems.find { it.id == g.systemId }?.name else null,
        if (g.discs > 1) g.discs.toString() + " discs" else null,
    ).joinToString("  ·  ")

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boxH = this.maxHeight
        val rowH = (boxH * 0.48f).coerceIn(110.dp, 200.dp)
        Column(Modifier.fillMaxSize().padding(vertical = 6.dp), verticalArrangement = Arrangement.Bottom) {
            Column(Modifier.padding(LocalCameraSides.current).padding(horizontal = 28.dp)) {
                // the name in words over the whole width, a long one on two lines: the cover right below already carries the logo
                BasicText(
                    g.title, Modifier.padding(bottom = 6.dp), style = fireTitle(FireType.SHOWCASE_TITLE, p.fire.text).copy(lineHeight = FireType.SHOWCASE_TITLE),
                    maxLines = if (boxH > 290.dp) 2 else 1, overflow = TextOverflow.Ellipsis,
                )
                SubLabel(info, Modifier.padding(bottom = 4.dp), FireType.BODY, 1)
                val summary = m?.summary
                if (!summary.isNullOrBlank() && boxH > 330.dp) Label(summary, Modifier.fillMaxWidth(0.7f).padding(bottom = 8.dp), FireType.BODY, LocalPal.current.text.copy(alpha = 0.85f), maxLines = 2)
                else Spacer(Modifier.height(6.dp))
            }
            FocusBox(
                { vm.openGame(g) },
                Modifier.fillMaxWidth().focusRequester(fr).onFocusChanged { rowFocused = it.hasFocus }
                    .onPreviewKeyEvent { e ->
                        val left = e.key == Key.DirectionLeft
                        val right = e.key == Key.DirectionRight
                        if (!left && !right) return@onPreviewKeyEvent false
                        if (e.type == KeyEventType.KeyDown) {
                            // the row is one focus target, so the move sound is played here
                            val to = if (right) at + 1 else at - 1
                            app.hearth.home.Sounds.step(to in games.indices)
                            if (to in games.indices) onAt(to)
                        }
                        true
                    },
                RoundedCornerShape(0.dp), plain = true, onLongClick = { vm.dialog = Dlg.GameMenu(g) },
            ) {
                LazyRow(Modifier.fillMaxWidth().height(rowH + 24.dp), state = rowState, contentPadding = PaddingValues(start = 28.dp + cameraStart(), end = 28.dp + cameraEnd(), top = FireSpec.EDGE, bottom = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), userScrollEnabled = true) {
                    itemsIndexed(games, key = { _, x -> x.id }) { i, x ->
                        val on = i == at
                        val isLast = x.id == lastId && i == 0
                        val xm = d.meta[x.id]
                        val shape = RoundedCornerShape(14.dp)
                        val ring = Modifier.fireFocus(on && rowFocused, FireFocusKind.Grow, 14.dp, p.fire, LocalAnim.current)
                        // a finger selects and opens in one tap; the game is remembered right away, so coming back lands on it
                        val tap = Modifier.clickable {
                            val touch = input.inputMode == androidx.compose.ui.input.InputMode.Touch
                            if (!on) onAt(i)
                            if (!on && touch) vm.focusMemory[place] = x.id
                            if (on || touch) vm.openGame(x)
                        }
                        if (isLast) {
                            // the wide capsule of the game played last
                            Box((if (on) Modifier.tourTarget(vm, "game") else Modifier).height(rowH).aspectRatio(WIDE).then(ring).clip(shape).background(p.solid).then(tap)) {
                                WidePicture(vm, x, ratio, Modifier.fillMaxSize())
                                // without any picture the name lies over it
                                if (fileOf(xm?.wide) != null || fileOf(xm?.hero) != null || vm.coverOf(x) != null) LastPlayedChip(Modifier.align(Alignment.BottomStart).padding(8.dp))
                                if (xm?.favorite == true) FavStar(Modifier.align(Alignment.TopEnd).padding(8.dp), 18.dp)
                            }
                        } else {
                            Box((if (on) Modifier.tourTarget(vm, "game") else Modifier).height(rowH).then(ring).clip(shape).then(tap)) {
                                CoverArt(remember(x.id, xm?.cover) { vm.coverOf(x) }, x.title, ratio, Modifier.fillMaxHeight(), uniform = special, radius = 14.dp)
                                if (xm?.favorite == true) FavStar(Modifier.align(Alignment.TopEnd).padding(8.dp), 18.dp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

/**
 * Portrait: a carousel of covers and the game's page in one. The focused cover is large in the middle, the next ones peek out dimmed, and
 * below it stands all there is about the game (the kit's FireGameWords). So A, or a tap on the cover in the middle, starts it.
 */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun ShowcasePortrait(
    vm: AppViewModel, games: List<GameEntry>, at: Int, onAt: (Int) -> Unit, ratio: String, lastId: String?, special: Boolean,
    fr: androidx.compose.ui.focus.FocusRequester,
) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val g = games[at]
    val m = d.meta[g.id]
    val fav = m?.favorite == true
    val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = at) { games.size }
    // On its way to another game the row passes the ones between. They must not count as selected: that used to stop the row halfway, on
    // the wrong game. Only a finger's swipe selects what comes to the middle.
    var jumping by remember { mutableStateOf(false) }
    LaunchedEffect(pager.currentPage, jumping) { if (!jumping && pager.currentPage != at) onAt(pager.currentPage) }
    val anim = LocalAnim.current
    LaunchedEffect(at) {
        if (pager.currentPage != at) {
            jumping = true
            try { if (!anim || kotlin.math.abs(pager.currentPage - at) > 2) pager.scrollToPage(at) else pager.animateScrollToPage(at) } finally { jumping = false }
        }
    }
    val facts = listOfNotNull(m?.released, m?.genre, m?.developer).filter { it.isNotBlank() }.joinToString("  ·  ")

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boxW = this.maxWidth
        // On a phone the cover takes the room there is and Play sits at the bottom, near the thumb. The room for the words is a fixed amount,
        // so the cover keeps its size from game to game. A short screen keeps the smaller cover and scrolls.
        val tall = this.maxHeight >= 560.dp
        val coverH = if (tall) minOf(this.maxHeight - FireLogoSpec.WORDS - 132.dp, boxW * FireLogoSpec.SHOWCASE_COVER / ratioValue(ratio)) else (this.maxHeight * 0.40f).coerceIn(190.dp, 340.dp)
        val coverW = coverH * ratioValue(ratio)
        val page = rememberScrollState()
        Column((if (tall) Modifier.fillMaxSize() else Modifier.fillMaxSize().fireListFade(page).verticalScroll(page)).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (tall) Spacer(Modifier.weight(1f))
            FocusBox(
                { vm.play(g) },
                Modifier.fillMaxWidth().focusRequester(fr).onPreviewKeyEvent { e ->
                    val left = e.key == Key.DirectionLeft
                    val right = e.key == Key.DirectionRight
                    if (!left && !right) return@onPreviewKeyEvent false
                    if (e.type == KeyEventType.KeyDown) {
                        val to = if (right) at + 1 else at - 1
                        app.hearth.home.Sounds.step(to in games.indices)
                        if (to in games.indices) onAt(to)
                    }
                    true
                },
                RoundedCornerShape(0.dp), plain = true, onLongClick = { vm.dialog = Dlg.GameMenu(g) },
            ) {
                androidx.compose.foundation.pager.HorizontalPager(
                    pager, Modifier.fillMaxWidth().height(coverH + 24.dp),
                    contentPadding = PaddingValues(horizontal = (boxW - coverW) / 2),
                    pageSize = androidx.compose.foundation.pager.PageSize.Fixed(coverW),
                    pageSpacing = 14.dp, verticalAlignment = Alignment.CenterVertically,
                    key = { games[it].id },
                ) { page ->
                    val x = games[page]
                    val off = ((pager.currentPage - page) + pager.currentPageOffsetFraction).let { kotlin.math.abs(it) }.coerceIn(0f, 1f)
                    Box(
                        (if (page == at) Modifier.tourTarget(vm, "game") else Modifier).graphicsLayer { val sc = 1f - 0.14f * off; scaleX = sc; scaleY = sc; alpha = 1f - 0.45f * off }
                            // a cover at the side only comes to the middle; the one resting in the middle starts its game, and held it opens the game's menu
                            .combinedClickable(onLongClick = { if (page == at) vm.dialog = Dlg.GameMenu(x) else onAt(page) }) {
                                if (page != at) { app.hearth.home.Sounds.step(true); onAt(page) }
                                else if (pager.currentPage == page && !pager.isScrollInProgress) vm.play(x)
                            },
                    ) {
                        CoverArt(remember(x.id, d.meta[x.id]?.cover) { vm.coverOf(x) }, x.title, ratio, Modifier.height(coverH), uniform = special, radius = FireSpec.TILE_RADIUS)
                        // the same places as held sideways: the chip at the bottom left, the star at the top right
                        if (x.id == lastId && vm.coverOf(x) != null) LastPlayedChip(Modifier.align(Alignment.BottomStart).padding(8.dp))
                        if (d.meta[x.id]?.favorite == true) FavStar(Modifier.align(Alignment.TopEnd).padding(8.dp), 18.dp)
                    }
                }
            }
            if (tall) Spacer(Modifier.weight(1f))
            FireGameWords(
                g.title, at, games.size, playedLine(vm, g, m), facts, m?.summary, p.fire, Modifier.padding(horizontal = 28.dp),
                lit = (m?.lastPlayed ?: 0L) > 0,
            )
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 10.dp)) {
                Row(Modifier.padding(top = 14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    HButton({ vm.play(g) }, Modifier.weight(1f), icon = FireIcons.play, iconFilled = true, label = "Play", kind = BtnKind.Page, size = FireWideSpec.BUTTON)
                    HButton({ vm.toggleFavorite(g) }, icon = Icons.star, iconFilled = fav, iconColor = if (fav) favColor() else null, size = FireWideSpec.BUTTON)
                    HButton({ vm.dialog = Dlg.GameMenu(g) }, icon = Icons.more, size = FireWideSpec.BUTTON)
                }
            }
        }
    }
}

/** The kit's blur at the picture's own size. [level] is the Background blur setting. */
internal class BlurTransformation(private val level: Int) : coil.transform.Transformation {
    override val cacheKey: String = "blur-v1-$level"
    override suspend fun transform(input: android.graphics.Bitmap, size: coil.size.Size): android.graphics.Bitmap = fireBlur(input, level)
}

/** The box around the visible (not transparent) part of a picture, as left, top, right, bottom; the whole picture when there is none. */
private fun visibleBounds(bmp: android.graphics.Bitmap): IntArray {
    val w = bmp.width; val h = bmp.height
    var l = w; var t = h; var r = -1; var b = -1
    val row = IntArray(w)
    for (y in 0 until h) {
        bmp.getPixels(row, 0, w, 0, y, w, 1)
        for (x in 0 until w) if ((row[x] ushr 24) > 12) { if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; b = y }
    }
    return if (r < l || b < t) intArrayOf(0, 0, w, h) else intArrayOf(l, t, r + 1, b + 1)
}

/** Width over height of the visible part of a logo file. */
private fun logoRatio(f: File): Float = runCatching {
    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(f.path, o)
    var sample = 1
    while (maxOf(o.outWidth, o.outHeight) / sample > 400) sample *= 2
    val bmp = android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })!!
    val v = visibleBounds(bmp)
    (v[2] - v[0]).toFloat() / (v[3] - v[1]).coerceAtLeast(1)
}.getOrDefault(3f)

/** A picture's own colours without its shapes, see the kit's fireGlow. */
private class GlowTransformation(private val dark: Boolean) : coil.transform.Transformation {
    override val cacheKey: String = "glow-v1-$dark"
    override suspend fun transform(input: android.graphics.Bitmap, size: coil.size.Size): android.graphics.Bitmap = fireGlow(input, dark)
}

/** The halo of a trimmed logo: its shape in [tint], blurred, on a picture larger by [PAD] of its height on every side. */
private class HaloTransformation(private val tint: Int) : coil.transform.Transformation {
    override val cacheKey: String = "halo-v1-$tint"
    override suspend fun transform(input: android.graphics.Bitmap, size: coil.size.Size): android.graphics.Bitmap {
        val pad = Math.round(input.height * PAD)
        val out = android.graphics.Bitmap.createBitmap(input.width + 2 * pad, input.height + 2 * pad, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(out)
        val shape = input.extractAlpha()
        // the wide one, then the close one
        for ((share, strength) in listOf(0.55f to 0.75f, 0.18f to 0.45f)) c.drawBitmap(shape, pad.toFloat(), pad.toFloat(), android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = tint; alpha = (strength * 255).toInt()
            maskFilter = android.graphics.BlurMaskFilter(pad * share, android.graphics.BlurMaskFilter.Blur.NORMAL)
        })
        return out
    }
    companion object { const val PAD = 0.3f }
}

/** Cuts the empty margins off a logo. */
private object TrimTransformation : coil.transform.Transformation {
    override val cacheKey: String = "trim-v1"
    override suspend fun transform(input: android.graphics.Bitmap, size: coil.size.Size): android.graphics.Bitmap {
        val v = visibleBounds(input)
        if (v[0] == 0 && v[1] == 0 && v[2] == input.width && v[3] == input.height) return input
        return android.graphics.Bitmap.createBitmap(input, v[0], v[1], v[2] - v[0], v[3] - v[1])
    }
}
