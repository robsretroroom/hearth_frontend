package app.hearth.home.ui.firelight.hearth

import app.hearth.home.ui.firelight.FireIconTileSpec
import app.hearth.home.ui.firelight.FireIconTile
import app.hearth.home.ui.firelight.fireFocusFill
import app.hearth.home.ui.firelight.fireInk
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.home.R
import app.hearth.home.ui.firelight.*
import androidx.compose.foundation.horizontalScroll
import app.hearth.home.ui.firelight.FireApp
import app.hearth.home.ui.firelight.FireBottomBar
import app.hearth.home.ui.firelight.FireBrand
import app.hearth.home.ui.firelight.FireButton
import app.hearth.home.ui.firelight.FireCardSpec
import app.hearth.home.ui.firelight.FireContinueTile
import app.hearth.home.ui.firelight.FireEmberDot
import app.hearth.home.ui.firelight.FireFocusKind
import app.hearth.home.ui.firelight.FireFontScale
import app.hearth.home.ui.firelight.FireHeader
import app.hearth.home.ui.firelight.FireHint
import app.hearth.home.ui.firelight.FireHints
import app.hearth.home.ui.firelight.FireIcon
import app.hearth.home.ui.firelight.FireIconButton
import app.hearth.home.ui.firelight.FireIcons
import app.hearth.home.ui.firelight.FireMark
import app.hearth.home.ui.firelight.FirePal
import app.hearth.home.ui.firelight.FireQuickPanel
import app.hearth.home.ui.firelight.FireQuickTabs
import app.hearth.home.ui.firelight.FireScrim
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.FireStatus
import app.hearth.home.ui.firelight.FireTab
import app.hearth.home.ui.firelight.FireTabs
import app.hearth.home.ui.firelight.FireTile
import app.hearth.home.ui.firelight.FireType
import app.hearth.home.ui.firelight.LocalFireSerif
import app.hearth.home.ui.firelight.fireCaps
import app.hearth.home.ui.firelight.fireFocus
import app.hearth.home.ui.firelight.fireGlass
import app.hearth.home.ui.firelight.fireText
import app.hearth.home.ui.firelight.fireTitle
import app.hearth.home.ui.firelight.FireBarButton
import app.hearth.home.ui.firelight.fireInOrder

// Hearth's own Firelight parts: the screens only Hearth has, drawn exactly as the canvas "Firelight — all four apps"
// shows them. Not shared with the other apps. Each layout only draws: Hearth passes its data, which item is focused,
// and its own focus handling through the item modifiers, so where focus goes stays as it is.

/** Fraunces, bundled (OFL), for the titles. */
val HearthFraunces = FontFamily(
    Font(R.font.fraunces_medium, FontWeight.Medium),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
)

/** Wrap Hearth's root in this: titles in Fraunces, the font size followed up to 1.3. */
@Composable
fun HearthFireType(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFireSerif provides HearthFraunces) { FireFontScale(content) }
}

/** Hearth's own three settings cards (top row). The shared three are added by FireSettingsHome. */
val HearthSettingsCards = listOf(
    FireCardSpec(FireIcons.folder, "Library", "Platforms, folders, hidden games, sort and views"),
    FireCardSpec(FireIcons.image, "Artwork", "SteamGridDB, covers, logos, metadata"),
    FireCardSpec(FireIcons.chip, "Emulators", "Which app plays each platform, Cauldron first"),
)

/** The steps of Hearth's setup, for FireSetupFrame. */
val HearthSetupSteps = listOf("Welcome", "Games", "Artwork", "Extras", "Look", "Done")

/** The icons and names of the tabs of Hearth's quick menu. */
val HearthQuickTabs = listOf(FireIcons.switches, FireIcons.pad, FireIcons.appsWindow, FireIcons.pulse, FireIcons.bell, FireIcons.jump)
val HearthQuickTabNames = listOf("Quick", "Game", "Apps", "Activity", "Notifications", "Shortcuts")
/** The title of each tab of the quick menu. */
val HearthQuickTitles = listOf("Quick settings", "This game", "Running apps", "Activity", "Notifications", "Shortcuts")

