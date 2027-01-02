package app.hearth.home.ui

import app.hearth.home.ui.firelight.FireUpdateDialog
import app.hearth.home.ui.firelight.FireChangesDialog
import app.hearth.home.ui.firelight.fireUpdateNotes
import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.FireEmberDot
import java.io.File
import app.hearth.home.ui.firelight.FirePictureTile
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.border
import app.hearth.home.ui.firelight.hearth.LocalOnSolid
import app.hearth.home.ui.firelight.FireIcons
import app.hearth.home.ui.firelight.hearth.LocalItemFocused
import app.hearth.home.ui.firelight.fireSolid
import app.hearth.home.ui.firelight.fireFocus
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.FireMenuPanel
import app.hearth.home.ui.firelight.FirePopupMenu
import app.hearth.home.ui.firelight.firePopupPlace
import app.hearth.home.ui.firelight.FireMenuScrim
import app.hearth.home.ui.firelight.FireFocusKind
import app.hearth.home.ui.firelight.FireDialogSpec
import app.hearth.home.ui.firelight.FireMenuRows
import app.hearth.home.ui.firelight.FireSliderDialog
import app.hearth.home.ui.firelight.fireSliderHints
import app.hearth.home.ui.firelight.fireSliderWord
import app.hearth.home.ui.firelight.fireListFade
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.home.AppInfo
import app.hearth.home.ui.firelight.FireAboutDialog
import app.hearth.home.ui.firelight.FireDownloading
import app.hearth.home.ui.firelight.fireFloat
import app.hearth.home.ui.firelight.FireApp
import app.hearth.home.AppViewModel
import app.hearth.home.CoverCandidate
import app.hearth.home.Dlg
import app.hearth.home.StickTune
import app.hearth.home.stickTune
import app.hearth.home.EmulatorDef
import app.hearth.home.GameEntry
import app.hearth.home.LaunchKind
import app.hearth.home.Scrapers
import app.hearth.home.Catalog
import coil.compose.AsyncImage
import app.hearth.home.ui.firelight.FireType

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun DialogHost(vm: AppViewModel) {
    val dlg = vm.dialog ?: return
    val p = LocalPal.current
    val dialogFr = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    // A new dialog always takes the controller: whatever had focus before (a row of the Quick Access Menu, say) is let go,
    // and the dialog is asked for focus again and again until it really has it.
    LaunchedEffect(dlg) {
        var tries = 0
        kotlinx.coroutines.delay(60)
        // not once it is closed: the focus is back on what opened it then, and this would take it away again
        while (tries < 30 && vm.dialog == dlg) {
            // Straight from the page to the window. Letting go first would hand the focus to the first item of the page for a moment: a list that was moved on
            // goes back to it then, and the row or tile that opened the window is gone when the focus should return to it. Only the quick menu has to be made to let go.
            if (!hasFocus && !vm.qamUp) { runCatching { dialogFr.requestFocus() }; androidx.compose.runtime.withFrameNanos { } }
            if (!hasFocus && vm.dialog == dlg) {
                runCatching { fm.clearFocus(true) }
                runCatching { dialogFr.requestFocus() }
            }
            tries++
            kotlinx.coroutines.delay(if (tries < 8) 80 else 200)
        }
    }
    // The tour and its tips are drawn over the real screen, not in a dialog box
    val overlayMod = Modifier
        .focusProperties { exit = { if (vm.dialogLetsGo) FocusRequester.Default else FocusRequester.Cancel } }
        .focusRequester(dialogFr)
        .onFocusChanged { hasFocus = it.hasFocus }
        .focusGroup()
    if (dlg is Dlg.Tour || dlg is Dlg.QamTour || dlg is Dlg.Tip) {
        androidx.compose.runtime.CompositionLocalProvider(LocalOnSolid provides true) {
            when (dlg) {
                is Dlg.Tour -> TourOverlay(vm, overlayMod)
                is Dlg.QamTour -> QamTourOverlay(vm, overlayMod)
                is Dlg.Tip -> TipBanner(vm, dlg, overlayMod)
                else -> {}
            }
        }
        return
    }
    // a text gets a page of its own over the screen that asked for it
    if (dlg is Dlg.Text) { androidx.compose.runtime.key(dlg) { TextPage(vm, dlg, overlayMod) }; return }
    if (dlg is Dlg.Licences) { LicencesPage(vm, dlg, overlayMod); return }
    if (dlg is Dlg.AddPcGame) { TextPage(vm, remember { addPcGame(vm) }, overlayMod); return }
    val screen = LocalScreenSize.current
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val menu = dlg is Dlg.Pick && dlg.menu
    // what opened the menu: the Menu button on a phone used by touch, "Start Menu" in the hints everywhere else
    val byButton = LocalCompact.current && !LocalController.current
    // the menu on X: of a game, a platform or an app. It opens beside it; without a known place, or on a narrow screen, in the middle
    val small = dlg.onX
    val popup = small || (dlg is Dlg.GamePart && !LocalCompact.current)
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val item = remember(dlg) {
        // the menu of a game keeps its place, also when it comes back from one of its small windows, and those open where it was
        val of = (dlg as? Dlg.GamePart)?.menu ?: dlg as? Dlg.GameMenu
        if (!popup) null else if (of == null) LastFocus.bounds else of.place ?: LastFocus.bounds.also { of.place = it }
    }
    // keeps the controller inside the dialog
    val inside = Modifier
        .pointerInput(Unit) { detectTapGestures { } }
        .focusProperties { exit = { if (vm.dialogLetsGo) FocusRequester.Default else FocusRequester.Cancel } }
        .focusRequester(dialogFr)
        .onFocusChanged { hasFocus = it.hasFocus }
        .focusGroup()
    // an open window has its own hints in the bar and ends above them
    val hints = windowHints(vm)
    Box(
        Modifier.fillMaxSize(),
    ) {
      // the dimmed layer behind the card, not around it: around it, it would merge the card's TalkBack titles into its own, which crashes
      val close = Modifier
            .focusProperties { canFocus = false }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (dlg is Dlg.SetupSystem) vm.cancelSetup(dlg.systemId) else if (dlg is Dlg.TwoFolders) vm.laterSuite() else if (dlg is Dlg.Tip) vm.closeTip(dlg) else vm.dialog = null }
      if (menu || small) {
          var at by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
          val opener = (if (small) "hint-X".takeIf { vm.menuLit } else if (byButton) "menu" else "hint-Start")?.let { vm.tourTargets[it] }?.translate(-at)
          val key = if (opener == null || (byButton && !small)) opener else vm.tourTargets[if (small) "key-X" else "key-Start"]?.translate(-at)
          // the word beside the key gets a little air at its end
          val air = if (byButton && !small) 0f else with(dens) { 10.dp.toPx() }
          FireMenuScrim(p.fire, opener?.let { it.copy(right = it.right + air) }, key, Modifier.matchParentSize().onGloballyPositioned { at = it.positionInRoot() }.then(close))
      } else Box(Modifier.matchParentSize().background(if (popup) p.fire.scrim.copy(alpha = p.fire.scrim.alpha * 0.55f) else p.fire.scrim).then(close))
      Box(Modifier.fillMaxSize().padding(bottom = if (hints != null) FireSpec.BAR else 0.dp)) {
      // cards and menus keep clear of the camera as a whole; the dimmed layer fills the screen
      Box(Modifier.fillMaxSize().padding(LocalCameraSides.current).onGloballyPositioned { origin = it.positionInRoot() }, contentAlignment = Alignment.Center) {
      androidx.compose.runtime.CompositionLocalProvider(LocalOnSolid provides true) {
        if (menu) {
            // right above what opened it, in line with the right edge of the content; a long one grows up to the header
            val below = menuLine() - FireSpec.EDGE
            FireMenuPanel(
                dlg.title, p.fire,
                Modifier.align(Alignment.BottomEnd).padding(top = LocalTopInset.current + FireSpec.HEADER - FireSpec.EDGE, bottom = below, end = sidePad() - FireSpec.EDGE).testTag("menu-start").then(inside), animate = LocalAnim.current,
            ) { PickDialog(vm, dlg) }
            return@CompositionLocalProvider
        }
        if (dlg is Dlg.Update) { UpdateDialog(vm, inside); return@CompositionLocalProvider }
        if (dlg is Dlg.View) { ViewWindow(vm, dlg.choice, inside); return@CompositionLocalProvider }
        if (dlg is Dlg.About) { AboutDialog(vm, inside); return@CompositionLocalProvider }
        if (dlg is Dlg.Changes) { ChangesDialog(vm, inside); return@CompositionLocalProvider }
        if (dlg is Dlg.Slider) { androidx.compose.runtime.key(dlg) { SliderDialog(vm, dlg, inside) }; return@CompositionLocalProvider }
        val shape = RoundedCornerShape(if (popup) 18.dp else FireSpec.CARD_RADIUS)
        val w = 320.dp
        // the kit says where it stands: beside the item, else in the middle
        val top = LocalTopInset.current
        // its lower edge, and that of the two windows behind it, is on the Start menu's line. A window's own hints take the bar away from this box
        val line = menuLine()
        val under = if (hints != null) FireSpec.BAR else 0.dp
        val place: Modifier = if (!popup) Modifier else Modifier.align(Alignment.TopStart).layout { m, c ->
            val pl = m.measure(c.copy(minWidth = 0, minHeight = 0))
            val gap = FireSpec.EDGE.toPx()
            val head = (top + FireSpec.HEADER).toPx()
            val low = c.maxHeight + (under - line).toPx()
            // below the header; only a menu that is too high for that reaches over it, so it doesn't have to scroll
            val from = if (pl.height <= low - head) head else top.toPx() + gap
            val at = firePopupPlace(item?.translate(-origin), androidx.compose.ui.geometry.Size(pl.width.toFloat(), pl.height.toFloat()), androidx.compose.ui.geometry.Rect(gap, from, c.maxWidth - gap, low), gap)
            layout(c.maxWidth, c.maxHeight) { pl.place(at.x.toInt(), at.y.toInt()) }
        }
        if (small) {
            FirePopupMenu(
                p.fire, place.heightIn(max = screen.height - top - line - FireSpec.EDGE).testTag("menu-x").then(inside), animate = LocalAnim.current,
            ) {
                when (dlg) {
                    is Dlg.GameMenu -> GameMenu(vm, dlg)
                    is Dlg.PlatformMenu -> PlatformMenu(vm, dlg.systemId)
                    is Dlg.AppMenu -> AppMenuDialog(vm, dlg.app)
                    else -> {}
                }
            }
            return@CompositionLocalProvider
        }
        // on a square screen they stand in the middle, on the same line; on a phone held upright in the middle of the screen
        val onLine = dlg is Dlg.GamePart && !popup && !upright()
        Column(
            (if (popup) place.width(w) else (if (onLine) Modifier.align(Alignment.BottomCenter).offset(y = under - line) else Modifier).padding(horizontal = FireSpec.EDGE).widthIn(max = if (dlg is Dlg.Cover) 720.dp else if (dlg is Dlg.TwoFolders || (dlg is Dlg.Info && dlg.body.length > LONG_TEXT)) FireDialogSpec.WIDE else FireDialogSpec.MAX_WIDTH).fillMaxWidth())
                .heightIn(max = if (popup || onLine) screen.height - top - line - FireSpec.EDGE else screen.height - 16.dp - LocalTopInset.current * 2 - if (hints != null) FireSpec.BAR else 0.dp)
                .then(if (isGlass(dlg)) Modifier.fireFloat(p.fire, shape, animate = LocalAnim.current) else Modifier.clip(shape).fireSolid(p.fire, shape)).then(if (dlg is Dlg.GamePart) Modifier.testTag("part") else Modifier).then(inside).padding(if (popup) 10.dp else 22.dp),
        ) {
            when (dlg) {
                is Dlg.GameMenu, is Dlg.PlatformMenu, is Dlg.AppMenu -> {}
                is Dlg.GamePart -> GamePart(vm, dlg)
                is Dlg.Keys -> KeysDialog(vm, dlg)
                is Dlg.NotifAccess -> NotifAccessDialog(vm)
                is Dlg.Cover -> CoverDialog(vm, dlg.game)
                is Dlg.FileAccess -> FileAccessDialog(vm)
                is Dlg.Confirm -> ConfirmDialog(vm, dlg)
                is Dlg.Emulator -> EmulatorDialog(vm, dlg)
                is Dlg.AddSystem -> AddSystemDialog(vm)
                is Dlg.CreateFolder -> CreateFolderDialog(vm)
                is Dlg.TwoFolders -> TwoFoldersDialog(vm)
                is Dlg.ReplaceOptions -> ReplaceOptionsDialog(vm)
                is Dlg.ReplacePlatforms -> ReplacePlatformsDialog(vm, dlg)
                is Dlg.MatchSticks -> MatchSticksDialog(vm)
                is Dlg.InstallEmulator -> InstallEmulatorDialog(vm, dlg.emulatorId)
                is Dlg.SetupSystem -> SetupSystemDialog(vm, dlg.systemId)
                is Dlg.Info -> if (dlg.title == AppViewModel.LEARN_CONFIRM_TITLE) ConfirmButtonWindow(vm, dlg) else InfoDialog(vm, dlg)
                is Dlg.Tour, is Dlg.QamTour, is Dlg.Tip, is Dlg.Update, is Dlg.Changes, is Dlg.View, is Dlg.Text, is Dlg.Licences, is Dlg.About, is Dlg.Slider, is Dlg.AddPcGame -> {}
                is Dlg.EmuDetail -> EmuDetailDialog(vm, dlg.emulatorId)
                is Dlg.LaunchMethod -> LaunchMethodDialog(vm, dlg)
                is Dlg.LaunchHelp -> LaunchHelpDialog(vm, dlg)
                is Dlg.Pick -> PickDialog(vm, dlg)
                is Dlg.AddApps -> AddAppsDialog(vm)
                is Dlg.Work -> WorkDialog(vm)
            }
        }
      }
      }
      }
      // bright on the dimmed layer, which covers the bar too
      if (hints != null) WindowBar(vm, hints, Modifier.align(Alignment.BottomCenter))
    }
}

