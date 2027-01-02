package app.hearth.home.ui

import app.hearth.home.ui.firelight.FireSounds
import app.hearth.home.ui.firelight.FireSound
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusProperties
import app.hearth.home.ui.firelight.fireBarFade
import app.hearth.home.ui.firelight.fireListFade
import app.hearth.home.ui.firelight.FireUpdateWords
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import kotlinx.coroutines.delay
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.focusGroup
import app.hearth.home.ui.firelight.hearth.LocalItemFocused
import app.hearth.home.ui.firelight.fireGlass
import app.hearth.home.ui.firelight.FireController
import app.hearth.home.ui.firelight.FireTabs
import app.hearth.home.ui.firelight.FireUpdateRow
import app.hearth.home.ui.firelight.fireSettingsTabIndex
import app.hearth.home.ui.firelight.fireSettingsTabs
import androidx.compose.ui.platform.LocalDensity
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.FireIcons
import app.hearth.home.ui.firelight.FireCardSpec
import app.hearth.home.ui.firelight.FireCard
import app.hearth.home.ui.firelight.FireAboutPanel
import app.hearth.home.ui.firelight.FireAboutWords
import app.hearth.home.ui.firelight.FireApp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hearth.home.AppViewModel
import app.hearth.home.Backup
import app.hearth.home.BuildConfig
import app.hearth.home.Catalog
import app.hearth.home.Dlg
import app.hearth.home.stickTune
import app.hearth.home.Sounds
import app.hearth.home.EmulatorDef
import app.hearth.home.LaunchKind
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import app.hearth.home.InputBus
import app.hearth.home.Pad
import app.hearth.home.Screen
import kotlin.math.roundToInt
import app.hearth.home.ThemeMode
import app.hearth.home.Updater
import app.hearth.home.ui.firelight.FireSettingWords
import app.hearth.home.ui.firelight.FireTheme
import app.hearth.home.ui.firelight.FireThemePanel
import app.hearth.home.ui.firelight.FireType
import androidx.compose.ui.unit.sp
import app.hearth.home.ui.firelight.FireView

/** The pages of Settings, in the order of their cards: Hearth's own first, then the three every app of the suite has. */
object SettingsPages {
    const val LIBRARY = 0
    const val ARTWORK = 1
    const val EMULATORS = 2
    const val VIEWS = 3
    const val BACKUP = 4
    const val LOOK = 5
    const val CONTROLS = 6
    const val SYSTEM = 7

    /** How many pages are Hearth's own; the line between the tabs stands after them. */
    const val OWN = 5
}

internal val settingsCards = listOf(
    FireCardSpec(FireIcons.folder, "Library", "View, folders, sorting"),
    FireCardSpec(FireIcons.image, "Artwork", "Artwork, details, keys"),
    FireCardSpec(FireIcons.chip, "Emulators", "What starts your games"),
    FireCardSpec(FireIcons.home, "Home and layout", "Start screen, lists"),
    FireCardSpec(FireIcons.restart, "Backup", "Save, restore, import"),
    FireCardSpec(FireIcons.theme, "Look and sound", "Theme, accent, icons, sounds"),
    FireCardSpec(FireIcons.pad, "Controls", "Buttons, quick menu"),
    FireCardSpec(FireIcons.system, "System", "Updates, access, help"),
)

/** The cards first; A opens one, B goes back to them. L1 and R1 switch between the pages. */
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val page = vm.settingsPage.coerceIn(0, settingsCards.lastIndex)
    PadEffect(vm) {
        when (it) {
            Pad.L1, Pad.R1 -> {
                // from the cards they open the page that was open last
                Sounds.play(FireSound.Tab)
                vm.parkFocus()
                if (vm.settingsDetail) vm.settingsPage = (page + (if (it == Pad.R1) 1 else settingsCards.size - 1)) % settingsCards.size
                vm.settingsDetail = true
            }
            else -> {}
        }
    }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        if (vm.settingsDetail) SettingsDetail(vm, page) else SettingsHome(vm, page)
        // where the focus waits while one page is swapped for another
        androidx.compose.foundation.layout.Box(
            Modifier.focusRequester(vm.focusPark).onFocusChanged { vm.focusParked = it.isFocused; if (!it.isFocused) vm.focusParkOn = false }
                .focusProperties { canFocus = vm.focusParkOn }.focusable(),
        )
    }
}

@Composable
private fun SettingsHome(vm: AppViewModel, page: Int) {
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    Frame("Settings", listOf("A" to "Open", "B" to "Back", "L1/R1" to "Page"), status = true, hasTrailing = false) {
        val columns = if (LocalScreenSize.current.width >= 800.dp) 3 else 2
        val cardHeight = app.hearth.home.ui.firelight.fireCardHeight(settingsCards, (LocalScreenSize.current.width - sidePad() * 2 - FireSpec.GAP * (columns - 1)) / columns)
        LazyVerticalGrid(
            GridCells.Fixed(columns), Modifier.fillMaxSize().fireBarFade(),
            // coming back from a page further down, its card has to be on screen to take the focus
            state = rememberLazyGridState(if (page >= columns * 2) page else 0),
            contentPadding = PaddingValues(start = sidePad(), end = sidePad(), top = FireSpec.EDGE, bottom = FireSpec.EDGE + pillRoom()),
            horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
        ) {
            itemsIndexed(settingsCards) { i, c ->
                val card = if (i == SettingsPages.SYSTEM && vm.update?.newer == true) c.copy(badge = "Update") else c
                FocusBox({ vm.parkFocus(); vm.settingsPage = i; vm.settingsDetail = true }, (if (i == page) Modifier.focusRequester(fr) else Modifier).fillMaxWidth().height(cardHeight), plain = true) {
                    FireCard(card, p.fire, LocalItemFocused.current, Modifier.fillMaxSize(), LocalAnim.current)
                }
            }
        }
    }
}