/** One platform or collection tile of the home screen. [ember]: true has an emulator, false "No emulator yet", null none. */
data class HearthTile(val name: String, val sub: String, val ember: Boolean? = null)

/** The Continue tile of the home screen. */
data class HearthContinue(val caps: String, val title: String, val sub: String)

/**
 * The home screen: logo and "Hearth", search, clock and battery; the Continue tile (two columns wide) and the tiles,
 * five to a row; "+ Add platform" and "Reorder" under them; the bar with Apps and the hints. Item 0 is the Continue tile
 * when there is one, then the tiles in order. [focused] is that index, or -1.
 */
@Composable
fun FireHearthHome(
    pal: FirePal,
    cont: HearthContinue?,
    tiles: List<HearthTile>,
    focused: Int,
    time: String,
    battery: Int?,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    columns: Int = 5,
    /** 28 from the sides; 16 on compact screens (4:3 handhelds: 4 columns; upright phones: 2 columns). */
    side: androidx.compose.ui.unit.Dp = 28.dp,
    tileHeight: androidx.compose.ui.unit.Dp = 150.dp,
    itemModifier: (Int) -> Modifier = { Modifier },
    onItem: ((Int) -> Unit)? = null,
    search: @Composable () -> Unit = { FireIconButton(FireIcons.search, "Search", pal, false) },
    under: @Composable RowScope.() -> Unit = {
        FireButton("+ Add platform", pal, false, height = 40.dp)
        FireButton("Reorder", pal, false, height = 40.dp)
    },
    barLeft: @Composable RowScope.() -> Unit = { FireBarButton("Apps", FireIcons.appsStack, pal, false) },
    hints: List<FireHint> = listOf(FireHint("A", "Open"), FireHint("Y", "Search"), FireHint("B", "Library"), FireHint("Start", "Menu")),
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(side = side, right = { search(); FireStatus(time, battery, pal) }) { FireBrand(FireApp.Hearth, "Hearth", pal) }
        Column(Modifier.weight(1f).fireBarFade().verticalScroll(rememberScrollState()).padding(horizontal = side, vertical = FireSpec.EDGE)) {
            val items = buildList {
                if (cont != null) add(2)
                repeat(tiles.size) { add(1) }
            }
            // rows of [columns] units; the Continue tile takes two
            val rows = mutableListOf<MutableList<Int>>()
            var used = columns
            items.forEachIndexed { i, span ->
                if (used + span > columns) { rows.add(mutableListOf()); used = 0 }
                rows.last().add(i); used += span
            }
            Column(verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth().height(tileHeight), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                        row.forEach { i ->
                            val m = itemModifier(i).weight(items[i].toFloat()).fillMaxHeight()
                            val tap = onItem?.let { { it(i) } }
                            if (cont != null && i == 0) {
                                FireContinueTile(cont.caps, cont.title, cont.sub, pal, focused == i, m, titleSize = if (columns < 5) 30f else 36f, animate = animate, onTap = tap)
                            } else {
                                val t = tiles[if (cont != null) i - 1 else i]
                                FireTile(t.name, t.sub, pal, focused == i, m, t.ember, animate, tap)
                            }
                        }
                        val left = columns - row.sumOf { items[it] }
                        // one empty place per missing column, so the gaps add up as in a full row
                        repeat(left) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), content = under)
        FireBottomBar(pal, fireInOrder(hints), side = side, left = barLeft)
    }
}

/** One game of the games list: its title, whether it is a favorite, and the facts shown when it is focused (1995, RPG...). */
data class HearthGameRow(val title: String, val favorite: Boolean = false, val facts: List<String> = emptyList())

/**
 * The games list: the logo and the platform tabs in the header; the list in a glass panel (the focused game taller,
 * its title in the serif with its facts under it); the cover of the focused game at the right with how often and when
 * it was played; the bar with Apps and the hints.
 */