/**
 * Whether a window is glass with "See-through menus": it only offers a list to choose one thing from, and has no buttons. The menus and "View" are the kit's and know it themselves. Everything
 * else stays solid, and so does a list that replaces something, brings something in or restores.
 */
internal fun isGlass(d: Dlg): Boolean = when (d) {
    is Dlg.GamePart -> true
    is Dlg.Pick -> !d.solid
    is Dlg.LaunchMethod -> !d.solid
    else -> false
}

/**
 * The hints of the window that is open now. Null for the artwork of a game, which covers the bar, and where the bar stays as it is: without a window, for the Start menu and the menu on X, for what is a page or a
 * tour with a bar of its own, in the setup (it has no bar), and where no hints show at all.
 */
@Composable
internal fun windowHints(vm: AppViewModel): List<Pair<String, String>>? =
    if (!LocalShowsHints.current || !ownBar(vm)) null else when (val d = vm.dialog) {
        // the pictures need the height: this window lies over the bar, and has no hints there
        is Dlg.Cover -> null
        // the next press only tells which button confirms
        is Dlg.Info -> if (d.title == AppViewModel.LEARN_CONFIRM_TITLE) emptyList() else listOf("A" to "Close")
        is Dlg.About, is Dlg.Changes -> listOf("A" to "Close")
        // nothing is left to add, so "Close" is all there is
        is Dlg.AddSystem -> if (freeSystems(vm).isEmpty()) listOf("A" to "Close") else listOf("A" to "Select", "B" to "Back")
        is Dlg.Slider -> fireSliderHints(SliderBar.focused).map { it.key to it.label }
        is Dlg.Work -> if (vm.stoppable) listOf("A" to "Select", "B" to "Back") else listOf("A" to "Close")
        // B takes back what was done here: the new platform goes again, the lights get their old colour
        is Dlg.SetupSystem, is Dlg.MatchSticks -> listOfNotNull(if (LastFocus.readOnly) null else "A" to "Select", "B" to "Cancel")
        // several can be chosen: Start does the same as Done
        is Dlg.AddApps, is Dlg.ReplacePlatforms -> if (d is Dlg.AddApps && freeApps(vm).isEmpty()) listOf("A" to "Close") else listOf("A" to "Select", "B" to "Cancel", "Start" to "Done")
        else -> listOfNotNull(if (LastFocus.readOnly) null else "A" to "Select", "B" to "Back")
    }

/** Whether the bar of the window for a value has the focus, for its hints. */
internal object SliderBar { var focused by mutableStateOf(true) }

/** From here on a text is a long one, and its window the wider one. */
private const val LONG_TEXT = 240

/** Whether the window that is open now takes the bar over, see [windowHints]. */
internal fun ownBar(vm: AppViewModel): Boolean = vm.current !is app.hearth.home.Screen.FirstRun && when (val d = vm.dialog) {
    // the menu on X leaves the page's bar as it is, as the Start menu does
    null, is Dlg.GameMenu, is Dlg.PlatformMenu, is Dlg.AppMenu, is Dlg.Tour, is Dlg.QamTour, is Dlg.Tip, is Dlg.Text, is Dlg.Licences, is Dlg.AddPcGame -> false
    is Dlg.Pick -> !d.menu
    else -> true
}

/** The bar under an open window, in the place of the page's or the quick menu's, which draw nothing meanwhile ([LocalBarCovered]). */
@Composable
private fun WindowBar(vm: AppViewModel, hints: List<Pair<String, String>>, modifier: Modifier) {
    // in the quick menu the hints stand left of its tabs
    val beside = if (vm.qamUp && !LocalCompact.current) 60.dp else 0.dp
    Box(
        // what lies under it does nothing now
        modifier.fillMaxWidth().height(FireSpec.BAR).pointerInput(Unit) { detectTapGestures { } }.padding(LocalCameraSides.current).padding(end = beside),
    ) { HintBar(hints, page = false, confirm = if (hints.singleOrNull()?.first == "A") ({ vm.back(); Unit }) else null) }
}

private fun addPcGame(vm: AppViewModel) = Dlg.Text("Add a PC game", "", note = "Its title and its Steam app id: Title,12345") { v ->
    val title = v.substringBefore(',').trim()
    val id = v.substringAfter(',', "").trim()
    if (title.isBlank() || id.toIntOrNull() == null) vm.fail("Write it as Title,12345") else vm.addPcGame(title, id)
}

@Composable
internal fun DTitle(text: String, /** What it is about, as a quiet line below it. */ of: String? = null) {
    Label(text, Modifier.padding(bottom = if (of == null) 10.dp else 0.dp), FireType.DIALOG_TITLE, weight = FontWeight.SemiBold, maxLines = 2)
    if (of != null) SubLabel(of, Modifier.padding(bottom = 10.dp), FireType.SMALL, 1)
}

/**
 * What stands between a dialog's title and its buttons. The buttons always keep their full height: this gets what they leave, scrolls when that
 * is not enough, and fades out softly where it goes on. [room] is kept clear around it, for what grows and glows.
 */
@Composable
private fun ColumnScope.DBody(gap: androidx.compose.ui.unit.Dp = 0.dp, room: androidx.compose.ui.unit.Dp = 0.dp, content: @Composable ColumnScope.(androidx.compose.foundation.ScrollState) -> Unit) {
    val scroll = rememberScrollState()
    Airy { Column(Modifier.weight(1f, fill = false).fireListFade(scroll).verticalScroll(scroll).padding(room), verticalArrangement = Arrangement.spacedBy(gap)) { content(scroll) } }
}

/** The same for a list that only draws what is on screen. */
@Composable
private fun ColumnScope.DLazy(
    state: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(), gap: androidx.compose.ui.unit.Dp = 0.dp,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) = Airy { LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().fireListFade(state), state, verticalArrangement = Arrangement.spacedBy(gap), content = content) }

/** The rows of a menu, see the kit's [FireMenuRows]. */
@Composable
private fun ColumnScope.MenuList(count: Int, row: @Composable (Int) -> Unit) {
    val scroll = rememberScrollState()
    Airy { FireMenuRows(count, scroll = scroll) { i -> Ends(i == 0, i == count - 1, plain = scroll) { row(i) } } }
}

/** The name of the game or app over its small menu. */
@Composable
private fun MenuTitle(text: String, /** A quiet line below it. */ of: String? = null) = Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)) {
    Label(text, size = FireType.MENU_TITLE, weight = FontWeight.SemiBold, maxLines = 2)
    if (of != null) SubLabel(of, size = FireType.SMALL, maxLines = 1)
}

/** What goes on behind the small sign: all of it, how far it is, and "Stop" where it can be stopped. It closes by itself when the work is over. */
@Composable
private fun ColumnScope.WorkDialog(vm: AppViewModel) {
    val fr = rememberAutoFocus()
    val work = workNow(vm)
    // between two parts of the same work there is a moment without any
    LaunchedEffect(work == null) { if (work == null) { kotlinx.coroutines.delay(700); if (vm.dialog == Dlg.Work) vm.dialog = null } }
    val last = remember { arrayOf(work) }
    if (work != null) last[0] = work
    val w = last[0] ?: return
    DTitle(w.title)
    DBody { FireDownloading(w.share, LocalPal.current.fire, false, Modifier.fillMaxWidth(), LocalAnim.current) { Label(w.detail, size = FireType.ROW, maxLines = 2) } }
    Spacer(Modifier.height(16.dp))
    DButtons {
        if (vm.stoppable) CButton("Stop", { vm.dialog = null; vm.stopFetch() })
        CButton("Close", { vm.dialog = null }, Modifier.focusRequester(fr))
    }
}