@Composable
private fun SettingsDetail(vm: AppViewModel, page: Int) {
    val p = LocalPal.current
    val d by vm.data.collectAsState()
    val screen = LocalScreenSize.current
    val wide = screen.width >= 800.dp
    // a page opens with the focus on its first row
    val fr = rememberAutoFocus(page)
    var about by remember(page) { mutableStateOf<Pair<String, String?>?>(null) }

    // When a setting changes, its row can be built anew, and the focus with it is gone: Android then puts it on the first thing of the
    // screen. Within a moment after a change the focus is taken back to the row that had it, or else to the first one.
    val changedAt = remember { LongArray(1) }
    var inside by remember { mutableStateOf(false) }
    val row = remember { arrayOfNulls<FocusRequester>(1) }
    LaunchedEffect(d.settings) { changedAt[0] = System.currentTimeMillis() }
    LaunchedEffect(inside) {
        if (!inside && row[0] != null) {
            val before = row[0]
            delay(40)
            if (vm.dialog == null && System.currentTimeMillis() - changedAt[0] < 500 && !runCatching { before?.requestFocus() }.isSuccess) runCatching { fr.requestFocus() }
        }
    }

    Frame(
        "Settings", listOfNotNull(if (LastFocus.readOnly) null else "A" to "Select", "B" to "Back", "L1/R1" to "Page"), status = true, hasTrailing = false,
        headerCenter = {
            PageTitle(settingsCards[page].title, if (wide) "Settings" else null)
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            // the pages as tabs: L1 and R1 switch them, a finger taps them or the keys. The D-pad stays in the rows. The kit keeps the row's place
            val tabs = remember { fireSettingsTabs(settingsCards.take(SettingsPages.OWN), settingsCards.drop(SettingsPages.OWN)) }
            fun key(pad: Pad) { Sounds.hintTapped(); InputBus.events.tryEmit(pad) }
            FireTabs(
                tabs, fireSettingsTabIndex(page, SettingsPages.OWN), p.fire, Modifier.fillMaxWidth().padding(horizontal = sidePad()), focused = false,
                keys = LocalShowsHints.current, animate = LocalAnim.current, onL1 = { key(Pad.L1) }, onR1 = { key(Pad.R1) }, scrolls = true,
                tabModifier = { tab ->
                    // the line counts as a tab
                    val i = if (tab < SettingsPages.OWN) tab else tab - 1
                    Modifier.pointerInput(i) { detectTapGestures { if (i != vm.settingsPage) Sounds.play(FireSound.Tab); vm.parkFocus(); vm.settingsPage = i } }
                },
            )
            Row(Modifier.weight(1f).fillMaxWidth().padding(start = sidePad(), end = sidePad(), top = 10.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
                Box(
                    Modifier.weight(1f).fillMaxHeight().fireGlass(p.fire, shape).clip(shape)
                        .onFocusChanged { if (it.hasFocus) row[0] = LastFocus.current; inside = it.hasFocus }
                        .focusRequester(fr).focusGroup(),
                ) {
                    CompositionLocalProvider(LocalAbout provides if (wide) ({ t, s -> about = aboutTitle(t) to s }) else null) {
                        key(page) {
                            when (page) {
                                SettingsPages.LIBRARY -> LibraryPage(vm)
                                SettingsPages.ARTWORK -> ArtworkPage(vm)
                                SettingsPages.EMULATORS -> EmulatorsPage(vm)
                                SettingsPages.LOOK -> LookPage(vm)
                                SettingsPages.VIEWS -> ViewsPage(vm)
                                SettingsPages.CONTROLS -> ControlsPage(vm)
                                SettingsPages.BACKUP -> BackupPage(vm)
                                else -> SystemPage(vm)
                            }
                        }
                    }
                }
                // what the focused row does, in full: the line under a setting is cut after two lines. Beside a note, which is no setting, it is empty
                if (wide) {
                    val a = about
                    // on a theme a small picture of it stands there
                    val theme = if (page == SettingsPages.LOOK) FireTheme.entries.find { it.word == a?.first } else null
                    if (theme != null) FireThemePanel(FireApp.Hearth, theme, accentColors[d.settings.accent.coerceIn(0, accentColors.lastIndex)], p.fire)
                    else if (a != null && a.first.isEmpty()) Box(Modifier.width(244.dp).fillMaxHeight().fireGlass(p.fire, shape))
                    else FireAboutPanel(a?.first ?: settingsCards[page].title, a?.second ?: settingsCards[page].sub, p.fire, Modifier.width(244.dp))
                }
            }
        }
    }
}

/** Only for the test of the panel: the rows of the edition with the Quick Access Menu too. */
internal val LocalAllRows = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * The panel "About this setting" doesn't scroll, so what stands there has to fit on the smallest screen that shows it: at most about 170 characters, and a test looks at every
 * one. A text that comes from elsewhere (a folder, a name) can be of any length: its middle goes, because the start and the end say the most.
 */
internal fun elsewhere(t: String, most: Int = 84): String = if (t.length <= most) t else t.take(most / 3).trimEnd() + "…" + t.takeLast(most - most / 3 - 1).trimStart()
private fun aboutTitle(t: String) = elsewhere(t, 34)

/** The one row for Hearth's own update: it checks, says that there is a new version, and shows its download. */
@Composable
private fun UpdateRow(vm: AppViewModel) {
    val f = LocalPal.current.fire
    val about = LocalAbout.current
    val u = vm.updateRow()
    FocusBox({ vm.pressUpdate() }, Modifier.fillMaxWidth(), plain = true, onFocus = { about?.invoke(u.title, u.about) }) {
        val on = LocalItemFocused.current
        // what the row says can change while the focus is on it
        LaunchedEffect(u.title, u.about) { if (on) about?.invoke(u.title, u.about) }
        FireUpdateRow(u, f, on, animate = LocalAnim.current)
    }
}

/** A note that the controller can stop on, so a long text at the end of a page can always be scrolled into view and read. */
@Composable
internal fun Note(text: String) {
    val about = LocalAbout.current
    FocusBox({}, Modifier.fillMaxWidth(), onFocus = { about?.invoke("", null) }, readOnly = true) {
        SubLabel(text, Modifier.padding(horizontal = 16.dp, vertical = 9.dp), FireType.BODY, 6)
    }
}

/** The heading over the accent colours names the one with the focus, else the chosen one. Flare changes more than the accent, so it says so. */
@Composable
internal fun AccentTitle(chosen: Int, focused: Int?, start: androidx.compose.ui.unit.Dp = 16.dp) {
    val name = accentNames[(focused ?: chosen).coerceIn(0, accentNames.lastIndex)]
    SectionTitle("Accent colour · " + name + if (name == "Flare") ", with grey surfaces" else "", start)
}

/** The accent colours as round buttons, [columns] beside each other: one row of them from [from] on, or with [from] left out all of them. */
@Composable
internal fun AccentRow(vm: AppViewModel, columns: Int, focus: androidx.compose.runtime.MutableState<Int?>, from: Int? = null, modifier: Modifier = Modifier) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val about = LocalAbout.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        accentColors.indices.chunked(columns).filter { from == null || it.first() == from }.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in row) FocusBox({ vm.byHand("accent"); vm.set { x -> x.copy(accent = i) }; vm.syncSticks() }, Modifier.onFocusChanged { if (it.isFocused) focus.value = i else if (focus.value == i) focus.value = null }, CircleShape, onFocus = { about?.invoke("Accent colour", "Tints the glow of the focused item, the embers and the main buttons. The whole look follows it.") }) {
                    Box(Modifier.padding(7.dp).size(38.dp).clip(CircleShape).background(accentColors[i]), contentAlignment = Alignment.Center) {
                        if (d.settings.accent == i) SvgIcon(FireIcons.check, size = 20.dp, color = p.onAccent, stroke = 3f)
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Page(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Airy {
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    CompositionLocalProvider(LocalPageList provides list) { LazyColumn(
        // where the list goes on it fades out softly, as in the kit's own lists
        Modifier.fillMaxSize().fireListFade(list), list,
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 10.dp + pillRoom()), verticalArrangement = Arrangement.spacedBy(2.dp), content = content,
    ) }
    }
}

private val LocalPageList = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.foundation.lazy.LazyListState?> { null }
/** Around the first row of a page, and the last one: see [Ends]. */
@Composable
private fun First(row: @Composable () -> Unit) = Ends(true, false, LocalPageList.current, content = row)
@Composable
private fun Last(row: @Composable () -> Unit) = Ends(false, true, LocalPageList.current, content = row)




@Composable
private fun ViewsPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    val view = listOf("List", "Grid")
    Page {
        item { SectionTitle("Home") }
        item { First {
            DropRow(
                vm, "Start screen", "What Hearth opens with", listOf("Platforms", "Library"), s.startScreen.coerceIn(0, 1),
                more = LocalLetters.current.of("B") + " switches between the two. The Library shows the platform you played last, or the top one after Hearth was closed.",
            ) { i -> vm.set { x -> x.copy(startScreen = i) } }
        } }
        item { ToggleRow("Return to the last game", "Home leads back to it", s.returnToGame, more = "Pressing Home takes you back to the game you played last. Everywhere else the list keeps the game you had selected.") { v -> vm.set { x -> x.copy(returnToGame = v) } } }
        item { SettingRow("Home app", if (vm.isHome()) "Hearth is your home app" else "Make Hearth start when you press Home", "Open") { vm.openHomeSettings() } }
        item { ToggleRow("Show Favorites", "The tile Favorites on Home. Your favorites are kept when it is hidden", s.showFavorites) { v -> vm.set { x -> x.copy(showFavorites = v) } } }
        item { ToggleRow("Show Recent", "The tile Recent on Home", s.showRecent) { v -> vm.set { x -> x.copy(showRecent = v) } } }
        item { SectionTitle("Views") }
        item { ChoiceRow("Platforms", null, view, if (s.platformGrid) 1 else 0) { i -> vm.set { x -> x.copy(platformGrid = i == 1) } } }
        item {
            val shapes = app.hearth.home.COVER_SHAPES
            DropRow(vm, "Favorites and Recent cover shape", "One shape for the grid and card views of these lists. The list view keeps each platform's own shape", shapes, shapes.indexOf(s.favCoverShape).coerceAtLeast(0)) { i -> vm.set { x -> x.copy(favCoverShape = shapes[i]) } }
        }
        item { Last { ChoiceRow("Apps", null, view, if (s.appsGrid) 1 else 0) { i -> vm.set { x -> x.copy(appsGrid = i == 1) } } } }
    }
}