@Composable
fun FireHearthGames(
    pal: FirePal,
    tabs: List<FireTab>,
    activeTab: Int,
    games: List<HearthGameRow>,
    focused: Int,
    played: String,
    last: String,
    time: String,
    battery: Int?,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    rowModifier: (Int) -> Modifier = { Modifier },
    tabModifier: (Int) -> Modifier = { Modifier },
    cover: @Composable BoxScope.() -> Unit,
    barLeft: @Composable RowScope.() -> Unit = {
        FireBarButton("Apps", FireIcons.appsStack, pal, false)
    },
    hints: List<FireHint> = listOf(FireHint("A", "Play"), FireHint("X", "Options"), FireHint("Y", "Favorite"), FireHint("B", "Systems"), FireHint("Start", "Menu")),
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(right = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus(time, battery, pal) }) {
            FireMark(FireApp.Hearth, pal, 30.dp, label = null)
            FireTabs(tabs, activeTab, pal, focused = false, animate = animate, tabModifier = tabModifier)
        }
        Row(Modifier.weight(1f).padding(start = 28.dp, end = 28.dp, top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            val list = rememberScrollState()
            Column(
                Modifier.weight(1f).fillMaxHeight().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(10.dp).fireListFade(list).verticalScroll(list),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                games.forEachIndexed { i, g ->
                    val on = i == focused
                    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
                    Row(
                        rowModifier(i)
                            .fillMaxWidth()
                            .height(if (on) 78.dp else 46.dp)
                            .fireFocus(on, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, animate)
                            .clip(shape)
                            .fireFocusFill(on, pal, shape, animate)
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (on) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                BasicText(g.title, style = fireTitle(FireType.LIST_NAME_FOCUSED, pal.onFocus), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    g.facts.forEach { BasicText(it, style = fireText(FireType.SMALL, pal.onFocusSub), maxLines = 1) }
                                }
                            }
                        } else {
                            if (g.favorite) FireIcon(FireIcons.star, androidx.compose.ui.graphics.Color(0xFFFFC56B), size = 15.dp, stroke = 1.2f, filled = true)
                            BasicText(g.title, style = fireText(FireType.LIST_NAME, pal.text), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Column(Modifier.width(330.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val shape = RoundedCornerShape(18.dp)
                Box(Modifier.size(330.dp, 440.dp).shadow(24.dp, shape).clip(shape), content = cover)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FireEmberDot(true, pal)
                    BasicText(played, Modifier.padding(start = 8.dp).weight(1f), style = fireText(FireType.SMALL, pal.sub), maxLines = 1)
                    BasicText(last, style = fireText(FireType.SMALL, pal.sub), maxLines = 1)
                }
            }
        }
        FireBottomBar(pal, fireInOrder(hints), left = barLeft)
    }
}

/**
 * Hearth's quick menu over the dimmed home screen: "Quick settings" with the clock and battery, the icon tabs, then
 * [content]: FireSliderCards (Brightness, Volume), FireToggleTiles two to a row (Wi-Fi, Bluetooth...), a FireQuickRow
 * "Hearth settings". The hints A Select, B Close sit at the bottom.
 */
@Composable
fun FireHearthQuick(
    pal: FirePal,
    activeTab: Int,
    status: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        FireScrim(pal)
        FireQuickPanel(HearthQuickTitles.getOrElse(activeTab) { "" }, pal, Modifier.align(Alignment.CenterEnd), status = status) {
            FireQuickTabs(HearthQuickTabs, HearthQuickTabNames, activeTab, pal)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (activeTab == 0) 14.dp else 10.dp), content = content)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                FireHints(fireInOrder(listOf(FireHint("A", "Select"), FireHint("L1/R1", "Tab"), FireHint("B", "Close"))), pal)
            }
        }
    }
}

/** Hearth's splash logo at time [t] (0 to 100 of the splash): the flame opens between 29 and 50, as in Hearth's splash today. */
@Composable
fun HearthSplashLogo(pal: FirePal, t: Float) {
    val flame = when {
        t < 29f -> 0f
        t < 32f -> 0.28f * ((t - 29f) / 3f)
        t < 45f -> 0.28f + 0.82f * ((t - 32f) / 13f)
        t < 50f -> 1.10f - 0.10f * ((t - 45f) / 5f)
        else -> 1f
    }
    FireMark(FireApp.Hearth, pal, app.hearth.home.ui.firelight.FireSplashSpec.LOGO, flame = flame)
}