/** The buttons of a dialog, at the bottom right as everywhere in Firelight. Their order, and which one has the focus, stay each dialog's own. */
@Composable
private fun DButtons(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically, content = content)

@Composable
private fun ColumnScope.AppMenuDialog(vm: AppViewModel, a: AppInfo) {
    val fr = rememberAutoFocus()
    MenuTitle(a.label)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SettingRow("Open", modifier = Modifier.focusRequester(fr)) { vm.dialog = null; vm.openApp(a.pkg) }
        SettingRow("Uninstall", if (vm.canUninstallSilently) "Removes the app and its data" else "Android asks once more before it removes the app") {
            vm.dialog = Dlg.Confirm("Uninstall " + a.label + "?", "The app and its data are removed from this device.", yes = "Uninstall") { app.hearth.home.Sounds.play(FireSound.Back); vm.uninstallApp(a.pkg) }
        }
        SettingRow("App info", "Permissions, storage and defaults in Android settings") { vm.dialog = null; vm.openAppInfo(a.pkg) }
        SettingRow("Close") { app.hearth.home.Sounds.play(FireSound.Back); vm.dialog = null }
    }
}

/** A row of a menu: its icon, its name, and what it is set to. */
private class MenuRow(val name: String, val icon: List<String>, val sub: String? = null, val value: String? = null, val dot: Boolean? = null, /** The "›" of a row that opens a choice. */ val opens: Boolean = false, val act: () -> Unit)

/** The rows of a menu, with [of] (the game's name) as a quiet line below the title. The focus starts on the row called [at], else on the first one; [press] hears which row was pressed. */
@Composable
private fun ColumnScope.MenuRows(title: String, rows: List<MenuRow>, at: String? = null, of: String? = null, press: (String) -> Unit = {}) {
    val fr = rememberAutoFocus()
    val first = remember { rows.indexOfFirst { it.name == at }.coerceAtLeast(0) }
    MenuTitle(title, of)
    MenuList(rows.size) { i ->
        val r = rows[i]
        androidx.compose.runtime.key(r.name) {
            SettingRow(r.name, r.sub, r.value, if (i == first) Modifier.focusRequester(fr) else Modifier, icon = r.icon, dot = r.dot, opens = r.opens) { press(r.name); r.act() }
        }
    }
}

/** What is about how a game starts. Each only where it applies: with one alone, that row stands in the menu itself. */
@Composable
private fun playRows(vm: AppViewModel, g: GameEntry): List<MenuRow> {
    val d by vm.data.collectAsState()
    val m = d.meta[g.id]
    val emu = vm.emulatorFor(g)
    val isApp = g.systemId == "android"
    return buildList {
        if (!isApp && d.settings.perGameEmulator) add(MenuRow("Emulator", FireIcons.chip, if (m?.emulatorId != null) null else if (vm.makerOf(g) != null) "The app that made it" else "Platform default", emu?.name, opens = true) { vm.dialog = Dlg.Emulator(g.systemId, g.id) })
        if (!isApp) add(MenuRow("Launch method", FireIcons.openWith, "If it does not start", vm.methodOf(g).label, opens = true) { vm.dialog = Dlg.LaunchMethod(g, g.systemId) })
        if (emu != null && (emu.kind == LaunchKind.LEARNED || emu.kind == LaunchKind.SHORTCUT)) add(MenuRow("Pin a launch shortcut", FireIcons.bookmark, if (m?.learned != null) "Already saved" else "Opens the emulator so you can pin one for this game") { vm.teachShortcut(g) })
    }
}

/** X, or holding, on a game. */
@Composable
private fun ColumnScope.GameMenu(vm: AppViewModel, dlg: Dlg.GameMenu) {
    val d by vm.data.collectAsState()
    // it can have got another name, and it can have left the list
    val g = vm.gameById(dlg.game.id) ?: dlg.game
    val m = d.meta[g.id]
    val isApp = g.systemId == "android"
    val how = playRows(vm, g)
    val about = m?.summary
    val plays = m?.plays ?: 0
    MenuRows(g.title, buildList {
        add(MenuRow("Play", FireIcons.play) { vm.leaveWindows(); vm.play(g) })
        add(MenuRow("Favorite", Icons.star, value = if (m?.favorite == true) "On" else "Off", dot = m?.favorite == true) { vm.toggleFavorite(g) })
        if (how.size == 1) addAll(how)
        else if (how.isNotEmpty()) add(MenuRow("How it plays", FireIcons.pad, value = vm.emulatorFor(g)?.name) { vm.dialog = Dlg.GamePart(dlg, how = true) })
        add(MenuRow(ARTWORK_AND_DETAILS, FireIcons.image) { vm.dialog = Dlg.GamePart(dlg, how = false) })
        // the "More" link on the game page can only be tapped, so the controller gets the same text here
        if (!about.isNullOrBlank()) add(MenuRow("Description", FireIcons.page) { vm.dialog = Dlg.Info(g.title, about) })
        if (plays > 0) add(MenuRow("Reset times played", FireIcons.restart, value = plays.toString()) {
            vm.dialog = Dlg.Confirm("Reset times played?", "\"" + g.title + "\" starts again at zero. It stays in Recent and keeps its artwork and settings.", true, yes = "Reset") { vm.resetPlays(g) }
        })
        if (isApp) add(MenuRow("Remove from Android", FireIcons.hide, "The app stays installed") { app.hearth.home.Sounds.play(FireSound.Back); vm.removeAndroidApp(g); vm.dialog = null })
        else add(MenuRow(if (m?.hidden == true) "Show again" else "Hide this game", if (m?.hidden == true) Icons.eye else FireIcons.hide) { if (m?.hidden != true) app.hearth.home.Sounds.play(FireSound.Back); vm.setHidden(g, m?.hidden != true); vm.dialog = null })
    }, dlg.at) { dlg.at = it }
}

/** "How it plays" and "Artwork and details". B goes back to the menu, and everything that opens from here comes back here. */
@Composable
private fun ColumnScope.GamePart(vm: AppViewModel, dlg: Dlg.GamePart) {
    val d by vm.data.collectAsState()
    val g = vm.gameById(dlg.menu.game.id) ?: dlg.menu.game
    val rows = if (dlg.how) playRows(vm, g) else listOf(
        MenuRow("Change artwork", FireIcons.image, "Cover, background and logo", opens = true) { vm.dialog = Dlg.Cover(g) },
        MenuRow("Download again", FireIcons.download, "Replaces artwork, details or both", opens = true) { vm.askAgain(g.title, vm.mine(g)) { what -> vm.getAgain(g, what) } },
        MenuRow("Change name", FireIcons.rename, if (d.meta[g.id]?.titleOverride != null) "Your own name. Clear it to undo" else "The right name finds better artwork") {
            val orig = d.games[g.systemId].orEmpty().find { it.id == g.id }?.title ?: g.title
            vm.dialog = Dlg.Text("Name of the game", g.title, note = "Empty restores \"$orig\"") { v -> vm.renameGame(g, v) }
        },
    )
    MenuRows(if (dlg.how) "How it plays" else ARTWORK_AND_DETAILS, rows, dlg.at, g.title) { dlg.at = it }
}

/** X, or holding, on a platform on Home. */
@Composable
private fun ColumnScope.PlatformMenu(vm: AppViewModel, id: String) {
    val sys = vm.systemCfg(id)
    if (sys == null) { LaunchedEffect(Unit) { vm.dialog = null }; return }
    MenuRows(sys.name, listOf(
        MenuRow("Open", FireIcons.folder) { vm.dialog = null; vm.open(app.hearth.home.Screen.Games(id)) },
        // the installed apps are picked, not looked for
        if (id == "android") MenuRow("Add apps", Icons.plus) { vm.dialog = Dlg.AddApps }
        else MenuRow(LOOK_FOR_GAMES, FireIcons.lookForGames) { vm.dialog = null; vm.rescanSystem(id) },
        MenuRow("Get missing artwork", FireIcons.image) { vm.dialog = null; vm.getMissingArt(id) },
        MenuRow(PLATFORM_SETTINGS, Icons.platform) { vm.dialog = null; vm.open(app.hearth.home.Screen.SystemEdit(id)) },
    ))
}

/** Every account and key for artwork and details. */
@Composable
private fun ColumnScope.KeysDialog(vm: AppViewModel, dlg: Dlg.Keys) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val rows = keyRows(vm, d.settings)
    val first = remember { rows.indexOfFirst { it.title == dlg.at }.coerceAtLeast(0) }
    DTitle(KEYS)
    DBody(gap = 2.dp) { scroll ->
        rows.forEachIndexed { i, r -> Ends(i == 0, i == rows.lastIndex, plain = scroll) { SettingRow(r.title, r.sub, r.state, if (i == first) Modifier.focusRequester(fr) else Modifier, lit = r.lit) { dlg.at = r.title; r.edit() } } }
        SubLabel("Used for both artwork and details. Libretro needs no key. Keys stay on this device and are left out of backups unless you allow it.", Modifier.padding(horizontal = 16.dp, vertical = 9.dp), FireType.BODY, 6)
    }
    Spacer(Modifier.height(10.dp))
    DButtons { CButton("Close", { vm.dialog = null }) }
}

/** Why Hearth needs to read all files, before Android's own page opens. */
@Composable
private fun ColumnScope.FileAccessDialog(vm: AppViewModel) {
    val fr = rememberAutoFocus()
    DTitle("All files access")
    DBody { SubLabel("Hearth reads your games and keeps its backups in the Hearth folder. Nothing is uploaded. Android asks for it on a page of its own.", size = FireType.ROW, maxLines = 30) }
    Spacer(Modifier.height(16.dp))
    DButtons {
        CButton("Not now", { vm.dialog = null })
        CButton("Continue", { vm.dialog = null; vm.requestStorageAccess() }, Modifier.focusRequester(fr), primary = true)
    }
}

/** What Android asks for before Hearth can show notifications. */
@Composable
private fun ColumnScope.NotifAccessDialog(vm: AppViewModel) {
    val ctx = LocalContext.current
    val fr = rememberAutoFocus()
    fun go(i: android.content.Intent) { runCatching { ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    DTitle(NOTIF_ACCESS)
    DBody(gap = 10.dp) {
        SubLabel("Hearth only reads them to show them here. Nothing is stored or sent anywhere.", size = FireType.BODY, maxLines = 3)
        StepCard(1, "Allow restricted settings", "Android 13 and newer block this for apps that are not from Google Play. In App info, open the three-dot menu.", "App info", Modifier.focusRequester(fr)) {
            go(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + ctx.packageName)))
        }
        StepCard(2, "Turn on Hearth", "Under Notification access, switch Hearth on.", "Open") { go(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }
    Spacer(Modifier.height(14.dp))
    DButtons { CButton("Close", { vm.dialog = null }) }
}

internal const val ARTWORK_AND_DETAILS = "Artwork and details"
internal const val KEYS = "Accounts and keys"
internal const val NOTIF_ACCESS = "Notification access"

@Composable
private fun StepCard(n: Int, title: String, text: String, button: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.fire.text.copy(alpha = 0.06f)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Label(n.toString(), Modifier.padding(horizontal = 6.dp), FireType.MENU_TITLE, p.accent, FontWeight.SemiBold)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Label(title, size = FireType.BODY, weight = FontWeight.SemiBold)
            Label(text, size = FireType.CAPS, color = p.sub, maxLines = 4)
        }
        CButton(button, onClick, modifier)
    }
}