@Composable
private fun LookPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    val p = LocalPal.current
    val classic = s.gameStyle == 0
    val ctxIcons = androidx.compose.ui.platform.LocalContext.current
    val packs = remember { app.hearth.home.IconPacks.installed(ctxIcons) }
    val onAccent = remember { mutableStateOf<Int?>(null) }
    Page {
        item { SectionTitle("Theme") }
        FireTheme.entries.forEachIndexed { i, t ->
            item { Ends(i == 0, false, LocalPageList.current) { SettingRow(t.word, t.sub, ember = s.theme.ordinal == i) { vm.set { x -> x.copy(theme = ThemeMode.values()[i]) } } } }
        }
        item {
            ToggleRow(FireSettingWords.SEE_THROUGH, if (p.fire.mode == app.hearth.home.ui.firelight.FireMode.Amoled) FireSettingWords.SEE_THROUGH_AMOLED else FireSettingWords.SEE_THROUGH_SUB, s.seeThrough, more = FireSettingWords.SEE_THROUGH_ABOUT) { v -> vm.set { x -> x.copy(seeThrough = v) } }
        }
        item { AccentTitle(s.accent, onAccent.value) }
        accentColors.indices.chunked(6).forEach { row -> item { AccentRow(vm, 6, onAccent, row.first(), Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) } }
        if (vm.stickLightsFound) item {
            ToggleRow("Stick lights", if (s.rootGranted) "They follow the accent colour. Off brings your own back" else "They can follow the accent colour. Needs root, see System", s.stickLights && s.rootGranted) { v -> vm.setStickLights(v) }
        }
        if (vm.stickLightsFound && s.stickLights && s.rootGranted) item {
            SettingRow("Match the sticks", "If the right one has another tint than the left", if (s.stickTune.none) null else "Adjusted") { vm.dialog = Dlg.MatchSticks }
        }
        // a custom background image exists only in the Classic design; Showcase draws each game's own background
        item { SectionTitle("Background") }
        if (classic) {
            item {
                SettingRow("Choose an image", if (s.bgImage == null) "Using the background of the theme" else "Custom image in use") {
                    vm.pickImage?.invoke { uri -> vm.setBackground(uri) }
                }
            }
            if (s.bgImage != null) item { SettingRow("Remove image") { app.hearth.home.Sounds.play(FireSound.Back); vm.setBackground(null) } }
        }
        item {
            SettingRow("Background blur", if (classic) "Softens your custom background image" else "Softens the pictures behind Home, Showcase and a game. Held sideways, a game's own page stays sharp", if (s.bgBlur == 0) "Off" else s.bgBlur.toString()) {
                vm.dialog = Dlg.Slider("Background blur", 0, 30, s.bgBlur, "") { v -> vm.set { x -> x.copy(bgBlur = v) } }
            }
        }
        item { SectionTitle("App icons") }
        if (packs.isEmpty()) {
            item { SettingRow("Icon pack", "None installed", "None", readOnly = true, more = "No icon pack installed. Packs in the usual launcher format (Nova, ADW, Apex) work here.") { } }
        } else {
            val packNames = listOf("None (system icons)") + packs.map { it.label }
            val cur = packs.indexOfFirst { it.pkg == s.iconPack } + 1
            item {
                DropRow(vm, "Icon pack", "Apps the pack does not cover keep their own icon", packNames, cur) { i ->
                    vm.set { x -> x.copy(iconPack = if (i == 0) "" else packs[i - 1].pkg) }
                }
            }
        }
        item { ToggleRow("Darken light icons", "In the light theme, icons that are white outlines are drawn dark so they stay visible", s.darkenIcons) { v -> vm.set { x -> x.copy(darkenIcons = v) } } }
        item { SectionTitle("Sound and feel") }
        item { ToggleRow(FireSettingWords.SOUNDS, FireSettingWords.SOUNDS_SUB, s.uiSounds, more = "Short, soft sounds when you move, select or go back. The volume keys change them.") { v -> if (v) FireSounds.enabled = true; vm.set { x -> x.copy(uiSounds = v) } } }
        item {
            SettingRow(FireSettingWords.VOLUME, FireSettingWords.VOLUME_SUB, if (s.uiVolume == 0) "Off" else "${s.uiVolume}%", more = "How loud they are next to your games and videos.") {
                vm.dialog = Dlg.Slider("Sound volume", 0, 100, s.uiVolume, "%", step = 5, live = { v -> FireSounds.volume = (v ?: vm.data.value.settings.uiVolume) / 100f }) { v -> vm.set { x -> x.copy(uiVolume = v) } }
            }
        }
        item { ToggleRow(FireSettingWords.VIBRATION, FireSettingWords.VIBRATION_SUB, s.haptics) { v -> vm.set { x -> x.copy(haptics = v) } } }
        item { Last { ToggleRow(FireSettingWords.ANIMATIONS, FireSettingWords.ANIMATIONS_SUB, s.animations, more = "The splash and everything that moves. Short and simple. Turn off for instant changes.") { v -> vm.set { x -> x.copy(animations = v) } } } }
    }
}

