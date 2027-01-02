package app.hearth.home.ui

import app.hearth.home.ui.firelight.fireCameraSides
import app.hearth.home.ui.firelight.rememberFireCamera
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsets
import app.hearth.home.ui.firelight.fireSolid
import app.hearth.home.ui.firelight.FireStarting
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.FireMessage
import app.hearth.home.ui.firelight.FireLoadingLine
import app.hearth.home.ui.firelight.FireDownloading
import app.hearth.home.ui.firelight.FireEmberDot
import app.hearth.home.ui.firelight.FireBackdrop
import app.hearth.home.ui.firelight.FireApp
import app.hearth.home.ui.firelight.FireControllerMode
import app.hearth.home.ui.firelight.fireControllerInUse
import app.hearth.home.ui.firelight.fireShowsHints
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.hearth.home.Sounds
import app.hearth.home.AppData
import app.hearth.home.AppViewModel
import app.hearth.home.BuildConfig
import app.hearth.home.Screen
import coil.compose.AsyncImage
import java.io.File
import app.hearth.home.ui.firelight.FireType
import androidx.compose.ui.unit.sp

/** Android's start screen for [mode]: dark brown, black on AMOLED, light with a dark logo on Light. */
internal fun startTheme(mode: app.hearth.home.ThemeMode): Int = when (mode) {
    app.hearth.home.ThemeMode.LIGHT -> app.hearth.home.R.style.Theme_Hearth_StartLight
    app.hearth.home.ThemeMode.DARK -> app.hearth.home.R.style.Theme_Hearth
    app.hearth.home.ThemeMode.AMOLED -> app.hearth.home.R.style.Theme_Hearth_StartAmoled
    app.hearth.home.ThemeMode.SYSTEM -> app.hearth.home.R.style.Theme_Hearth_StartFollow
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val ctxPack = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(d.settings.iconPack) { app.hearth.home.IconPacks.use(ctxPack, d.settings.iconPack) }
    val actCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(d.settings.keepAwake) {
        var c: android.content.Context = actCtx
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        (c as? android.app.Activity)?.window?.let { w ->
            if (d.settings.keepAwake) w.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    // Android shows this screen before Hearth runs, so it is told now for the next start
    LaunchedEffect(d.settings.theme) {
        var c: android.content.Context = actCtx
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        runCatching { (c as? android.app.Activity)?.splashScreen?.setSplashScreenTheme(startTheme(d.settings.theme)) }
    }
    // tells the Starting screen when another app has taken over the display (see AppViewModel.hostStopped)
    val lifeOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifeOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { vm.hostFront = true; vm.readAnimations() }
            if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) vm.hostFront = false
            if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) vm.hostStopped = true
            if (e == androidx.lifecycle.Lifecycle.Event.ON_START) { val back = vm.hostStopped; vm.hostStopped = false; if (back) vm.cameBack() }
        }
        lifeOwner.lifecycle.addObserver(obs)
        onDispose { lifeOwner.lifecycle.removeObserver(obs) }
    }
    // the first-start tour waits until the setup splash is over, then opens once
    val tourReady = vm.tourPending && !vm.setupSplash && !vm.splash && vm.dialog == null && vm.current !is Screen.FirstRun && !vm.qamUp
    LaunchedEffect(tourReady) {
        if (tourReady) {
            kotlinx.coroutines.delay(700)
            if (vm.tourPending && vm.dialog == null && !vm.setupSplash) vm.startTour()
        }
    }
    // the tour of the Quick Access Menu: once, on the home screen, after the first tour
    val qamTourReady = vm.qamTourDue() && !vm.setupSplash && !vm.splash && vm.dialog == null && !vm.qamUp && vm.busy == null &&
        (vm.current is Screen.Platforms || vm.current is Screen.Games)
    LaunchedEffect(qamTourReady) {
        if (qamTourReady) {
            kotlinx.coroutines.delay(700)
            if (vm.qamTourDue() && vm.dialog == null && !vm.qamUp) vm.startQamTour()
        }
    }
    // two Hearth folders: asked during the setup right away, else when nothing else is going on
    LaunchedEffect(vm.suiteQuestion, vm.dialog == null, vm.busy == null, vm.splash, vm.setupSplash, vm.tourPending, vm.current) {
        val home = vm.current is Screen.Platforms || vm.current is Screen.Games
        if (vm.suiteQuestion && vm.dialog == null && !vm.splash && !vm.setupSplash && (vm.current is Screen.FirstRun || (home && !vm.tourPending && vm.busy == null && vm.launching == null && !vm.qamUp))) {
            kotlinx.coroutines.delay(600)
            if (vm.suiteQuestion && vm.dialog == null) vm.ask(app.hearth.home.Dlg.TwoFolders)
        }
    }
    // one-time tips: no artwork yet (after the covers had time to arrive), no emulator for a platform
    val tipIdle = vm.dialog == null && vm.busy == null && vm.launching == null && !vm.tourPending && !vm.setupSplash && !vm.splash
    LaunchedEffect(tipIdle, vm.emuChecked, vm.current, d.settings.tourDone, d.settings.tipArtDone, d.settings.tipEmuDone, vm.libraryEmpty()) {
        if (!tipIdle) return@LaunchedEffect
        kotlinx.coroutines.delay(3000)
        vm.nextTip(false)?.let { vm.ask(it); return@LaunchedEffect }
        kotlinx.coroutines.delay(25000)
        vm.nextTip(true)?.let { vm.ask(it) }
    }
    // Start closes the Start menu again, and X the menu on X. The press that opened it doesn't count: the menu has to be on the screen already
    val open = vm.dialog
    androidx.compose.runtime.SideEffect { vm.dialogSeen = open }
    LaunchedEffect(vm) {
        app.hearth.home.InputBus.events.collect { pad ->
            val d = vm.dialog
            if (d != null && d === vm.dialogSeen && ((pad == app.hearth.home.Pad.START && (d as? app.hearth.home.Dlg.Pick)?.menu == true) || (pad == app.hearth.home.Pad.X && d.onX)))
                Sounds.tap(app.hearth.home.ui.firelight.FireSound.Back) { vm.dialog = null }
        }
    }
    val qamOpen: (() -> Unit)? = if ((BuildConfig.QAM || LocalFakeQam.current) && d.settings.qam) ({ vm.toggleQam() }) else null
    androidx.compose.runtime.SideEffect { vm.quickMenu = qamOpen != null }
    HearthTheme(d, vm.androidStill) {
        val ctxSnd = androidx.compose.ui.platform.LocalContext.current
        androidx.compose.runtime.LaunchedEffect(Unit) { Sounds.init(ctxSnd.applicationContext) }
        app.hearth.home.ui.firelight.FireSounds.enabled = d.settings.uiSounds
        // only when the setting changes: its slider turns the volume itself while it is open
        androidx.compose.runtime.remember(d.settings.uiVolume) { app.hearth.home.ui.firelight.FireSounds.volume = d.settings.uiVolume / 100f; 0 }
        Sized(d.settings) {
            CompositionLocalProvider(
                LocalQamOpen provides qamOpen,
                LocalHeaderShut provides androidx.compose.runtime.remember(vm) { { vm.headerShut } },
                LocalDarkenIcons provides d.settings.darkenIcons,
                LocalTourMark provides androidx.compose.runtime.remember(vm) { { key: String -> Modifier.tourTarget(vm, key) } },
                app.hearth.home.ui.firelight.LocalFireSeeThrough provides d.settings.seeThrough,
            ) {
                val canBack = (vm.stack.size > 1 || (vm.settingsDetail && vm.current is Screen.Settings) || (vm.reorderMode && vm.current is Screen.Platforms))
                CompositionLocalProvider(
                    app.hearth.home.ui.firelight.LocalFireWork provides rememberWorkSign(vm),
                    // it keeps its place while a window is open, and does nothing then
                    LocalBack provides (if (canBack) ({ if (vm.dialog == null) vm.back(); Unit }) else null),
                    LocalBackTap provides (if (vm.canBack()) ({ vm.back(); Unit }) else null),
                ) {
                val pills = remember { androidx.compose.runtime.mutableIntStateOf(0) }
                // a page of its own over this one (the licences, typing a text) has the sign itself
                val whole = vm.dialog.let { it is app.hearth.home.Dlg.Licences || it is app.hearth.home.Dlg.Text || it is app.hearth.home.Dlg.AddPcGame }
                val screen: @Composable () -> Unit = {
                Box(Modifier.fillMaxSize()) {
                    Backdrop(d)
                    BackHandler(enabled = vm.canBack()) { vm.back() }
                    val showsHints = LocalShowsHints.current
                    val covered = remember(vm, showsHints) { { showsHints && ownBar(vm) } }
                    CompositionLocalProvider(LocalBarCovered provides covered, LocalPills provides pills, app.hearth.home.ui.firelight.LocalFireWork provides if (whole) null else app.hearth.home.ui.firelight.LocalFireWork.current) {
                    Crossfade(vm.current, animationSpec = tween(if (LocalAnim.current) 180 else 0), label = "screen") { s ->
                        Layer(s) { ScreenSwitch(vm, s) }
                    }
                    if (pills.intValue > 0) SignPill(barRoom(vm), Modifier.align(Alignment.BottomStart))
                    Layer(Unit) { QamPanel(vm) }
                    }
                    // where the focus waits while one window is swapped for another
                    Box(
                        Modifier.focusRequester(vm.windowPark).onFocusChanged { vm.windowParked = it.isFocused; if (!it.isFocused) vm.windowParkOn = false }
                            .focusProperties { canFocus = vm.windowParkOn }.focusable(),
                    )
                    // one still of the page for everything that opens over it, one window after another
                    if (vm.dialog != null) app.hearth.home.ui.firelight.FireStillKeep(LocalPal.current.fire)
                    Layer(vm.dialog) { DialogHost(vm) }
                    Overlays(vm, pills.intValue > 0)
                    if (vm.setupSplash) SetupSplash(vm)
                    AnimatedVisibility(vm.splash, enter = appears(), exit = goes(250)) { Splash() }
                }
                }
                screen()
                }
            }
        }
    }
}