@Composable
private fun ColumnScope.LaunchMethodDialog(vm: AppViewModel, m: Dlg.LaunchMethod) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val g = m.game
    val list = if (g != null) vm.variantsFor(g) else vm.variantsForSystem(m.systemId)
    val cur = if (g != null) d.meta[g.id]?.launchVariant else vm.systemCfg(m.systemId)?.launchVariant
    val curId = list.find { it.id == cur }?.id ?: list.first().id
    DTitle(if (g != null) "Launch method for this game" else "Launch method for this platform")
    SubLabel(
        if (g != null) "If the game only opens the emulator, try another method. Picking one starts the game right away." else "Used for every game of this platform unless a game has its own.",
        size = FireType.BODY, maxLines = 3,
    )
    Spacer(Modifier.height(8.dp))
    // the focus starts on the one that is set now
    val own = g != null && cur == null
    val at = remember { if (own) 0 else list.indexOfFirst { it.id == curId }.coerceAtLeast(0) + (if (g != null) 1 else 0) }
    val state = androidx.compose.foundation.lazy.rememberLazyListState((at - 2).coerceAtLeast(0))
    DLazy(state) {
        if (g != null) item { Ends(true, false, state) { SettingRow("Use the platform's method", ember = own, modifier = if (at == 0) Modifier.focusRequester(fr) else Modifier) { vm.setGameVariant(g, null); vm.dialog = null } } }
        itemsIndexed(list, key = { _, v -> v.id }) { i, v ->
            val n = i + if (g != null) 1 else 0
            Ends(n == 0, i == list.lastIndex, state) { SettingRow(v.label, v.hint, ember = curId == v.id && !own, modifier = if (n == at) Modifier.focusRequester(fr) else Modifier) {
                // it starts the game, so nothing waits behind it
                if (g != null) { vm.leaveWindows(); vm.setGameVariant(g, v.id); vm.play(g, v.id) } else {
                    vm.dialog = null; vm.setSystemVariant(m.systemId, v.id); vm.say("Saved: " + v.label) }
            } }
        }
    }
}

/** The drop-down list: the current entry has the focus, A picks, B closes. */
@Composable
private fun ColumnScope.PickDialog(vm: AppViewModel, pick: Dlg.Pick) {
    val fr = rememberAutoFocus()
    if (!pick.menu) DTitle(pick.title, pick.of)
    val at = pick.selected.coerceIn(0, pick.options.lastIndex.coerceAtLeast(0))
    val row = @Composable { i: Int ->
        SettingRow(pick.options[i], pick.subs?.getOrNull(i), if (pick.selected < 0) pick.values?.getOrNull(i) else null, if (i == at) Modifier.focusRequester(fr) else Modifier, icon = pick.icons?.getOrNull(i), ember = if (pick.selected < 0) null else i == pick.selected) {
            pick.next?.let { vm.focusAfterDialog(it) }
            vm.dialog = null
            pick.onPick(i)
        }
    }
    if (pick.menu) MenuList(pick.options.size) { row(it) } else {
        // the chosen one is there from the start, also far down a long list
        val state = androidx.compose.foundation.lazy.rememberLazyListState((at - 2).coerceAtLeast(0))
        DLazy(state, gap = 2.dp) { items(pick.options.size) { Ends(it == 0, it == pick.options.lastIndex, state) { row(it) } } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.LaunchHelpDialog(vm: AppViewModel, h: Dlg.LaunchHelp) {
    val fr = rememberAutoFocus()
    DTitle(app.hearth.home.NOT_STARTED)
    DBody {
        SubLabel(h.message, size = FireType.ROW, maxLines = 10)
        Spacer(Modifier.height(6.dp))
        SubLabel("Method tried: " + h.method, size = FireType.BODY, maxLines = 2)
    }
    Spacer(Modifier.height(14.dp))
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CButton("Close", { vm.dialog = null })
        CButton("Choose method", { vm.dialog = Dlg.LaunchMethod(h.game, h.game.systemId, solid = true) })
        CButton("Try next method", { vm.tryNextMethod(h.game) }, Modifier.focusRequester(fr), primary = true)
    }
}

@Composable
private fun ColumnScope.ConfirmDialog(vm: AppViewModel, c: Dlg.Confirm) {
    val fr = rememberAutoFocus()
    DTitle(c.title)
    DBody { SubLabel(c.message, size = FireType.ROW, maxLines = 30) }
    Spacer(Modifier.height(16.dp))
    DButtons {
        // starts on the main action; on Cancel when something is lost or has to be read first
        val main = !c.danger && !c.careful
        CButton(c.no, { vm.dialog = null }, if (main) Modifier else Modifier.focusRequester(fr))
        HButton({ vm.dialog = null; c.action() }, if (main) Modifier.focusRequester(fr) else Modifier, label = c.yes, size = 44.dp, kind = if (c.red) BtnKind.Red else if (c.danger) BtnKind.Danger else BtnKind.Primary)
    }
}

/** The kit's dialog for a new version. It draws its own card, so it stands beside the others. The focus starts on Update. */
@Composable
private fun UpdateDialog(vm: AppViewModel, inside: Modifier) {
    val u = vm.update
    if (u == null) { LaunchedEffect(Unit) { vm.dialog = null }; return }
    val fr = rememberAutoFocus()
    val notes = remember(u) { fireUpdateNotes(u.notes) }
    var later by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf(false) }
    FireUpdateDialog(
        vm.updateRow(), notes, LocalPal.current.fire, inside, laterFocused = later, updateFocused = update,
        laterModifier = Modifier.testTag(buttonTag(44.dp, "quiet")).kitItem({ later = it }) { app.hearth.home.Sounds.play(FireSound.Back); vm.dialog = null },
        updateModifier = Modifier.testTag(buttonTag(44.dp, "accent")).focusRequester(fr).kitItem({ update = it }) { vm.dialog = null; vm.installUpdate() },
        animate = LocalAnim.current,
    )
}

/** "What changed" in the kit's dialog. Up and down scroll the points from Close, which keeps the focus. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun ChangesDialog(vm: AppViewModel, inside: Modifier) {
    val fr = remember { FocusRequester() }
    CloseTakesFocus(fr)
    val notes = remember { vm.whatChanged() }
    val scroll = rememberScrollState()
    val glide = rememberGlide(scroll)
    var close by remember { mutableStateOf(false) }
    FireChangesDialog(
        "Hearth", vm.installed, notes, LocalPal.current.fire, inside, closeFocused = close,
        closeModifier = Modifier.testTag(buttonTag(44.dp, "quiet")).focusRequester(fr).onPreviewKeyEvent(glide).kitItem({ close = it }) { app.hearth.home.Sounds.play(FireSound.Back); vm.dialog = null },
        animate = LocalAnim.current, scroll = scroll,
    )
}

@Composable
private fun ColumnScope.InfoDialog(vm: AppViewModel, i: Dlg.Info) {
    androidx.compose.runtime.key(i) { LongText(vm, i.title, listOf(i.body), FireType.ROW) }
}

/** The kit's window "About Hearth". Up and down scroll it from Close, which keeps the focus. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun AboutDialog(vm: AppViewModel, inside: Modifier) {
    val fr = remember { FocusRequester() }
    CloseTakesFocus(fr)
    val scroll = rememberScrollState()
    FireAboutDialog(
        FireApp.Hearth, vm.installed, "A game launcher and home app. It brings no games, firmware or keys: bring your own files.", LocalPal.current.fire, inside, scroll = scroll,
    ) { CButton("Close", { vm.dialog = null }, Modifier.focusRequester(fr).onPreviewKeyEvent(rememberGlide(scroll))) }
}

/** Opened by touch, the Close button cannot take the focus until Android leaves touch mode; without it the D-pad would not scroll. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun CloseTakesFocus(fr: FocusRequester) {
    val inputMode = androidx.compose.ui.platform.LocalInputModeManager.current
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(80)
        runCatching { inputMode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
        runCatching { fr.requestFocus() }
    }
}

/**
 * Waits for the button that confirms. A and B are both the answer, so nothing here has the focus: "Cancel" is for a finger, and Start is the same with a
 * controller (see MainActivity). The window holds the focus without showing it, or the page behind would get it and the D-pad would walk there.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun ColumnScope.ConfirmButtonWindow(vm: AppViewModel, d: Dlg.Info) {
    val inputMode = androidx.compose.ui.platform.LocalInputModeManager.current
    // as every window does, so that the focus can go back to what opened it, also after a finger opened it
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(80); runCatching { inputMode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) } }
    Box(Modifier.testTag("holds-focus").focusable()) { Column { DTitle(d.title) } }
    SubLabel(d.body, size = FireType.ROW, maxLines = 3)
    Spacer(Modifier.height(16.dp))
    DButtons { CButton("Cancel", { vm.dialog = null }, Modifier.focusProperties { canFocus = false }) }
}

/** Moves a text by so much: every press adds to it and the text glides there, so a held button scrolls evenly. With the animations off it jumps. */
@Composable
internal fun rememberGlider(list: androidx.compose.foundation.gestures.ScrollableState): (Float) -> Unit {
    val anim = LocalAnim.current
    val steps = remember { kotlinx.coroutines.channels.Channel<Float>(kotlinx.coroutines.channels.Channel.UNLIMITED) }
    LaunchedEffect(anim, list) {
        for (first in steps) {
            var left = first
            while (left != 0f) {
                androidx.compose.runtime.withFrameNanos { }
                while (true) left += steps.tryReceive().getOrNull() ?: break
                val move = if (!anim || (left > -2f && left < 2f)) left else left * 0.35f
                left = if (list.dispatchRawDelta(move) == 0f) 0f else left - move
            }
        }
    }
    return remember(steps) { { by: Float -> steps.trySend(by); Unit } }
}

/** D-pad up and down for a text that scrolls while the focus stays on its button. */
@Composable
private fun rememberGlide(list: androidx.compose.foundation.gestures.ScrollableState): (androidx.compose.ui.input.key.KeyEvent) -> Boolean = scrollKeys(rememberGlider(list))
@Composable
internal fun scrollKeys(glide: (Float) -> Unit): (androidx.compose.ui.input.key.KeyEvent) -> Boolean {
    val step = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.toPx() }
    return { e ->
        val up = e.key == androidx.compose.ui.input.key.Key.DirectionUp
        val down = e.key == androidx.compose.ui.input.key.Key.DirectionDown
        if ((up || down) && e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) { app.hearth.home.Sounds.silent(); glide(if (down) step else -step) }
        up || down
    }
}