@Composable
private fun LibraryPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s0 = d.settings
    val folders = remember(s0.suiteFolder, vm.suiteMissing) { app.hearth.home.Suite.find() }
    Page {
        item { SectionTitle("View") }
        item { First { SettingRow("View", "How your games are shown", gameView(s0).title, opens = true) { openViews(vm, gameViews(vm)) } } }
        // only Showcase opens a game's page with A, so only there it is asked
        if (gameView(s0) == FireView.Showcase) item {
            val a = LocalLetters.current.of("A")
            ToggleRow("Open game page first", "$a opens the page, not the game", s0.gamePageFirst, more = "Held sideways, $a on a game opens its page. Off: it starts the game, as it always does held upright. Hold $a for the game menu") { v -> vm.set { x -> x.copy(gamePageFirst = v) } }
        }
        item { SectionTitle("Folders") }
        item {
            SettingRow("Games folder", d.settings.romRoot.ifBlank { "Not set" }, "Choose", more = elsewhere(d.settings.romRoot).ifBlank { "Not set" }) {
                vm.pickFolder?.invoke { path ->
                    // platforms are added for the folders that hold games
                    vm.useRoms(path)
                }
            }
        }
        if (s0.suiteFolder.isNotBlank() || folders.size > 1) item {
            SettingRow("Hearth folder", if (vm.suiteLost) "Hearth folder not found" else s0.suiteFolder.ifBlank { "Two were found" }, if (vm.suiteLost) "Not found" else if (folders.size > 1) "Choose" else null, opens = !vm.suiteLost && folders.size > 1, more = if (vm.suiteLost) null else elsewhere(s0.suiteFolder).ifBlank { null }) {
                vm.dialog = if (folders.size > 1) Dlg.TwoFolders
                else if (vm.suiteLost) Dlg.Info("Hearth folder not found", s0.suiteFolder + "\n\nIf it is on an SD card, put the card back in. Nothing was deleted, your games come back with it.")
                else Dlg.Info("The Hearth folder", s0.suiteFolder + "\n\nAll Hearth apps use it: Roms for the games, Backups, Shared for favorites, and Saves for Cauldron.")
            }
        }
        item { SettingRow(LOOK_FOR_GAMES, "Finds new games and removes missing ones") { vm.rescan() } }
        item { SectionTitle("Games") }
        item { DropRow(vm, SORT_BY, null, sortNames, s0.sort) { i -> vm.set { x -> x.copy(sort = i) } } }
        item { ToggleRow("Clean up game names", "Hides tags such as (USA) and [!]", s0.cleanNames) { v -> vm.set { x -> x.copy(cleanNames = v) }; vm.rescan() } }
        if (d.meta.values.any { it.plays > 0 }) item {
            SettingRow("Reset times played", "Sets the counter of every game back to zero") {
                vm.dialog = Dlg.Confirm("Reset times played for every game?", "All games start again at zero. Recent, favorites and artwork stay as they are.", true, yes = "Reset") { vm.resetAllPlays() }
            }
        }
        item { SectionTitle("Hidden games") }
        var any = false
        d.systems.forEach { sys ->
            val n = vm.gamesOf(sys.id, true).size
            if (n > 0) {
                any = true
                item { SettingRow(sys.name, "$n hidden", "Show") { vm.open(Screen.Games(sys.id, true)) } }
            }
        }
        if (!any) item { Note("Nothing is hidden. Hide a game from its options menu (" + LocalLetters.current.of("X") + ").") }
        item { SectionTitle("Platforms") }
        d.systems.forEach { s ->
            item {
                val emu = Catalog.all(d).find { it.id == s.emulatorId }
                SettingRow(s.name, s.folder.ifBlank { "No folder" }, emu?.name, more = elsewhere(s.folder).ifBlank { "No folder" }) { vm.open(Screen.SystemEdit(s.id)) }
            }
        }
        item { SettingRow("Add a platform") { vm.dialog = Dlg.AddSystem } }
        item { Last { SettingRow("Order of platforms", "Also the order of L1 and R1 in a platform", "Change") { vm.reorderMode = true; vm.showPlatforms() } } }
    }
}