/** Hearth's sizes for everything inside: one layout unit is a fixed share of the screen's short side, clear of the camera. It reads only [s]. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun Sized(s: app.hearth.home.Settings, content: @Composable () -> Unit) {
    val p = LocalPal.current
    // a simulated screen shape (Settings, System) is drawn centred on black
    val sim = SimScreens.units(s.simScreen)
    BoxWithConstraints(Modifier.fillMaxSize().background(if (sim != null) Color.Black else p.bg)) {
        val base = LocalDensity.current
        val heightPx = with(base) { maxHeight.toPx() }
        val widthPx = with(base) { maxWidth.toPx() }
        // One layout unit is a fixed share of the SHORT side (about 1/420), so text and buttons keep the same
        // physical size in portrait and landscape. The result stays close to the device's own density.
        // The numbers live in ScaleSpec, which Cauldron shares.
        val shortDp = minOf(widthPx, heightPx) / base.density
        val ratio = (shortDp / ScaleSpec.REF_SHORT_DP).coerceIn(ScaleSpec.RATIO_MIN, ScaleSpec.RATIO_MAX)
        // a simulated screen has its size set in units, and the unit size is chosen so that box fits the real screen
        val pxPerUnit = if (sim != null) minOf(widthPx / sim.first, heightPx / sim.second) else base.density * ratio * ScaleSpec.FACTOR
        val unitsW = sim?.first ?: (widthPx / pxPerUnit)
        val unitsH = sim?.second ?: (heightPx / pxPerUnit)
        val scaled = Density(pxPerUnit, 1f)
        val compact = unitsW < ScaleSpec.COMPACT_BELOW
        val upright = unitsH > unitsW * ScaleSpec.UPRIGHT_RATIO
        val controller = fireControllerInUse(FireControllerMode.entries[s.controllerMode.coerceIn(0, 2)])
        // Every scrolling list leaves a little air around the focused item, so its ring is never cut off by an edge or a bar.
        val margin = 12f * pxPerUnit
        val airSpec = androidx.compose.runtime.remember(margin) {
            object : androidx.compose.foundation.gestures.BringIntoViewSpec {
                override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                    val end = offset + size
                    return when {
                        size + 2 * margin > containerSize -> offset
                        offset < margin -> offset - margin
                        end > containerSize - margin -> end - (containerSize - margin)
                        else -> 0f
                    }
                }
            }
        }
        CompositionLocalProvider(
            LocalDensity provides scaled, LocalCompact provides compact,
            LocalUpright provides upright,
            // the kit asks Android for the width; a simulated screen has its own
            app.hearth.home.ui.firelight.LocalFireWidth provides sim?.first?.dp,
            LocalLetters provides androidx.compose.runtime.remember(s.nintendoLayout, s.confirmLetter) { app.hearth.home.Letters.of(s) },
            LocalController provides controller, LocalShowsHints provides fireShowsHints(unitsW.dp, controller),
            androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides airSpec,
        ) {
            // Clear of the camera. Held upright everything starts below the strip beside it; held sideways the header, the content and the
            // bar move in on its side. Android reports the cutout: a device without one reports none, and nothing moves.
            val here = LocalDensity.current
            val fake = LocalFakeCamera.current
            val camera = rememberFireCamera()
            val cutTop = with(here) { WindowInsets.displayCutout.union(WindowInsets.statusBars).getTop(here).toDp() }
            val cutSides = fireCameraSides()
            val sides = if (upright || sim != null) PaddingValues(0.dp) else if (fake != null) PaddingValues(start = fake.first, end = fake.second) else cutSides
            CompositionLocalProvider(
                LocalTopInset provides (if (!upright) 0.dp else if (sim != null) 32.dp else maxOf(24.dp, cutTop)),
                LocalCamera provides (if (sim != null) null else camera),
                LocalCameraSides provides sides,
            ) {
            // what is left of the width beside the camera
            CompositionLocalProvider(LocalScreenSize provides androidx.compose.ui.unit.DpSize(unitsW.dp - cameraStart() - cameraEnd(), unitsH.dp)) {
            if (sim != null) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.align(Alignment.Center).size(unitsW.dp, unitsH.dp).clipToBounds().background(p.bg)) { content() }
                    Box(Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(50)).background(p.accent).padding(horizontal = 10.dp, vertical = 3.dp)) {
                        Label("Simulating " + SimScreens.names[s.simScreen.coerceIn(0, SimScreens.names.lastIndex)], size = FireType.CAPS, color = p.onAccent)
                    }
                }
            } else content()
            }
            }
        }
    }
}

@Composable
private fun ScreenSwitch(vm: AppViewModel, s: Screen) {
    when (s) {
        is Screen.Platforms -> PlatformsScreen(vm)
        is Screen.Games -> GamesScreen(vm, s)
        is Screen.Apps -> AppsScreen(vm)
        is Screen.Search -> SearchScreen(vm)
        is Screen.Switcher -> SwitcherScreen(vm)
        is Screen.Settings -> SettingsScreen(vm)
        is Screen.SystemEdit -> SystemEditScreen(vm, s.systemId)
        is Screen.LaunchEdit -> LaunchEditScreen(vm, s.systemId)
        is Screen.FirstRun -> FirstRunScreen(vm)
        is Screen.Game -> GamePageScreen(vm, s.gameId)
    }
}

@Composable
private fun Backdrop(d: AppData) {
    val p = LocalPal.current
    // Showcase draws its own backgrounds; Classic can have a picture of the player's own behind every screen
    val img = d.settings.bgImage?.let { File(it) }?.takeIf { d.settings.gameStyle == 0 && it.exists() }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    FireBackdrop(
        p.fire,
        art = if (img == null) null else ({
            val req = coil.request.ImageRequest.Builder(ctx).data(img).allowHardware(false)
            AsyncImage(
                model = if (d.settings.bgBlur <= 0) req.build() else req.transformations(BlurTransformation(d.settings.bgBlur)).build(),
                contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            )
            app.hearth.home.ui.firelight.FireVeil(p.fire)
        }),
    )
}

@Composable
private fun Splash() {
    val p = LocalPal.current
    FireBackdrop(p.fire) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Mark(96.dp)
            Label("Hearth", size = FireType.SPLASH_NAME, weight = FontWeight.SemiBold)
        }
    }
}


@Composable
private fun Overlays(vm: AppViewModel, /** The sign stands in its pill at the bottom left: a message goes above it. */ pill: Boolean) {
    val p = LocalPal.current
    val launching = vm.launching
    val busy = vm.busy
    val toast = vm.toast
    val update = vm.update

    // once for each version, and never over the setup, a tour, a dialog or a game that is starting. The System page says it in its own row
    val onSystem = vm.current is Screen.Settings && vm.settingsDetail && vm.settingsPage == SettingsPages.SYSTEM
    val free = vm.hostFront && !vm.splash && !vm.setupSplash && !vm.tourPending && vm.dialog == null && !vm.qamUp && launching == null && toast == null && !onSystem && vm.current !is Screen.FirstRun
    LaunchedEffect(update?.version, free) {
        if (free && vm.updateUntold()) { kotlinx.coroutines.delay(600); vm.tellUpdate() }
    }

    // The Starting screen is laid out exactly like the first picture of Cauldron's own Starting screen (solid background, same sizes,
    // the same free room under the title where Cauldron shows its loading bar), so when Cauldron opens nothing seems to move.
    AnimatedVisibility(launching != null, enter = appears(160), exit = goes(160)) {
        FireStarting(FireApp.Hearth, launching ?: "", p.fire)
    }
    // a download is drawn like in every app, on a solid panel and without the line under the header. While it fades out it shows what it last was
    val download = vm.download
    val lastDownload = remember { arrayOfNulls<AppViewModel.Download>(1) }
    if (download != null) lastDownload[0] = download
    // only in the setup: everywhere else the small sign says it, see [rememberWorkSign]
    val setup = vm.current is Screen.FirstRun
    AnimatedVisibility(setup && download != null && launching == null, enter = appears(), exit = goes()) {
        lastDownload[0]?.let { dl ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Row(
                    // as high as the header, so it covers nothing of the page
                    Modifier.padding(top = LocalTopInset.current + 6.dp).padding(horizontal = 16.dp).widthIn(max = 400.dp).fillMaxWidth().height(FireSpec.HEADER - 12.dp)
                        .fireSolid(p.fire, RoundedCornerShape(FireSpec.CARD_RADIUS)).padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    FireEmberDot(true, p.fire)
                    FireDownloading(dl.progress, p.fire, false, Modifier.weight(1f), LocalAnim.current) {
                        Label(dl.name, size = FireType.BODY, weight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    AnimatedVisibility(setup && busy != null && download == null && launching == null, enter = appears(), exit = goes()) {
        // the loading line under the header, and what is going on (with Stop) on a solid pill
        val m = busy?.let { Regex("(\\d+) of (\\d+)").find(it) }
        val part = m?.let { (it.groupValues[1].toFloatOrNull() ?: 0f) / (it.groupValues[2].toFloatOrNull() ?: 1f).coerceAtLeast(1f) }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            FireLoadingLine(p.fire, Modifier.padding(top = LocalTopInset.current + FireSpec.HEADER), progress = part, animate = LocalAnim.current)
            Row(
                Modifier.padding(top = LocalTopInset.current + 6.dp).height(44.dp).fireSolid(p.fire, RoundedCornerShape(50)).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                app.hearth.home.ui.firelight.FireWorkEmber(app.hearth.home.ui.firelight.FireWork.Working, p.fire, animate = LocalAnim.current)
                WorkLabel(busy ?: "", Modifier.weight(1f, fill = false), FireType.BODY)
                if (vm.stoppable) {
                    Label("Stop", Modifier.clip(RoundedCornerShape(50)).clickable { Sounds.tap(app.hearth.home.ui.firelight.FireSound.Select) { vm.stopFetch() } }.padding(horizontal = 6.dp, vertical = 8.dp), FireType.BODY, p.fire.accentText, FontWeight.SemiBold)
                }
            }
        }
    }
    AnimatedVisibility(toast != null, enter = appears(), exit = goes()) {
        // while it fades out it keeps its words
        val last = remember { arrayOf<Any?>("", null) }
        if (toast != null) { last[0] = toast; last[1] = vm.toastOk }
        Box(Modifier.fillMaxSize().padding(bottom = vm.setupMessage ?: (barRoom(vm) + FireSpec.EDGE + if (pill && app.hearth.home.ui.firelight.LocalFireWork.current != null) PILL_ROOM else 0.dp)).padding(horizontal = 16.dp), contentAlignment = Alignment.BottomCenter) {
            FireMessage(last[0] as String, p.fire, ok = last[1] as Boolean?)
        }
    }
}