/** Small capitals in the accent, for the parts of a page (SAVES, QUICK). */
@Composable
fun HearthCaps(text: String, pal: FirePal) = BasicText(text.uppercase(), style = fireCaps(pal.sub))

/**
 * The Showcase view: the game's artwork large and sharp behind (drawn by Hearth), the platform tabs at the top, the
 * game's logo box and its facts at the bottom left, and the covers in a row along the bottom; the focused cover is
 * larger. [focused] is the focused cover; [coverModifier] wires Hearth's focus.
 */
@Composable
fun FireHearthShowcase(
    pal: FirePal,
    tabs: List<FireTab>,
    activeTab: Int,
    titles: List<String>,
    focused: Int,
    facts: List<app.hearth.home.ui.firelight.FireFact>,
    time: String,
    battery: Int?,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    logoBox: @Composable () -> Unit,
    coverModifier: (Int) -> Modifier = { Modifier },
    tabModifier: (Int) -> Modifier = { Modifier },
    coverArt: (@Composable BoxScope.(Int) -> Unit)? = null,
    barLeft: @Composable RowScope.() -> Unit = {
        FireBarButton("Apps", FireIcons.appsStack, pal, false)
    },
    hints: List<FireHint> = listOf(FireHint("A", "Play"), FireHint("X", "Options"), FireHint("Y", "Favorite"), FireHint("B", "Systems")),
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(right = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus(time, battery, pal) }) {
            FireMark(FireApp.Hearth, pal, 30.dp, label = null)
            FireTabs(tabs, activeTab, pal, focused = false, animate = animate, tabModifier = tabModifier)
        }
        Column(Modifier.weight(1f).padding(horizontal = 40.dp), verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.Bottom)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                logoBox()
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    facts.forEach { f ->
                        Column {
                            BasicText(f.label, style = fireText(FireType.CAPS, pal.sub))
                            BasicText(f.value, style = fireText(FireType.BODY, pal.text, FontWeight.SemiBold))
                        }
                    }
                }
            }
            Row(Modifier.padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
                titles.forEachIndexed { i, t ->
                    val on = i == focused
                    app.hearth.home.ui.firelight.FireCover(
                        t, pal, on, coverModifier(i).size(if (on) 128.dp else 112.dp, if (on) 170.dp else 150.dp), showTitle = false,
                        radius = if (on) 14.dp else 12.dp, animate = animate, art = coverArt?.let { a -> { a(i) } },
                    )
                }
            }
        }
        FireBottomBar(pal, fireInOrder(hints), left = barLeft)
    }
}

/**
 * The apps: "Apps" with search, clock and battery; the apps as tiles, seven to a row (an icon over the name); the bar
 * with the hints. [icon] draws an app's icon (Hearth's AppIcon) by index.
 */
@Composable
fun FireHearthApps(
    pal: FirePal,
    labels: List<String>,
    focused: Int,
    time: String,
    battery: Int?,
    modifier: Modifier = Modifier,
    columns: Int = 7,
    side: androidx.compose.ui.unit.Dp = 28.dp,
    animate: Boolean = true,
    itemModifier: (Int) -> Modifier = { Modifier },
    icon: @Composable BoxScope.(Int) -> Unit,
    barLeft: @Composable RowScope.() -> Unit = {},
    hints: List<FireHint> = listOf(FireHint("A", "Open"), FireHint("X", "Options"), FireHint("Y", "Search"), FireHint("B", "Back"), FireHint("Start", "Menu")),
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(side = side, right = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus(time, battery, pal) }) { FireBrand(FireApp.Hearth, "Apps", pal) }
        Column(Modifier.weight(1f).fireBarFade().verticalScroll(rememberScrollState()).padding(horizontal = side, vertical = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            labels.chunked(columns).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                    row.forEachIndexed { c, label ->
                        val i = r * columns + c
                        val on = i == focused
                        HearthAppTile(label, pal, on, itemModifier(i).weight(1f), animate) { icon(i) }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        FireBottomBar(pal, fireInOrder(hints), side = side, left = barLeft)
    }
}

/** One app of the apps screen: its icon over a bar with its name. Grow focus. */
@Composable
fun HearthAppTile(label: String, pal: FirePal, focused: Boolean, modifier: Modifier = Modifier, animate: Boolean = true, icon: @Composable BoxScope.() -> Unit) {
    FireIconTile(label, pal, focused, modifier.height(118.dp), animate = animate) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)), content = icon)
    }
}