@Composable
private fun BackupPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    val place = if (vm.suiteDir() != null) "the Hearth folder, under Backups" else "Documents/Hearth"
    val files = remember(s.lastBackup, s.suiteFolder) { Backup.list(vm.suiteDir()) }
    Page {
        item { SectionTitle("Back up") }
        item { First { SettingRow("Back up now", "Saved in $place", more = "Saved in $place: your settings, your library and the pictures you chose yourself. Other pictures are not in it.") { vm.backupNow() } } }
        item { ToggleRow("Weekly backup", "Keeps the newest ten", s.weeklyBackup) { v -> vm.set { x -> x.copy(weeklyBackup = v) } } }
        item { ToggleRow("Include API keys", "Off by default. Anyone with the file could use them", s.backupKeys) { v -> vm.set { x -> x.copy(backupKeys = v) } } }
        item { SectionTitle("Restore") }
        if (files.isEmpty()) item { Note("No backups found in $place.") }
        files.forEach { f ->
            item {
                SettingRow(f.name.removePrefix("hearth-backup-").removeSuffix(".json"), null, "Restore") {
                    vm.dialog = Dlg.Confirm("Restore this backup?", "Your current platforms, favorites and settings are replaced, and the pictures you chose yourself come back. API keys on this device stay unless the backup has its own.", danger = true, yes = "Restore") { vm.restore(f) }
                }
            }
        }
        item { SectionTitle("From other frontends") }
        item { Note("Look for new games first, so Hearth knows your games.") }
        item { SettingRow("ES-DE", "Pick the ES-DE folder. Favorites and covers come over") { vm.pickFolder?.invoke { vm.holding { vm.importFrom("esde", it) } } } }
        item { SettingRow("Pegasus", "Pick the folder with metadata.pegasus.txt. Launch commands come over") { vm.pickFolder?.invoke { vm.holding { vm.importFrom("pegasus", it) } } } }
        item { Last { SettingRow("Folder of images", "Pictures named like the games become covers") { vm.pickFolder?.invoke { vm.holding { vm.importFrom("media", it) } } } } }
    }
}