/**
 * A title, a text of any length and Close. Only the text scrolls: by touch, or with D-pad up and down,
 * which move it from the Close button, so the focus never has to leave that button.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun ColumnScope.LongText(vm: AppViewModel, title: String, blocks: List<String>, size: androidx.compose.ui.unit.TextUnit) {
    val fr = remember { FocusRequester() }
    CloseTakesFocus(fr)
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val glide = rememberGlide(list)
    DTitle(title)
    DLazy(list) {
        itemsIndexed(blocks) { i, b -> SubLabel(b, Modifier.padding(bottom = if (i < blocks.lastIndex) 14.dp else 0.dp), size, Int.MAX_VALUE) }
    }
    Spacer(Modifier.height(16.dp))
    DButtons { CButton(
        "Close", { vm.dialog = null },
        Modifier.focusRequester(fr).onPreviewKeyEvent(glide),
    ) }
}

@Composable
private fun ColumnScope.EmulatorDialog(vm: AppViewModel, e: Dlg.Emulator) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val rec = vm.emulatorsFor(e.systemId)
    val rest = vm.allEmulators().filter { a -> rec.none { it.id == a.id } }
    val current = if (e.gameId != null) d.meta[e.gameId]?.emulatorId else vm.systemCfg(e.systemId)?.emulatorId
    fun pick(id: String?) {
        if (e.gameId != null) {
            vm.editMeta(e.gameId) { it.copy(emulatorId = id) }
        } else if (id != null) {
            // the old launch command belonged to the old emulator
            vm.updateSystem(e.systemId) { it.copy(emulatorId = id, customLaunch = null) }
        }
        vm.dialog = null
    }
    DTitle(if (e.gameId != null) "Emulator for this game" else "Emulator for this platform")
    val game = e.gameId != null
    val all = rec + rest
    // the focus starts on the one that is set now. The heading over the others counts as an entry of the list too
    val at = remember { val i = all.indexOfFirst { it.id == current }; if (i < 0) (if (game) -1 else 0) else i }
    val from = at + (if (game) 1 else 0) + (if (at >= rec.size) 1 else 0)
    val state = androidx.compose.foundation.lazy.rememberLazyListState((from - 2).coerceAtLeast(0))
    DLazy(state) {
        if (e.gameId != null) item { Ends(true, false, state) { SettingRow(if (vm.gameById(e.gameId)?.let { vm.makerOf(it) } != null) "Use the app that made it" else "Use the platform's emulator", ember = current == null, modifier = if (at < 0) Modifier.focusRequester(fr) else Modifier) { pick(null) } } }
        itemsIndexed(rec, key = { _, it -> it.id }) { i, emu -> Ends(!game && i == 0, i == all.lastIndex, state) { EmuRow(vm, emu, current, if (i == at) Modifier.focusRequester(fr) else Modifier) { pick(emu.id) } } }
        if (rest.isNotEmpty()) item { SectionTitle("Other emulators") }
        itemsIndexed(rest, key = { _, it -> "r" + it.id }) { i, emu -> Ends(!game && rec.isEmpty() && i == 0, i == rest.lastIndex, state) { EmuRow(vm, emu, current, if (rec.size + i == at) Modifier.focusRequester(fr) else Modifier) { pick(emu.id) } } }
    }
}

@Composable
private fun EmuRow(vm: AppViewModel, emu: EmulatorDef, current: String?, modifier: Modifier = Modifier, onPick: () -> Unit) {
    val installed = vm.isInstalled(emu)
    Row(verticalAlignment = Alignment.CenterVertically) {
        SettingRow(emu.name, if (installed) "Installed" else "Not installed", ember = current == emu.id, modifier = Modifier.weight(1f).then(modifier), onClick = onPick)
        if (!installed) {
            Spacer(Modifier.width(8.dp))
            EmuGetAction(vm, emu)
        }
    }
}

/** How to get an emulator that is not installed: its official GitHub release first, else Google Play, else a note that it is manual. */
@Composable
fun EmuGetAction(vm: AppViewModel, emu: EmulatorDef, /** The main action of a dialog. */ main: Boolean = false, modifier: Modifier = Modifier) {
    val kind = if (main) BtnKind.Primary else BtnKind.Normal
    val size = if (main) 44.dp else 40.dp
    val src = app.hearth.home.Installer.sources[emu.id]
    when {
        src?.repo != null -> HButton({ vm.dialog = Dlg.InstallEmulator(emu.id) }, modifier, label = "Install", size = size, kind = kind)
        src?.play != null -> HButton({ vm.openPlay(src.play) }, modifier, label = "Google Play", size = size, kind = kind)
        else -> Pill("Must be manually installed")
    }
}