/** One card of Running apps: the app's last picture over a bar with its icon, its name and a line. Grow focus. */
@Composable
fun HearthRunningCard(app: HearthRunning, pal: FirePal, focused: Boolean, modifier: Modifier = Modifier, animate: Boolean = true, pictureHeight: androidx.compose.ui.unit.Dp = 170.dp, picture: @Composable BoxScope.() -> Unit, icon: @Composable BoxScope.() -> Unit) {
    FireIconTile(
        app.label, pal, focused, modifier.fillMaxWidth().height(pictureHeight + FireIconTileSpec.BAR_TWO), sub = app.sub, radius = 20.dp, animate = animate,
        leading = { Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)), content = icon) }, picture = picture,
    )
}

/** A running app: its name and how much memory it takes and since when. */
data class HearthRunning(val label: String, val sub: String)

/**
 * Running apps: a row of cards (the app's last picture, its icon, name and line) with Close under each, the bar with
 * "Close all". [focused] is the focused card; [closeFocused] the focused Close button, or -1.
 */
@Composable
fun FireHearthSwitcher(
    pal: FirePal,
    apps: List<HearthRunning>,
    focused: Int,
    count: String,
    modifier: Modifier = Modifier,
    closeFocused: Int = -1,
    animate: Boolean = true,
    cardModifier: (Int) -> Modifier = { Modifier },
    closeModifier: (Int) -> Modifier = { Modifier },
    picture: @Composable BoxScope.(Int) -> Unit = {},
    icon: @Composable BoxScope.(Int) -> Unit = {},
    hints: List<FireHint> = listOf(FireHint("A", "Open"), FireHint("X", "Close"), FireHint("B", "Back")),
) {
    Column(modifier.fillMaxSize()) {
        FireHeader { FireBrand(FireApp.Hearth, "Running apps", pal, sub = count) }
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            apps.forEachIndexed { i, a ->
                val on = i == focused
                Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HearthRunningCard(a, pal, on, cardModifier(i), animate, picture = { picture(i) }, icon = { icon(i) })
                    FireButton("Close", pal, closeFocused == i, closeModifier(i).fillMaxWidth(), height = 40.dp, animate = animate)
                }
            }
        }
        FireBottomBar(pal, fireInOrder(hints), left = { FireButton("Close all", pal, false, height = 42.dp) })
    }
}

/** "This game" in Hearth's quick menu: the game, then Favorite, Emulator, Launch method, Get again, Hide, Platform settings. */
@Composable
fun HearthQamGame(
    pal: FirePal,
    title: String,
    sub: String,
    favorite: Boolean,
    emulator: String,
    variant: String,
    platform: String,
    focused: Int,
    rowModifier: (Int) -> Modifier = { Modifier },
    animate: Boolean = true,
    cover: @Composable BoxScope.() -> Unit,
) {
    FireGameCard(title, sub, pal, art = cover)
    FireQuickRow("Favorite", pal, focused == 0, rowModifier(0), animate = animate, trailing = { FireSwitch(favorite, pal, onFocusFill = focused == 0) })
    FireQuickRow("Emulator", pal, focused == 1, rowModifier(1), icon = FireIcons.pad, value = "$emulator \u203A", animate = animate)
    FireQuickRow("Launch method", pal, focused == 2, rowModifier(2), value = "$variant \u203A", animate = animate)
    FireQuickRow("Get again", pal, focused == 3, rowModifier(3), value = "Artwork & details \u203A", animate = animate)
    FireQuickRow("Hide this game", pal, focused == 4, rowModifier(4), icon = FireIcons.hide, value = "", animate = animate)
    FireQuickRow("Platform settings", pal, focused == 5, rowModifier(5), icon = FireIcons.grid, value = "$platform \u203A", animate = animate)
}