@Composable
private fun ArtworkPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    val names = app.hearth.home.Scrapers.all.map { it.name }
    val ready = vm.detailSources().size
    Page {
        item { SectionTitle("Artwork") }
        item { First { ToggleRow("Get artwork for new games", "Covers, wide covers, backgrounds and logos", s.autoCover, more = "Pictures only: covers, wide covers, backgrounds and logos. Details have a switch of their own.") { v -> vm.set { x -> x.copy(autoCover = v) } } } }
        item { SettingRow("Get missing artwork", "For every game, now", "Start") { vm.getMissingArt() } }
        item { DropRow(vm, "Preferred source", "Asked first for covers", names, s.scraper.coerceIn(0, names.size - 1)) { i -> vm.set { x -> x.copy(scraper = i) } } }
        item { ToggleRow("Try the other sources too", "When the first one finds nothing or fails", s.scraperFallback) { v -> vm.set { x -> x.copy(scraperFallback = v) } } }
        item { SectionTitle("Details") }
        item { ToggleRow("Get details for new games", "Release date, genre, developer, publisher and description", s.autoDetails) { v -> vm.set { x -> x.copy(autoDetails = v) } } }
        item { SettingRow("Get missing details", "For every game, now", "Start") { vm.getMissingDetails() } }
        item {
            SettingRow(
                "Sources for details", "TheGamesDB, then IGDB, then ScreenScraper", "$ready of 3 ready", readOnly = true,
                more = "TheGamesDB, then IGDB, then ScreenScraper. Only the ones with a key are asked.",
            ) { }
        }
        item { SectionTitle("Again") }
        item { SettingRow("Replace artwork and details", "You choose what, and for which platforms", opens = true) { vm.dialog = Dlg.ReplaceOptions } }
        item { SectionTitle(KEYS) }
        item { Last {
            val keys = keyRows(vm, s)
            val set = keys.count { it.lit }
            SettingRow(KEYS, "For SteamGridDB, TheGamesDB, IGDB and ScreenScraper", "$set of ${keys.size} set", lit = set > 0, more = "For SteamGridDB, TheGamesDB, IGDB and ScreenScraper. They stay on this device, and out of backups unless you allow it.") { vm.dialog = Dlg.Keys() }
        } }
    }
}

/** [lit]: the key is set and in use, an ember stands before the word. */
internal class KeyRow(val title: String, val sub: String, val state: String, val lit: Boolean, val edit: () -> Unit)

/** The key and account fields of every scraper that needs one. Used by Settings and, with [setup], by the first-run setup. */
internal fun keyRows(vm: AppViewModel, s: app.hearth.home.Settings, setup: Boolean = false): List<KeyRow> {
    fun row(name: String, title: String, sub: String, value: String, secret: Boolean = true, kind: app.hearth.home.TextKind = app.hearth.home.TextKind.KEY, save: (app.hearth.home.Settings, String) -> app.hearth.home.Settings): KeyRow {
        val set = value.isNotBlank()
        return KeyRow(title, if (setup && set && name in s.keysFromBackup) "From your backup" else sub, if (set) "Set" else "Not set", set) {
            vm.dialog = Dlg.Text(title, value, secret, kind) { v -> vm.set { x -> save(x, v.trim()).let { if (v.trim() == value) it else it.copy(keysFromBackup = it.keysFromBackup - name) } } }
        }
    }
    val grid = s.steamGridKey.isNotBlank()
    // in the setup nothing is looked for yet: its last button does that, for a key from a backup and for one typed in
    val later = if (s.autoCover) "Hearth gets missing artwork after the setup" else null
    val gridSub = when {
        grid && s.steamGridBad -> "SteamGridDB did not accept this key. Check it and enter it again"
        !setup -> "Free from steamgriddb.com. Saving it gets missing artwork"
        !grid -> "The most covers. Free at steamgriddb.com"
        "steamGridKey" in s.keysFromBackup -> listOfNotNull("From your backup", later).joinToString(". ")
        else -> later ?: "The most covers. Free at steamgriddb.com"
    }
    return listOf(
        KeyRow("SteamGridDB key", gridSub, if (!grid) "Not set" else if (s.steamGridBad) "Not accepted" else "Set", grid && !s.steamGridBad) {
            vm.dialog = Dlg.Text("SteamGridDB key", s.steamGridKey, true, app.hearth.home.TextKind.KEY) { v -> vm.saveSteamGridKey(v) }
        },
        row("gamesDbKey", "TheGamesDB key", "Free from thegamesdb.net. Also used for details", s.gamesDbKey) { x, v -> x.copy(gamesDbKey = v) },
        row("igdbId", "IGDB client id", "Free Twitch developer application, dev.twitch.tv", s.igdbId, false) { x, v -> x.copy(igdbId = v) },
        row("igdbSecret", "IGDB client secret", "From the same Twitch application", s.igdbSecret) { x, v -> x.copy(igdbSecret = v) },
        row("ssDevId", "ScreenScraper developer id", "ScreenScraper asks apps for developer credentials, see screenscraper.fr", s.ssDevId, false, app.hearth.home.TextKind.LOGIN) { x, v -> x.copy(ssDevId = v) },
        row("ssDevPass", "ScreenScraper developer password", "Goes with the developer id", s.ssDevPass, kind = app.hearth.home.TextKind.LOGIN) { x, v -> x.copy(ssDevPass = v) },
        row("ssUser", "ScreenScraper user name", "Your free ScreenScraper account. Optional, gives more requests", s.ssUser, false, app.hearth.home.TextKind.LOGIN) { x, v -> x.copy(ssUser = v) },
        row("ssPass", "ScreenScraper password", "Goes with the user name. Optional", s.ssPass, kind = app.hearth.home.TextKind.LOGIN) { x, v -> x.copy(ssPass = v) },
    )
}