/** Where an emulator can be had, in a few words, for its row and its details. */
internal fun emuSourceText(id: String): String? {
    val src = app.hearth.home.Installer.sources[id]
    return when {
        src?.repo != null && src.play != null -> "GitHub or Google Play"
        src?.repo != null -> "GitHub"
        src?.play != null -> "Google Play"
        else -> null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.EmuDetailDialog(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val e = vm.allEmulators().find { it.id == id }
    if (e == null) { vm.dialog = null; return }
    val installed = vm.isInstalled(e)
    val fr = rememberAutoFocus()
    var showCmd by remember { mutableStateOf(false) }
    DTitle(e.name)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Pill(if (installed) "Installed" else "Not installed", installed)
        if (!e.verified && e.spec != null) Pill("Launch command unverified")
    }
    Spacer(Modifier.height(10.dp))
    DBody {
        val about = if (e.custom) "A custom emulator you added yourself." else app.hearth.home.Catalog.descriptions[e.id] ?: "An emulator."
        SubLabel(about, size = FireType.BODY, maxLines = 8)
        val plays = e.systems.mapNotNull { vm.systemCfg(it)?.name }.take(8)
        if (plays.isNotEmpty() && !e.id.startsWith("retroarch")) SubLabel("Plays: " + plays.joinToString(", "), Modifier.padding(top = 8.dp), FireType.BODY, 4)
        val from = emuSourceText(e.id)
        if (!installed && from != null) SubLabel("Get it from: $from", Modifier.padding(top = 8.dp), FireType.BODY, 2)
        if (e.spec != null) {
            SettingRow("Launch command", null, if (showCmd) "Hide" else "Show", Modifier.padding(top = 10.dp)) { showCmd = !showCmd }
            if (showCmd) SubLabel(app.hearth.home.LaunchEngine.specToCommand(e.spec!!), Modifier.padding(top = 6.dp, start = 4.dp), FireType.SMALL, 12)
        }
    }
    Spacer(Modifier.height(14.dp))
    DButtons {
        // the focus starts on what gets it; without a source there is only Close
        val get = !installed && emuSourceText(e.id) != null
        CButton("Close", { vm.dialog = null }, if (get) Modifier else Modifier.focusRequester(fr))
        if (!installed) EmuGetAction(vm, e, main = true, modifier = if (get) Modifier.focusRequester(fr) else Modifier)
    }
}

/** Shows what will be downloaded, from where, before anything is installed. */
@Composable
private fun ColumnScope.InstallEmulatorDialog(vm: AppViewModel, id: String) {
    val emu = vm.allEmulators().find { it.id == id }
    val repo = app.hearth.home.Installer.sources[id]?.repo
    val prefix = app.hearth.home.Installer.sources[id]?.assetPrefix
    val fr = rememberAutoFocus()
    var state by remember { mutableStateOf<Result<app.hearth.home.EmuRelease>?>(null) }
    var tries by remember { mutableIntStateOf(0) }
    var details by remember { mutableStateOf(false) }
    LaunchedEffect(id, tries) {
        if (repo != null) state = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { app.hearth.home.Installer.release(repo, prefix) } }
    }
    if (emu == null || repo == null) { vm.dialog = null; return }
    DTitle("Install " + emu.name)
    SubLabel("Hearth downloads the app from the project's official release page on GitHub (github.com/" + repo + ") over HTTPS. Android asks you to confirm the install.", size = FireType.BODY, maxLines = 4)
    Spacer(Modifier.height(8.dp))
    val r = state
    when {
        r == null -> SubLabel("Looking for the latest release…", size = FireType.BODY)
        r.isFailure -> {
            SubLabel("GitHub did not answer. Check the internet connection and try again.", size = FireType.BODY, maxLines = 3)
            if (details) SubLabel(r.exceptionOrNull()?.message ?: "No details", Modifier.padding(top = 6.dp), FireType.SMALL, 6)
            val play = app.hearth.home.Installer.sources[id]?.play
            if (play != null) {
                Spacer(Modifier.height(6.dp))
                SubLabel("Google Play can install it instead.", size = FireType.BODY)
                Spacer(Modifier.height(6.dp))
                CButton("Open Google Play", { vm.leaveWindows(); vm.openPlay(play) })
            }
        }
        else -> {
            val rel = r.getOrNull()!!
            SubLabel("Latest release: " + rel.tag + if (rel.assets.size > 1) ". This release has several files, choose one." else "", size = FireType.BODY, maxLines = 2)
            DLazy {
                itemsIndexed(rel.assets) { i, a ->
                    val mb = if (a.size > 0) String.format("%.0f MB", a.size / (1024.0 * 1024.0)) else null
                    SettingRow(a.name, null, mb, if (i == 0) Modifier.focusRequester(fr) else Modifier) { vm.installFromRelease(emu, rel, a) }
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    DButtons {
        val failed = state?.isFailure == true
        if (failed && !details) CButton("Details", { details = true })
        // one button that stays, so the focus doesn't get lost when the answer comes
        CButton("Cancel", { vm.dialog = null }, if (state?.isSuccess != true) Modifier.focusRequester(fr) else Modifier)
        if (failed) CButton("Try again", { details = false; state = null; tries++ }, primary = true)
    }
}

/** First-run: makes Hearth/Roms with one empty folder per platform, on the SD card or on internal storage. Sets up no platforms or emulators. */
@Composable
private fun ColumnScope.CreateFolderDialog(vm: AppViewModel) {
    val fr = rememberAutoFocus()
    val choices = remember { vm.storageChoices() }
    var sel by remember { mutableStateOf(0) }
    DTitle("Create a Hearth folder")
    DBody {
        SubLabel("Hearth makes one empty folder for each platform. Existing folders stay as they are. Nothing is copied or deleted, and no platforms or emulators are set up yet.", size = FireType.BODY, maxLines = 3)
        Spacer(Modifier.height(6.dp))
        choices.forEachIndexed { i, (label, path) ->
            SettingRow(label, path, ember = sel == i, modifier = if (i == 0) Modifier.focusRequester(fr) else Modifier) { sel = i }
        }
        Spacer(Modifier.height(4.dp))
        SubLabel("Folders: " + Catalog.systems.joinToString(", ") { it.folders.first() }, size = FireType.CAPS, maxLines = 3)
    }
    Spacer(Modifier.height(10.dp))
    DButtons {
        CButton("Cancel", { vm.dialog = null })
        CButton("Create folders", {
            vm.dialog = null
            vm.createHearthFolders(choices[sel].second)
                .onSuccess { n -> if (n > 0) vm.say("Created $n folders. Copy your games in") else vm.tell("The folders already exist") }
                .onFailure { vm.failed("Could not create the folders. Choose another storage", "folders", it) }
        }, primary = true)
    }
}

/** Hearth found more than one Hearth folder. It asks which one to keep and what happens to the games in the other one; it never chooses by itself. */
@Composable
private fun ColumnScope.TwoFoldersDialog(vm: AppViewModel) {
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    val places = remember { app.hearth.home.Suite.find() }
    var infos by remember { mutableStateOf<Map<String, app.hearth.home.Suite.Info>>(emptyMap()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        for (pl in places) { val i = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.hearth.home.Suite.info(pl) }; infos = infos + (pl.dir.path to i) }
    }
    var keep by remember { mutableStateOf<String?>(null) }
    var how by remember { mutableStateOf(AppViewModel.Merge.COPY) }
    fun words(pl: app.hearth.home.Suite.Place): String {
        val i = infos[pl.dir.path] ?: return "Counting the games…"
        if (i.count == 0) return "No games yet"
        val names = i.platforms.take(2).joinToString(", ") + if (i.platforms.size > 2) " and " + (i.platforms.size - 2) + " more" else ""
        return names + "\n" + app.hearth.home.counted(i.count, "game") + " · " + vm.sizeText(i.bytes)
    }
    DTitle(if (places.size == 2) "Two Hearth folders found" else places.size.toString() + " Hearth folders found")
    DBody {
        SubLabel("Which one do you want to keep using? All your Hearth apps will use it.", size = FireType.BODY, maxLines = 2)
        Spacer(Modifier.height(12.dp))
        @Composable
        fun Card(i: Int, m: Modifier) {
            val pl = places[i]
            FocusBox({ keep = pl.dir.path }, (if (i == 0) m.focusRequester(fr) else m).heightIn(min = 84.dp), RoundedCornerShape(FireSpec.ROW_RADIUS), background = p.btn, contentAlignment = Alignment.CenterStart) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.padding(top = 7.dp)) { FireEmberDot(keep == pl.dir.path, LocalPal.current.fire) }
                    Column { Label(pl.label, size = FireType.ROW, weight = FontWeight.SemiBold); SubLabel(words(pl), size = FireType.BODY, maxLines = 2) }
                }
            }
        }
        if (LocalCompact.current) places.indices.forEach { i -> if (i > 0) Spacer(Modifier.height(12.dp)); Card(i, Modifier.fillMaxWidth()) }
        else places.indices.chunked(2).forEach { r -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { r.forEach { i -> Card(i, Modifier.weight(1f)) } } }
        val others = places.filter { it.dir.path != keep }
        val kept = places.find { it.dir.path == keep }
        if (kept != null) {
            val n = others.mapNotNull { infos[it.dir.path]?.count }.sum()
            SectionTitle("And the " + (if (n > 0) app.hearth.home.counted(n, "game") else "games") + " on " + (if (others.size == 1) others[0].at else "the others") + "?")
            SettingRow("Copy what is missing", "Nothing is overwritten. The other folder stays as it is", ember = how == AppViewModel.Merge.COPY) { how = AppViewModel.Merge.COPY }
            SettingRow("Move them", "The same, but each file is removed there once its copy is checked", ember = how == AppViewModel.Merge.MOVE) { how = AppViewModel.Merge.MOVE }
            SettingRow("Leave them there", "Hearth then shows only the games on " + kept.at, ember = how == AppViewModel.Merge.LEAVE) { how = AppViewModel.Merge.LEAVE }
        }
    }
    Spacer(Modifier.height(12.dp))
    DButtons {
        CButton("Not now", { vm.laterSuite() })
        HButton({ keep?.let { k -> vm.holding { vm.keepSuite(File(k), places.filter { it.dir.path != k }.map { it.dir }, how) } } }, label = "Continue", size = 44.dp, kind = BtnKind.Primary, enabled = keep != null)
    }
}

/** Step 1 of replacing artwork and details: what to replace, and whether the player's own pictures are included. */
@Composable
private fun ColumnScope.ReplaceOptionsDialog(vm: AppViewModel) {
    val fr = rememberAutoFocus()
    var what by remember { mutableStateOf(2) }
    var mine by remember { mutableStateOf(false) }
    DTitle("Replace artwork and details")
    DBody {
        SubLabel("Gets them again and swaps them for the ones Hearth has now.", size = FireType.BODY, maxLines = 3)
        Spacer(Modifier.height(8.dp))
        Segmented(listOf("Artwork", "Details", "Both"), what, { what = it }, focus = fr)
        Spacer(Modifier.height(6.dp))
        SettingRow("Also replace artwork I chose myself", "Off: pictures you picked or uploaded stay as they are", ember = mine) { mine = !mine }
    }
    Spacer(Modifier.height(10.dp))
    DButtons {
        CButton("Cancel", { vm.dialog = null })
        CButton("Choose platforms", { vm.dialog = Dlg.ReplacePlatforms(what, mine) }, primary = true)
    }
}

/** Step 2: the platforms that are set up, each with a checkbox. Nothing is ticked at first. */
@Composable
private fun ColumnScope.ReplacePlatformsDialog(vm: AppViewModel, dlg: Dlg.ReplacePlatforms) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val systems = d.systems
    var picked by remember { mutableStateOf(setOf<String>()) }
    DTitle("Choose platforms")
    SettingRow("Select all", ember = systems.isNotEmpty() && picked.size == systems.size, modifier = Modifier.focusRequester(fr)) {
        picked = if (picked.size == systems.size) emptySet() else systems.map { it.id }.toSet()
    }
    DLazy {
        items(systems.size) { i ->
            val s = systems[i]
            val n = d.games[s.id]?.size ?: 0
            SettingRow(s.name, app.hearth.home.counted(n, "game"), ember = s.id in picked) { picked = if (s.id in picked) picked - s.id else picked + s.id }
        }
    }
    Spacer(Modifier.height(10.dp))
    ChosenButtons(vm, picked.size) {
        val ids = systems.map { it.id }.filter { it in picked }
        vm.dialog = null
        vm.replaceLibrary(ids, dlg.what, dlg.includeMine)
    }
}

/** Under a list where several can be chosen: how many are, Cancel and Done. Start does the same as Done. With nothing chosen there is nothing to do. */
@Composable
private fun ChosenButtons(vm: AppViewModel, count: Int, done: () -> Unit) {
    val now by androidx.compose.runtime.rememberUpdatedState(if (count > 0) done else null)
    LaunchedEffect(Unit) { app.hearth.home.InputBus.events.collect { if (it == app.hearth.home.Pad.START) now?.let { go -> app.hearth.home.Sounds.tap(FireSound.Select) { go() } } } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        SubLabel("$count selected", Modifier.weight(1f), FireType.BODY, 1)
        CButton("Cancel", { vm.dialog = null })
        HButton({ done() }, label = "Done", size = 44.dp, kind = BtnKind.Primary, enabled = count > 0)
    }
}

/** The kit's window for a value. The focus starts on the bar: left and right change it, A is Done. Cancel, B and a tap beside it bring the old value back. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun SliderDialog(vm: AppViewModel, d: Dlg.Slider, inside: Modifier) {
    val fr = rememberAutoFocus()
    var v by remember { mutableIntStateOf(d.value) }
    fun put(n: Int) { v = n; d.live?.invoke(n) }
    androidx.compose.runtime.DisposableEffect(Unit) { SliderBar.focused = true; onDispose { d.live?.invoke(null) } }
    var bar by remember { mutableStateOf(false) }
    var cancel by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    fun keep() { vm.dialog = null; d.onSave(v) }
    FireSliderDialog(
        d.title, v, d.min, d.max, d.step, fireSliderWord(v, d.unit), LocalPal.current.fire, inside,
        barFocused = bar, cancelFocused = cancel, doneFocused = done,
        barModifier = Modifier.testTag("slider").onPreviewKeyEvent { e ->
            val left = e.key == androidx.compose.ui.input.key.Key.DirectionLeft
            val right = e.key == androidx.compose.ui.input.key.Key.DirectionRight
            if (!left && !right) return@onPreviewKeyEvent false
            if (e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) { val n = (v + if (right) d.step else -d.step).coerceIn(d.min, d.max); val moved = n != v; put(n); app.hearth.home.Sounds.step(moved) }
            true
        }.focusRequester(fr).kitItem({ bar = it; if (it) SliderBar.focused = true }, finger = false) { keep() },
        cancelModifier = Modifier.testTag(buttonTag(44.dp, "quiet")).kitItem({ cancel = it; if (it) SliderBar.focused = false }) { app.hearth.home.Sounds.play(FireSound.Back); vm.dialog = null },
        doneModifier = Modifier.testTag(buttonTag(44.dp, "accent")).kitItem({ done = it; if (it) SliderBar.focused = false }) { keep() },
        animate = LocalAnim.current,
        // a finger makes no steps one could hear, so one sound plays when it lets go
        onSlide = { put(it) }, onLetGo = { app.hearth.home.Sounds.play(FireSound.Select) },
    )
}

/** Red, green and blue of the right stick's light, until it looks like the left one. Both are white while the window is open. */
@Composable
private fun ColumnScope.MatchSticksDialog(vm: AppViewModel) {
    val fr = rememberAutoFocus()
    var t by remember { mutableStateOf(vm.data.value.settings.stickTune) }
    fun put(n: StickTune) { if (n != t) { t = n; vm.tryStick(n) } }
    LaunchedEffect(Unit) { vm.tryStick(t) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { vm.tryStick(null) } }
    Label("Match the sticks", Modifier.padding(bottom = 4.dp), FireType.CARD_TITLE, weight = FontWeight.SemiBold)
    SubLabel("Both sticks are white now. Change the right one until it looks like the left.", Modifier.padding(bottom = 8.dp), FireType.SMALL, 2)
    MiddleSlider("Red", t.red, Modifier.focusRequester(fr)) { put(t.copy(red = it)) }
    MiddleSlider("Green", t.green) { put(t.copy(green = it)) }
    MiddleSlider("Blue", t.blue) { put(t.copy(blue = it)) }
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        CButton("Reset", { put(StickTune()) })
        Spacer(Modifier.weight(1f))
        CButton("Cancel", { vm.dialog = null })
        CButton("Done", { vm.saveStick(t); vm.dialog = null }, primary = true)
    }
}