/** "Running apps" in Hearth's quick menu: how many, a row per app with Close, and Close all at the bottom. */
@Composable
fun ColumnScope.HearthQamApps(
    pal: FirePal,
    count: String,
    apps: List<HearthRunning>,
    focused: Int,
    rowModifier: (Int) -> Modifier = { Modifier },
    animate: Boolean = true,
    icon: @Composable BoxScope.(Int) -> Unit = {},
) {
    BasicText(count, style = fireText(FireType.CAPS, pal.sub))
    apps.forEachIndexed { i, a ->
        val on = i == focused
        FireQuickRow(a.label, pal, on, rowModifier(i), sub = a.sub, animate = animate,
            leading = { Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))) { icon(i) } },
            trailing = { BasicText("Close", style = fireText(FireType.CAPS, fireInk(on, pal.onFocusSub, pal.sub, animate), FontWeight.SemiBold)) })
    }
    Spacer(Modifier.weight(1f))
    FireButton("Close all", pal, focused == apps.size, rowModifier(apps.size).fillMaxWidth(), height = 40.dp, animate = animate)
}

/** One launch in Activity: the game, the emulator and variant, and OK or why it failed. */
data class HearthLaunch(val title: String, val sub: String, val result: String)

/** "Activity" in Hearth's quick menu: what is going on (with Stop), then the recent launches. */
@Composable
fun HearthQamActivity(
    pal: FirePal,
    task: String?,
    taskSub: String?,
    taskCount: String?,
    taskFraction: Float?,
    launches: List<HearthLaunch>,
    focused: Int,
    rowModifier: (Int) -> Modifier = { Modifier },
    animate: Boolean = true,
) {
    if (task != null) {
        FireInfoCard(task, taskCount, pal, sub = taskSub, fraction = taskFraction)
        FireQuickRow("Stop", pal, focused == 0, rowModifier(0), icon = FireIcons.close, sub = "Stops the artwork search", value = "", animate = animate)
    }
    BasicText("RECENT LAUNCHES", Modifier.padding(top = 4.dp), style = fireCaps(pal.sub))
    val first = if (task != null) 1 else 0
    launches.forEachIndexed { i, l ->
        val n = first + i
        FireQuickRow(l.title, pal, focused == n, rowModifier(n), sub = l.sub, value = l.result, animate = animate)
    }
}

/** A notification for Hearth's quick menu. */
data class HearthNotice(val from: String, val title: String, val text: String, val ago: String)

/** "Notifications" in Hearth's quick menu: what is playing, the notifications, and the line on what Hearth keeps. */
@Composable
fun HearthQamNotifications(
    pal: FirePal,
    media: Pair<String, String>?,
    playing: Boolean,
    notices: List<HearthNotice>,
    focused: Int,
    rowModifier: (Int) -> Modifier = { Modifier },
    animate: Boolean = true,
    mediaArt: @Composable BoxScope.() -> Unit = {},
) {
    if (media != null) FireMediaCard(media.first, media.second, playing, pal, focused = if (focused in 0..2) focused else -1, buttonModifier = rowModifier, art = mediaArt)
    val first = if (media != null) 3 else 0
    notices.forEachIndexed { i, n -> FireNoticeRow(n.from, n.title, n.text, n.ago, pal, focused == first + i, rowModifier(first + i), animate) }
    BasicText("Hearth only reads them to show them here. Nothing is stored or sent anywhere.", style = fireText(FireType.CAPS, pal.sub))
}

/** "Shortcuts" in Hearth's quick menu: six tiles, three to a row, then Copy launch log. */
@Composable
fun HearthQamShortcuts(pal: FirePal, focused: Int, rowModifier: (Int) -> Modifier = { Modifier }, animate: Boolean = true) {
    val tiles = listOf("Screenshot" to FireIcons.camera, "Rescan" to FireIcons.restart, "Reorder" to FireIcons.list, "Add platform" to FireIcons.plus, "Settings" to FireIcons.sliders, "Sleep" to FireIcons.moon)
    tiles.chunked(3).forEachIndexed { r, row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEachIndexed { c, (l, ic) -> val i = r * 3 + c; FireShortcutTile(l, ic, pal, focused == i, rowModifier(i).weight(1f), animate) }
        }
    }
    FireQuickRow("Copy launch log", pal, focused == 6, rowModifier(6), icon = FireIcons.page, sub = "For when a game does not start", value = "", animate = animate)
}