@Composable
private fun EmulatorsPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    Page {
        item { First { ToggleRow("Choose emulator per game", "Adds an emulator option to each game's menu", d.settings.perGameEmulator) { v -> vm.set { x -> x.copy(perGameEmulator = v) } } } }
        item { Note("Install emulators separately. Pick which one a platform uses in its settings, or per game from the game menu.") }
        // one heading per maker; in each group the installed emulators first, then alphabetical
        val groups = Catalog.all(d).groupBy { Catalog.emulatorGroup(it) }.toList()
            .sortedWith(compareBy({ Catalog.emulatorGroupOrder(it.first).first }, { Catalog.emulatorGroupOrder(it.first).second }))
        fun LazyListScope.emuRows(list: List<EmulatorDef>) {
            list.sortedWith(compareBy({ !vm.isInstalled(it) }, { it.name.lowercase() })).forEach { e ->
                val installed = vm.isInstalled(e)
                item(key = e.id) {
                    val how = when (e.kind) {
                        LaunchKind.DIRECT -> if (e.spec == null) "Opens the app" else "Starts the game"
                        LaunchKind.SHORTCUT -> "Shortcuts"
                        LaunchKind.LEARNED -> "Shortcuts"
                        LaunchKind.OPEN_ONLY -> "Opens the app"
                    }
                    val from = if (installed) null else (app.hearth.home.ui.emuSourceText(e.id) ?: "not on GitHub or Google Play")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingRow(e.name, (if (installed) "Installed  ·  " else "") + how + if (from != null) "  ·  " + from else "", if (installed) "›" else null, modifier = Modifier.weight(1f)) {
                            vm.dialog = Dlg.EmuDetail(e.id)
                        }
                        if (!installed) {
                            Spacer(Modifier.width(8.dp))
                            EmuGetAction(vm, e)
                        }
                    }
                }
            }
        }
        groups.forEach { (group, list) -> item(key = "group-$group") { SectionTitle(group) }; emuRows(list) }
        item { SectionTitle("More") }
        item {
            SettingRow("Add your own emulator", "Name and package, then set a launch command per platform") {
                vm.dialog = Dlg.Text("Name,package.name", "") { v ->
                    val name = v.substringBefore(',').trim()
                    val pkg = v.substringAfter(',', "").trim()
                    if (name.isBlank() || pkg.isBlank()) vm.fail("Write it as Name,package.name")
                    else vm.addCustomEmulator(EmulatorDef(id = "custom-" + pkg, name = name, packages = listOf(pkg), custom = true))
                }
            }
        }
        item { Last { SettingRow("Update emulator definitions", "Downloads them and asks before using them") { vm.fetchProfiles() } } }
    }
}

@Composable
private fun ControlsPage(vm: AppViewModel) {
    val all = LocalAllRows.current
    val d by vm.data.collectAsState()
    val s = d.settings
    Page {
        item { SectionTitle("Buttons") }
        item { First {
            DropRow(
                vm, "Controller", "Shows button hints or touch buttons", listOf("Auto", "On", "Off"), s.controllerMode.coerceIn(0, 2),
                more = "Shows button hints or touch buttons on a narrow screen. On a wide screen the hints always stay.",
            ) { i -> vm.set { x -> x.copy(controllerMode = i) } }
        } }
        item {
            val letters = LocalLetters.current
            ChoiceRow(
                FireSettingWords.LAYOUT, FireSettingWords.LAYOUT_SUB,
                listOf("A confirms", "B confirms"), if (letters.confirms == "B") 1 else 0,
            ) { i -> vm.confirmWith(if (i == 1) "B" else "A") }
        }
        item { SettingRow(FireSettingWords.LEARN, FireSettingWords.LEARN_SUB, "Start") { vm.askConfirmButton() } }
        item {
            DropRow(vm, FireSettingWords.LETTER, FireSettingWords.LETTER_SUB, listOf("A", "B"), listOf("A", "B").indexOf(s.confirmLetter), none = "Not set", more = "The letter printed on the button that confirms. The hints show it.") { i ->
                vm.set { x -> x.copy(confirmLetter = if (i == 1) "B" else "A") }
            }
        }
        // Hearth's own rows
        item { SectionTitle(if (BuildConfig.QAM || all) "Menu and help" else "Help") }
        if (BuildConfig.QAM || all) item { ToggleRow("Quick menu", "Opens with Select or with the round button at the top right. Works inside Hearth", s.qam) { v -> vm.set { x -> x.copy(qam = v) } } }
        if ((BuildConfig.QAM || all) && s.qam) item { SettingRow("Show the menu tour", "Five cards about the quick menu") { vm.startQamTour() } }
        item { Last {
            val l = LocalLetters.current
            val quick = LocalQamOpen.current != null
            SettingRow("Button help", "What every button does") {
                vm.dialog = Dlg.Info(
                    "Button help",
                    "D-pad or stick: move\n" + l.of("A") + ": select\n" + l.of("B") + ": back. On Home: to the Library\n" + l.of("X") + ": options of the selected game or platform\n" + l.of("Y") + ": favorite. On Home: search\nL1 / R1: switch platform, or page in settings\nStart: menu" + if (quick) "\nSelect: quick menu" else "",
                )
            }
        } }
    }
}