/** One value that goes from the middle to both sides. Left and right change it, a finger can drag. */
@Composable
private fun MiddleSlider(name: String, value: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    val p = LocalPal.current
    val most = StickTune.MOST; val step = StickTune.STEP
    // the finger's gestures outlive a change of the value
    val v by androidx.compose.runtime.rememberUpdatedState(value)
    val put by androidx.compose.runtime.rememberUpdatedState(onChange)
    fun at(x: Float, width: Int) = put(Math.round(((x / width).coerceIn(0f, 1f) * 2 - 1) * most / step) * step)
    FocusBox(
        {}, modifier.fillMaxWidth().heightIn(min = 44.dp).onPreviewKeyEvent { e ->
            val left = e.key == androidx.compose.ui.input.key.Key.DirectionLeft
            val right = e.key == androidx.compose.ui.input.key.Key.DirectionRight
            if (!left && !right) return@onPreviewKeyEvent false
            if (e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) { val n = (v + if (right) step else -step).coerceIn(-most, most); val moved = n != v; put(n); app.hearth.home.Sounds.step(moved) }
            true
        },
        RoundedCornerShape(50), readOnly = true, contentAlignment = Alignment.CenterStart,
    ) {
        val ink = LocalPal.current
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Label(name, Modifier.width(62.dp), FireType.BODY, weight = FontWeight.Medium)
            androidx.compose.foundation.Canvas(
                Modifier.weight(1f).height(36.dp)
                    .pointerInput(Unit) { detectTapGestures { o -> at(o.x, size.width); app.hearth.home.Sounds.play(FireSound.Select) } }
                    .pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { app.hearth.home.Sounds.play(FireSound.Select) }) { change, _ -> at(change.position.x, size.width) } },
            ) {
                val h = 8.dp.toPx(); val top = (size.height - h) / 2; val r = androidx.compose.ui.geometry.CornerRadius(h / 2)
                val mid = size.width / 2; val x = mid + mid * value / most
                drawRoundRect(ink.sub.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(0f, top), androidx.compose.ui.geometry.Size(size.width, h), r)
                if (value != 0) drawRoundRect(p.fire.accent, androidx.compose.ui.geometry.Offset(minOf(mid, x), top), androidx.compose.ui.geometry.Size(kotlin.math.abs(x - mid), h), r)
                val line = 2.dp.toPx(); val lh = 15.dp.toPx()
                drawRoundRect(ink.text.copy(alpha = 0.6f), androidx.compose.ui.geometry.Offset(mid - line / 2, (size.height - lh) / 2), androidx.compose.ui.geometry.Size(line, lh), androidx.compose.ui.geometry.CornerRadius(line / 2))
            }
            Box(Modifier.width(58.dp), contentAlignment = Alignment.CenterEnd) { Label(if (value == 0) "0" else (if (value > 0) "+" else "\u2212") + kotlin.math.abs(value) + "%", size = FireType.BODY, weight = FontWeight.Medium) }
        }
    }
}

@Composable
private fun ColumnScope.AddSystemDialog(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val free = remember(d.systems) { freeSystems(vm) }
    DTitle("Add a platform")
    if (free.isEmpty()) {
        SubLabel("Every platform is already added.")
        Spacer(Modifier.height(16.dp))
        DButtons { CButton("Close", { vm.dialog = null }, Modifier.focusRequester(fr)) }
        return
    }
    // grouped by maker (A to Z, "Other" last), platforms A to Z inside each group
    val groups = free.groupBy { Catalog.maker(it) }.toSortedMap(compareBy<String>({ it == "Other" }, { it }))
    val lastId = groups.values.last().last().id
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    DLazy(state) {
        var first = true
        groups.forEach { (maker, list) ->
            item(key = "h-$maker") { SectionTitle(maker) }
            list.forEach { s ->
                val top = first
                first = false
                item(key = s.id) {
                    Ends(top, s.id == lastId, state) {
                        SettingRow(s.name, if (s.id == "android") "Installed apps you pick, no folder needed" else s.exts.take(5).joinToString(" ") { "." + it }, modifier = if (top) Modifier.focusRequester(fr) else Modifier) { vm.addSystem(s); vm.dialog = Dlg.SetupSystem(s.id) }
                    }
                }
            }
        }
    }
}

/** The platforms that are not there yet, A to Z. */
private fun freeSystems(vm: AppViewModel) = vm.data.value.systems.let { have -> Catalog.systems.filter { s -> have.none { it.id == s.id } }.sortedBy { it.name.lowercase() } }

@Composable
private fun ColumnScope.AndroidSetupDialog(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    DTitle("Set up Android")
    DBody {
        SubLabel("Apps you add here show up like games. A press on one opens the app. There is no folder and no emulator to choose.", size = FireType.BODY, maxLines = 4)
        Spacer(Modifier.height(8.dp))
        SettingRow("Add apps", "Choose installed apps", d.games["android"].orEmpty().size.toString(), Modifier.focusRequester(fr)) { vm.dialog = Dlg.AddApps }
    }
    Spacer(Modifier.height(10.dp))
    DButtons {
        CButton("Cancel", { vm.cancelSetup(id) })
        CButton("Done", { vm.finishSetup(id) }, primary = true)
    }
}

/** The installed apps that are not in the platform Android yet. */
private fun freeApps(vm: AppViewModel, have: Set<String> = vm.data.value.games["android"].orEmpty().mapNotNull { it.extra }.toSet()) = vm.apps.filter { it.pkg !in have }

@Composable
private fun ColumnScope.AddAppsDialog(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.refreshApps() }
    val have = d.games["android"].orEmpty().mapNotNull { it.extra }.toSet()
    val free = freeApps(vm, have)
    // the list is read anew when the window opens: what had the focus can be gone then
    LaunchedEffect(free.isEmpty()) { kotlinx.coroutines.delay(60); runCatching { fr.requestFocus() } }
    val chosen = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    DTitle("Add apps")
    if (free.isEmpty()) SubLabel("Every installed app is already added.")
    DLazy {
        itemsIndexed(free, key = { _, a -> a.pkg }) { i, a ->
            val on = a.pkg in chosen
            SettingRow(a.label, ember = on, modifier = if (i == 0) Modifier.focusRequester(fr) else Modifier) { if (on) chosen.remove(a.pkg) else chosen.add(a.pkg) }
        }
    }
    Spacer(Modifier.height(10.dp))
    if (free.isEmpty()) DButtons { CButton("Close", { vm.dialog = null }, Modifier.focusRequester(fr)) }
    else ChosenButtons(vm, free.count { it.pkg in chosen }) { val add = free.filter { it.pkg in chosen }; vm.dialog = null; vm.addAndroidApps(add) }
}

/**
 * Shown right after a platform is added: pick the folder of its games and the emulator in one place.
 * Done keeps the platform and starts fetching artwork, Cancel (or B) forgets it again.
 */
@Composable
private fun ColumnScope.SetupSystemDialog(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val sys = d.systems.find { it.id == id }
    if (sys == null) { vm.dialog = null; return }
    if (id == "android") { AndroidSetupDialog(vm, id); return }
    val rec = vm.emulatorsFor(id)
    val isPc = id == "pc"
    val folderOk = sys.folder.isNotBlank() && java.io.File(sys.folder).let { it.isDirectory && it.canRead() }
    DTitle("Set up " + sys.name)
    DLazy {
        item { SectionTitle("Cover shape") }
        item {
            val shapes = app.hearth.home.COVER_SHAPES
            DropRow(vm, "Cover shape", "Usually 2:3. You can change it later", shapes, shapes.indexOf(sys.artRatio).coerceAtLeast(0), solid = true) { i -> vm.updateSystem(id) { it.copy(artRatio = shapes[i]) } }
        }
        item { SectionTitle(if (isPc) "GameNative export folder" else "Where are the games?") }
        item {
            SettingRow(
                if (sys.folder.isBlank()) "Choose a folder" else sys.folder,
                if (isPc) "The folder GameNative's frontend export writes to" else if (folderOk) "Folder found. Press to change it." else "Pick the folder that holds the " + sys.name + " games",
                modifier = Modifier.focusRequester(fr), ember = if (folderOk) true else null,
            ) {
                vm.pickFolder?.invoke { path ->
                    vm.updateSystem(id) { it.copy(folder = path) }
                    vm.rescanSystem(id)
                }
            }
        }
        item { SectionTitle("Emulator") }
        items(rec, key = { it.id }) { emu ->
            EmuRow(vm, emu, sys.emulatorId) { vm.updateSystem(id) { it.copy(emulatorId = emu.id, customLaunch = null) } }
        }
        item { SettingRow("More emulators", "Show every emulator Hearth knows") { vm.dialog = Dlg.Emulator(id, null) } }
    }
    Spacer(Modifier.height(6.dp))
    SubLabel("Done keeps it and gets its artwork.", size = FireType.CAPS, maxLines = 1)
    Spacer(Modifier.height(6.dp))
    DButtons {
        CButton("Cancel", { vm.cancelSetup(id) })
        CButton("Done", { vm.finishSetup(id) }, primary = true)
    }
}