/** Something Android allows, read again every second while the page is open: it changes in Android's settings. */
@Composable
private fun reads(now: () -> Boolean): Boolean {
    var on by remember { mutableStateOf(now()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); on = now() } }
    return on
}

/** A row under "Access": what it is for while it is allowed, and after a no where to allow it. A opens Hearth's own window, which says why. */
@Composable
private fun AccessRow(name: String, use: String, ok: Boolean, onClick: () -> Unit) =
    SettingRow(name, if (ok) use else "Allow in Android settings", if (ok) "Allowed" else "Not allowed", ember = ok, opens = true, more = if (ok) use else "$use. Allow in Android settings.", onClick = onClick)

@Composable
private fun SystemPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    val all = LocalAllRows.current
    Page {
        item { SectionTitle("Updates") }
        item { First { UpdateRow(vm) } }
        item { ToggleRow(FireUpdateWords.AUTOMATIC, FireUpdateWords.AUTOMATIC_SUB, s.autoUpdate) { v -> vm.set { x -> x.copy(autoUpdate = v) } } }
        item { ToggleRow(FireUpdateWords.TEST_VERSIONS, FireUpdateWords.TEST_VERSIONS_SUB, vm.testVersions(s)) { v -> vm.setTestVersions(v) } }
        item { SettingRow(FireSettingWords.CHANGED, FireSettingWords.CHANGED_SUB, more = "In version " + BuildConfig.VERSION_NAME) { vm.dialog = Dlg.Changes } }
        item {
            SettingRow("Updates from", "owner/name that publishes releases", Updater.repo(s)) {
                vm.dialog = Dlg.Text("Updates from", Updater.repo(s)) { v -> vm.set { x -> x.copy(repo = v.trim()) }; vm.forgetUpdate() }
            }
        }
        item { SectionTitle("Access") }
        item {
            // it changes in Android's settings, so it is read again while the page is open
            val ok = reads { vm.hasStorageAccess() }
            AccessRow("All files access", "To read your games", ok) { vm.dialog = Dlg.FileAccess }
        }
        item {
            SettingRow(
                "Root access", "Lists and closes running apps",
                if (!vm.rootAvailable) "No root found" else if (s.rootGranted) "Allowed" else "Not allowed", ember = vm.rootAvailable && s.rootGranted, opens = vm.rootAvailable,
                more = "Optional. Lists running apps and closes them. Hearth only asks when you press this.",
            ) {
                if (!vm.rootAvailable) vm.fail("This device has no root access")
                else if (s.rootGranted) vm.dialog = Dlg.Confirm("Turn root access off?", "Hearth no longer lists running apps or closes them. You can allow root again here at any time.", danger = false, yes = "Turn off") { vm.revokeRoot() }
                else vm.requestRoot()
            }
        }
        if ((BuildConfig.QAM || all) && s.qam) item {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val on = reads { app.hearth.home.Notifs.hasAccess(ctx) }
            AccessRow(NOTIF_ACCESS, "Your notifications in the quick menu", on) { vm.dialog = Dlg.NotifAccess }
        }
        item { SectionTitle("Help") }
        item { SettingRow("Show the tour", "The five-card introduction from the first start") { vm.startTour() } }
        item { SettingRow(FireSettingWords.SETUP, FireSettingWords.SETUP_SUB, more = "Your games, artwork, keys and settings stay.") { vm.runSetupAgain() } }
        item { Note("Screen scaling is experimental. If something looks wrong on your device, check \"Simulate screen\" and report the screen size shown below.") }
        item {
            val sz = LocalScreenSize.current
            val dev = FireController.device
            val ctl = when (s.controllerMode) {
                1 -> "controller set to On"
                2 -> "controller set to Off"
                else -> if (FireController.inUse) "controller in use" + (if (dev != null) " ($dev)" else "") else "controller not detected"
            }
            val screenInfo = sz.width.value.roundToInt().toString() + " x " + sz.height.value.roundToInt() + " units, " + (if (LocalCompact.current) "compact" else "wide") +
                " layout" + (if (upright()) ", upright" else "") + " · " + ctl + " · spec " + ScaleSpec.VERSION
            SettingRow("Screen", screenInfo, more = elsewhere(screenInfo)) { vm.dialog = Dlg.Info("Screen", screenInfo) }
        }
        item {
            DropRow(
                vm, "Simulate screen", "Shows Hearth as on another screen",
                SimScreens.names, s.simScreen.coerceIn(0, SimScreens.names.lastIndex),
            ) { i -> vm.set { x -> x.copy(simScreen = i) } }
        }
        item { SettingRow("Copy launch log", "For bug reports. Contains game titles and emulator names") { vm.copyLog() } }
        item { SettingRow("Diagnostics", "Emulators found, folders, permissions") { vm.dialog = Dlg.Info("Diagnostics", vm.diagnostics()) } }
        item { SectionTitle("About") }
        // the kit's three rows, the same in every app
        item { SettingRow(FireAboutWords.about(FireApp.Hearth), FireAboutWords.version(vm.installed), "\u203A") { vm.dialog = Dlg.About } }
        item { SettingRow(FireAboutWords.SOURCE, "github.com/" + Updater.SOURCE, "\u203A") { vm.openPage("https://github.com/" + Updater.SOURCE) } }
        item { Last {
            val row = remember { androidx.compose.ui.focus.FocusRequester() }
            SettingRow(FireAboutWords.LICENCES, FireAboutWords.LICENCES_SUB, "\u203A", modifier = Modifier.focusRequester(row)) {
                LastFocus.current = row // a tap does not focus the row, and closing the page must come back here
                vm.dialog = Dlg.Licences()
            }
        } }
    }
}