@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ColumnScope.CoverDialog(vm: AppViewModel, g: GameEntry) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val scrapers = Scrapers.all
    var tab by remember { mutableStateOf(d.settings.scraper.coerceIn(0, scrapers.size - 1)) }
    // what the game has now, then 1 cover, 2 wide cover, 3 background, 4 logo
    var page by remember { mutableStateOf(0) }
    // A on a picture of "In use" opens its tab, and the focus goes there with it
    var opened by remember { mutableStateOf(false) }
    val kinds = listOf("cover", "wide", "hero", "logo")
    val names = listOf("Cover", "Wide cover", "Background", "Logo")
    val fr = rememberAutoFocus()
    // the window stays open after a choice, so all four kinds can be set in one go
    androidx.compose.runtime.DisposableEffect(g.id) { vm.openArtWindow(); onDispose { vm.closeArtWindow(g.id) } }
    val m = d.meta[g.id]
    fun fileOfKind(k: String) = vm.artPath(m, k)?.takeIf { File(it).exists() }
    val cover = vm.systemCfg(g.systemId)?.artRatio ?: "3:4"
    // the lists that were already asked for, and the pictures this game had while the window is open
    val results = remember { androidx.compose.runtime.mutableStateMapOf<String, Result<List<CoverCandidate>>>() }
    val had = remember { androidx.compose.runtime.mutableStateMapOf<String, List<String>>() }

    DTitle("Artwork for " + g.title)
    // L1 and R1 switch the tabs from anywhere in the window, round and round. The focus waits on the new tab until its first picture is there,
    // and goes there, unless the player has moved it in the meantime
    val tabFrs = remember { List(names.size + 1) { FocusRequester() } }
    val firstFr = remember { FocusRequester() }
    var tabFocus by remember { mutableStateOf(-1) }
    var waits by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        app.hearth.home.InputBus.events.collect { pad ->
            if (vm.dialog is Dlg.Cover && (pad == app.hearth.home.Pad.L1 || pad == app.hearth.home.Pad.R1)) {
                val to = (page + if (pad == app.hearth.home.Pad.R1) 1 else names.size) % (names.size + 1)
                app.hearth.home.Sounds.play(FireSound.Tab)
                // first the tab, so the focus is never on a picture that goes away. By touch nothing takes it, and nothing has to wait
                runCatching { tabFrs[to].requestFocus() }
                opened = false
                waits = tabFocus == to
                page = to
            }
        }
    }
    val ready = page == 0 || results["$tab-" + kinds[page - 1]] != null
    LaunchedEffect(page, tab, ready, waits) {
        if (waits && ready) {
            kotlinx.coroutines.delay(40)
            if (tabFocus == page) { app.hearth.home.Sounds.hush(); runCatching { firstFr.requestFocus() } }
            waits = false
        }
    }
    val badges = LocalShowsHints.current
    // the badge itself is smaller than its area to tap: the row starts that much further left, so the badge stands in line with the title
    Row(if (badges) Modifier.offset(x = (FireSpec.HINT_KEY_COMPACT - FireSpec.HINT_KEY) / 2) else Modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (badges) HintKey("L1", false, dim = true)
        Segmented(
            listOf("In use") + names, page, { if (it != page) app.hearth.home.Sounds.play(FireSound.Tab); page = it }, Modifier.weight(1f, fill = false), focus = fr, lit = listOf(null) + kinds.map { fileOfKind(it) != null },
            entry = { i -> Modifier.focusRequester(tabFrs[i]).onFocusChanged { if (it.isFocused) tabFocus = i else if (tabFocus == i) tabFocus = -1 } },
        )
        if (badges) HintKey("R1", false, dim = true)
    }
    LaunchedEffect(page) { if (opened) { opened = false; kotlinx.coroutines.delay(40); runCatching { fr.requestFocus() } } }
    if (page == 0) {
        InUse(names, kinds.map { fileOfKind(it) }, cover, firstFr) { i -> app.hearth.home.Sounds.play(FireSound.Tab); opened = true; page = i + 1 }
        Spacer(Modifier.height(4.dp))
        DButtons { CButton("Done", { vm.dialog = null }, primary = true) }
        return
    }
    val artKind = kinds[page - 1]
    val ratio = if (page == 1) cover else "16:9"
    val key = "$tab-$artKind"
    LaunchedEffect(key) {
        if (!results.containsKey(key)) results[key] = vm.testCandidates?.let { Result.success(it(artKind)) } ?: if (page == 1) vm.fetchCovers(g, scrapers[tab]) else vm.fetchArtCandidates(g, scrapers[tab], artKind)
    }
    val current = fileOfKind(artKind)
    fun codeOf(f: String?) = f?.let { m?.artFrom?.get(File(it).name) }
    val code = codeOf(current)
    LaunchedEffect(artKind, current) { if (current != null && current !in had[artKind].orEmpty()) had[artKind] = had[artKind].orEmpty() + current }
    Spacer(Modifier.height(6.dp))
    Segmented(scrapers.map { it.name }, tab, { if (it != tab) app.hearth.home.Sounds.play(FireSound.Tab); tab = it })
    Spacer(Modifier.height(4.dp))
    // the picture in use stands first, whatever the source. It is settled when this list opens, so nothing jumps after a choice
    val lead = remember(key) { current }
    val leadCode = remember(key) { code }
    val r = results[key]
    val found = r?.getOrNull().orEmpty()
    // it is not in the list a second time
    val all = remember(found, leadCode) { if (leadCode == null) found else found.filter { vm.artCode(it.url) != leadCode } }
    val message = when {
        r == null -> "Searching " + scrapers[tab].name + "…"
        r.isFailure -> if (r.exceptionOrNull()?.message == "No API key") "Add your " + scrapers[tab].name + " API key in Settings, Artwork." else scrapers[tab].name + " did not answer. Check the internet connection, or choose another source."
        found.isEmpty() -> if (page == 1) "No covers found for this title." else "Nothing found here. SteamGridDB has the most wide pictures and logos."
        else -> null
    }
    // what the source said, only behind "Details"
    val raw = r?.exceptionOrNull()?.message?.takeIf { it != "No API key" }
    var details by remember(key) { mutableStateOf(false) }
    val codes = remember(all) { all.map { vm.artCode(it.url) } }
    val own = (listOfNotNull(lead) + had[artKind].orEmpty().filterIndexed { i, f ->
        val c = codeOf(f)
        // the one from before the window opened, uploads and the one in use; what was tried in between is still in its own source
        f != lead && (c == null || c !in codes) && (i == 0 || c == null || f == current)
    }).filter { File(it).exists() }
    var shown by remember(key) { mutableStateOf(10) }
    // the picture that was picked last gets the focus when more are loaded, so the controller keeps its place
    var focusIdx by remember(key) { mutableStateOf(-1) }
    val visible = all.take(shown)
    val gridState = remember(key) { androidx.compose.foundation.lazy.grid.LazyGridState() }
    // the new pictures start below the old ones, out of view: scroll to the first one so it is built and can take the focus
    val anim = LocalAnim.current
    LaunchedEffect(focusIdx) { if (focusIdx >= 0) runCatching { val to = own.size + focusIdx; if (anim) gridState.animateScrollToItem(to) else gridState.scrollToItem(to) } }
    @Composable
    fun Tile(model: Any, name: String, picked: Boolean, saving: Boolean, req: FocusRequester?, act: () -> Unit) {
        FocusBox(act, if (req != null) Modifier.focusRequester(req) else Modifier, plain = true) {
            FirePictureTile(p.fire, LocalItemFocused.current, picked, Modifier.fillMaxWidth().aspectRatioFor(ratio), if (saving) "Saving…" else null, animate = LocalAnim.current) {
                AsyncImage(model = model, contentDescription = if (picked) "$name, in use" else name, contentScale = if (artKind == "logo") ContentScale.Fit else ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
    }
    Airy {
    // as high as there is room; the buttons below always stay in view
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f, fill = false)) {
    val wide = maxWidth - FireSpec.EDGE * 2
    // a whole row always stands clear of the soft ends, with the edge of its focus: where the height is not enough for that, the pictures get smaller
    val most = (maxHeight - FireSpec.LIST_AIR * 2).coerceAtLeast(48.dp) * ratioValue(ratio)
    fun columns(w: androidx.compose.ui.unit.Dp) = (wide + FireSpec.GAP) / (w + FireSpec.GAP)
    val usual = columns(coverColumn(ratio, 100.dp, 140.dp, 190.dp)).toInt()
    LazyVerticalGrid(
        GridCells.Fixed(maxOf(1, usual, kotlin.math.ceil(columns(most)).toInt())),
        Modifier.fireListFade(gridState), state = gridState,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(FireSpec.EDGE),
        horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
    ) {
        items(own.size, key = { own[it] }) { i ->
            val f = own[i]
            Tile(File(f), "Picture set before", f == current, false, if (i == 0) firstFr else null) { vm.savingArt = null; if (f != current) vm.useArt(g, artKind, f) else vm.keepArt(g, artKind) }
        }
        itemsIndexed(visible, key = { i, c -> i.toString() + c.url }) { i, c ->
            val itemFr = remember { FocusRequester() }
            if (i == focusIdx) LaunchedEffect(focusIdx, shown) {
                kotlinx.coroutines.delay(60)
                if (runCatching { itemFr.requestFocus() }.isSuccess) focusIdx = -1
            }
            val picked = code != null && codes.getOrNull(i) == code
            Tile(c.thumb, "Picture " + (i + 1), picked, vm.savingArt == artKind to c.url, if (i == 0 && own.isEmpty()) firstFr else itemFr) { if (!picked) vm.chooseArt(g, artKind, c.url) else { vm.savingArt = null; vm.keepArt(g, artKind) } }
        }
        if (message != null) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
            Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SubLabel(message, size = FireType.ROW, maxLines = 3)
                if (raw != null) { if (details) SubLabel(raw, size = FireType.SMALL, maxLines = 6) else CButton("Details", { details = true }) }
            }
        }
        if (shown < all.size) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { CButton("Load more", { focusIdx = shown; shown += 10 }) }
    }
    }
    }
    Spacer(Modifier.height(4.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        CButton("Upload my own", { vm.pickImage?.invoke { uri -> if (artKind == "cover") vm.setCoverFromUri(g, uri) else vm.setArtFromUri(g, uri, artKind) } })
        // it stays in its place without a picture, so the focus does not get lost
        HButton({ app.hearth.home.Sounds.play(FireSound.Back); vm.savingArt = null; if (artKind == "cover") vm.clearCover(g) else vm.clearArt(g, artKind) }, label = "Remove", size = 44.dp, enabled = current != null)
        Spacer(Modifier.weight(1f))
        CButton("Done", { vm.dialog = null }, primary = true)
    }
}

/** What the game has now: cover, wide cover, background and logo side by side, two by two held upright. A opens the tab of that kind. */
@Composable
private fun ColumnScope.InUse(names: List<String>, files: List<String?>, cover: String, first: FocusRequester, open: (Int) -> Unit) {
    val p = LocalPal.current
    @Composable
    fun One(i: Int, modifier: Modifier, ratio: String) = Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val f = files[i]
        FocusBox({ open(i) }, (if (i == 0) Modifier.focusRequester(first) else Modifier).fillMaxWidth(), plain = true) {
            FirePictureTile(p.fire, LocalItemFocused.current, false, Modifier.fillMaxWidth().aspectRatioFor(ratio), animate = LocalAnim.current) {
                if (f != null) AsyncImage(model = File(f), contentDescription = names[i], contentScale = if (i == 3) ContentScale.Fit else ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Box(
                    Modifier.fillMaxSize().background(p.solid).drawBehind {
                        val w = 1.5.dp.toPx()
                        drawRoundRect(
                            p.sub.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(w / 2, w / 2), androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                            androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()), androidx.compose.ui.graphics.drawscope.Stroke(w, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                        )
                    },
                    contentAlignment = Alignment.Center,
                ) { SubLabel("None yet", size = FireType.BODY, maxLines = 1) }
            }
        }
        Label(names[i], size = FireType.BODY, weight = FontWeight.Medium)
    }
    val wide = ratioValue("16:9")
    DBody(gap = FireSpec.GAP, room = FireSpec.EDGE) {
        if (upright()) {
            Row(horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalAlignment = Alignment.Bottom) { One(0, Modifier.weight(1f), cover); One(3, Modifier.weight(1f), "16:9") }
            Row(horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalAlignment = Alignment.Bottom) { One(1, Modifier.weight(1f), "16:9"); One(2, Modifier.weight(1f), "16:9") }
        } else Row(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalAlignment = Alignment.Bottom) {
            // the cover is higher than the flat ones, as on the shelf
            One(0, Modifier.weight((ratioValue(cover) * 1.8f).coerceIn(0.9f, 1.8f)), cover)
            for (i in 1..3) One(i, Modifier.weight(wide), "16:9")
        }
    }
}

private fun Modifier.aspectRatioFor(r: String): Modifier = this.then(Modifier.aspectRatio(ratioValue(r)))
