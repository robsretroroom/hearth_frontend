@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package app.hearth.home.ui

import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.FireIcons
import app.hearth.home.ui.firelight.fireFocusShare
import app.hearth.home.ui.firelight.fireMix
import app.hearth.home.ui.firelight.fireInk
import app.hearth.home.ui.firelight.fireSideFade
import app.hearth.home.ui.firelight.onArt
import app.hearth.home.ui.firelight.FireArtLabel
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import app.hearth.home.ui.firelight.hearth.LocalOnSolid
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.home.AppData
import app.hearth.home.LongPress
import app.hearth.home.ThemeMode
import androidx.compose.foundation.text.BasicText
import app.hearth.home.ui.firelight.FireEmberDot
import app.hearth.home.ui.firelight.FireFocusKind
import app.hearth.home.ui.firelight.FireHint
import app.hearth.home.ui.firelight.FireHintKey
import app.hearth.home.ui.firelight.FireHintRow
import app.hearth.home.ui.firelight.FireMode
import app.hearth.home.ui.firelight.FirePal
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.fireWorkRoom
import app.hearth.home.ui.firelight.FireSwitch
import app.hearth.home.ui.firelight.FireType
import app.hearth.home.ui.firelight.LocalFireSerif
import app.hearth.home.ui.firelight.fireAccent
import app.hearth.home.ui.firelight.fireCaps
import app.hearth.home.ui.firelight.fireFocus
import app.hearth.home.ui.firelight.fireGlass
import app.hearth.home.ui.firelight.firePal
import app.hearth.home.ui.firelight.fireText
import app.hearth.home.ui.firelight.hearth.FireSurface
import app.hearth.home.ui.firelight.hearth.LocalItemFocused
import app.hearth.home.ui.firelight.hearth.ProvideFire
import app.hearth.home.ui.firelight.hearth.fireItem
import app.hearth.home.ui.firelight.FireBottomBar
import app.hearth.home.ui.firelight.fireInOrder
import app.hearth.home.ui.firelight.fireNarrow
import app.hearth.home.ui.firelight.fireLongName
import app.hearth.home.ui.firelight.FireScrollEnds
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import app.hearth.home.ui.firelight.fireTitle

class Pal(
    val bg: Color, val surface: Color, val surface2: Color,
    val text: Color, val sub: Color, val line: Color,
    val accent: Color, val onAccent: Color, val dark: Boolean,
    /** The one fill and edge of every secondary button, so circles, pills and hint keys all match. */
    val btn: Color, val btnEdge: Color,
    /** Panels that must never be see-through: dialogs and tour cards. */
    val solid: Color,
    /** The Firelight palette this one was made from. */
    val fire: FirePal,
)

/** The kit's word for a theme that is resolved ("Follow system" is Light or Dark by then). */
internal fun ThemeMode.fire(): FireMode = when (this) { ThemeMode.LIGHT -> FireMode.Light; ThemeMode.AMOLED -> FireMode.Amoled; else -> FireMode.Dark }

/** Hearth's palette in Firelight's colours: warm, glass over the app's own screens, solid dialogs. */
private fun firePalette(mode: ThemeMode, base: Color): Pal {
    // Hearth's own accent, so it is made darker on Light here, once
    val f = firePal(mode.fire(), fireAccent(mode.fire(), base))
    val raised = when (f.mode) {
        FireMode.Light -> f.tint(Color(0xFFE8DCCF))
        FireMode.Amoled -> f.tint(Color(0xFF1E1410))
        else -> f.tint(Color(0xFF3A2418))
    }
    return Pal(f.bg, f.glass, raised, f.text, f.sub, f.line, f.accent, f.onAccent, f.isDark, f.glass, f.line, solid = f.solid, fire = f)
}

/**
 * The palette inside an item that is [t] into its focus (0 to 1): its text turns dark on the cream fill (light on the dark fill
 * of the Light theme), fading together with it. FocusBox hands it to its content, so whatever reads LocalPal there stays readable.
 */
fun Pal.onFocus(t: Float = 1f): Pal {
    val f = fire
    if (t <= 0f) return this
    return Pal(
        bg, surface, surface2, fireMix(text, f.onFocus, t), fireMix(sub, f.onFocusSub, t), line, fireMix(accent, f.onFocusAccent, t), onAccent,
        if (t > 0.5f) f.mode == FireMode.Light else dark, btn, btnEdge, solid, f,
    )
}

/** The palette for what lies right on a sharp picture, see the kit's onArt. */
fun Pal.onArt(): Pal { val f = fire.onArt(); return Pal(bg, f.glass, surface2, text, f.sub, line, accent, onAccent, dark, f.glass, btnEdge, solid, f) }

// saved by position: a new one goes to the end. Flare is the kit's FireFlare, which makes everything around it grey
val accentNames = listOf("Amber", "Mint", "Blue", "Violet", "Pink", "Red", "Orange", "Yellow", "Lime", "Cyan", "Grey", "Flare")
val accentColors = listOf(
    Color(0xFFFFB454), Color(0xFF7CE0C3), Color(0xFF6AA9FF), Color(0xFFA58BFF), Color(0xFFFF7EB6), Color(0xFFFF6B6B),
    Color(0xFFFFA24D), Color(0xFFF2D14B), Color(0xFFA6E05A), Color(0xFF4DD6E8), Color(0xFFC8CDD6), Color(0xFFFF7A1F),
)

fun palette(mode: ThemeMode, accent: Int, systemDark: Boolean): Pal {
    val m = if (mode == ThemeMode.SYSTEM) (if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT) else mode
    val base = accentColors[accent.coerceIn(0, accentColors.size - 1)]
    return firePalette(m, base)
}

val LocalPal = staticCompositionLocalOf { palette(ThemeMode.DARK, 0, true) }
val LocalAnim = staticCompositionLocalOf { true }

/** What is printed on the buttons. */
val LocalLetters = staticCompositionLocalOf { app.hearth.home.Letters.of(app.hearth.home.Settings()) }

/** How a part of the screen comes and goes: it fades, or with the animations off it is there or gone at once. */
@Composable
internal fun appears(ms: Int = 220): androidx.compose.animation.EnterTransition =
    if (LocalAnim.current) androidx.compose.animation.fadeIn(tween(ms)) else androidx.compose.animation.EnterTransition.None
@Composable
internal fun goes(ms: Int = 220): androidx.compose.animation.ExitTransition =
    if (LocalAnim.current) androidx.compose.animation.fadeOut(tween(ms)) else androidx.compose.animation.ExitTransition.None

/** True on narrow screens (a phone held upright). Layouts stack instead of sitting side by side. */
val LocalCompact = staticCompositionLocalOf { false }
/** True when the screen is clearly taller than wide (a phone held upright). Layouts made for that shape use this; [LocalCompact] decides the width-driven ones. */
val LocalUpright = staticCompositionLocalOf { false }
@Composable
fun upright(): Boolean = LocalUpright.current

/** Height of the strip beside the camera on a screen held upright (the time and the battery). Zero in landscape. */
val LocalTopInset = staticCompositionLocalOf { 0.dp }

/** Where the camera sits in the top edge of a screen held upright, or null. */
val LocalCamera = staticCompositionLocalOf<app.hearth.home.ui.firelight.FireCamera?> { null }

/** How far a screen held sideways moves in on each side to keep clear of the camera. Zero without a cutout and held upright. */
val LocalCameraSides = staticCompositionLocalOf<PaddingValues> { PaddingValues(0.dp) }
@Composable
fun cameraStart(): Dp = LocalCameraSides.current.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
@Composable
fun cameraEnd(): Dp = LocalCameraSides.current.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)

/** True for a moment while a page is swapped: then the header's buttons cannot take the focus (see AppViewModel.parkFocus). */
val LocalHeaderShut = staticCompositionLocalOf<() -> Boolean> { { false } }
/** For the pictures of the tests, which run on the standard edition: shows the Quick Access Menu's button there too. */
val LocalFakeQam = staticCompositionLocalOf { false }
/** Only for the picture tests: the camera's space at the left and the right of a screen held sideways, in units. */
val LocalFakeCamera = staticCompositionLocalOf<Pair<Dp, Dp>?> { null }

/** Screen shapes that Settings can simulate on any device: name and size in layout units. Index 0 is the real screen. */
object SimScreens {
    val names = listOf("Real screen", "16:9 handheld, 830 x 467", "4:3 handheld, 623 x 467", "Retroid Classic, 536 x 467", "Phone upright, 467 x 1012")
    private val sizes = listOf<Pair<Float, Float>?>(null, 830f to 467f, 623f to 467f, 536f to 467f, 467f to 1012f)
    fun units(i: Int): Pair<Float, Float>? = sizes.getOrNull(i)
}

/** "Darken light icons": set from the settings in AppRoot. */
val LocalDarkenIcons = staticCompositionLocalOf { true }
/** Marks a button that the tour can ring, for parts that do not know the view model (the hints and the search button). */
val LocalTourMark = staticCompositionLocalOf<(String) -> Modifier> { { Modifier } }
/** True when a controller is in use (a gamepad is connected, or a gamepad key was pressed). Decides hints and wording, not the layout. */
val LocalController = staticCompositionLocalOf { false }
/** Whether the button hints show, and the L1 and R1 keys beside tabs: always on a wide screen, on a narrow one only with a controller (the kit's fireShowsHints). */
val LocalShowsHints = staticCompositionLocalOf { true }
/** The window size in layout units. */
val LocalScreenSize = staticCompositionLocalOf { androidx.compose.ui.unit.DpSize(640.dp, 467.dp) }
/** Lets any screen show an on-screen back button for touch use. Null when there is nothing to go back to. */
val LocalBack = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * What is going on, in one line. "Looking for new games: SNES" loses the platform where it doesn't fit whole, so it is never cut; everything else ends in "…" there.
 */
@Composable
internal fun WorkLabel(text: String, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.TextUnit = FireType.ROW, color: Color? = null, weight: FontWeight = FontWeight.Medium) {
    val short = app.hearth.home.AppViewModel.LOOKING
    if (!text.startsWith("$short:")) { Label(text, modifier, size, color, weight); return }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = fireText(size, LocalPal.current.text, weight)
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val fits = measurer.measure(text, style, softWrap = false, maxLines = 1).size.width <= constraints.maxWidth
        Label(if (fits) text else short, size = size, color = color, weight = weight)
    }
}

/** What a tap on the B hint does. Also set where no back arrow is shown but B still works: home (B opens the Library), the setup and the Quick Access Menu. */
val LocalBackTap = staticCompositionLocalOf<(() -> Unit)?> { null }

/** The themes in the order of ThemeMode: the same names in the settings, the setup and the quick menu, and in every app. */
internal val THEME_NAMES = app.hearth.home.ui.firelight.FireTheme.entries.map { it.word }

@Composable
fun HearthTheme(data: AppData, /** Android asks for no animations. */ still: Boolean = false, content: @Composable () -> Unit) {
    val sysDark = isSystemInDarkTheme()
    val pal = palette(data.settings.theme, data.settings.accent, sysDark)
    CompositionLocalProvider(LocalPal provides pal, LocalAnim provides (data.settings.animations && !still)) { ProvideFire(pal, content) }
}

/** Every text of Hearth: titles from [FireType.MENU_TITLE] on in the serif, everything else in the kit's plain font. */
@Composable
fun Label(
    text: String, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.TextUnit = FireType.ROW, color: Color? = null,
    weight: FontWeight = FontWeight.Medium, maxLines: Int = 1, shadow: androidx.compose.ui.graphics.Shadow? = null,
) {
    val c = color ?: LocalPal.current.text
    val style = if (size.value >= FireType.MENU_TITLE.value && weight >= FontWeight.SemiBold) fireTitle(size, c, weight) else fireText(size, c, weight)
    BasicText(text, modifier, style = if (shadow == null) style else style.copy(shadow = shadow), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** A quiet line. */
@Composable
fun SubLabel(text: String, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.TextUnit = FireType.BODY, maxLines: Int = 2) =
    Label(text, modifier, size, LocalPal.current.sub, maxLines = maxLines)

/** The focus target that was focused last, so closing a dialog can hand the focus back to the row that opened it. */
object LastFocus {
    /** A state: the hint "X" on Home is only there while a tile has the focus. */
    var current by mutableStateOf<androidx.compose.ui.focus.FocusRequester?>(null)
    /** Where on the window the item is that was focused or held last, for the menu that opens beside it. */
    @Volatile var bounds: androidx.compose.ui.geometry.Rect? = null
    /** The item with the focus is only there to be read: A does nothing on it, so its hint leaves the bar. */
    var readOnly by mutableStateOf(false)

    private var owner: Any? = null
    private var layer: Any? = null
    private var act: (() -> Unit)? = null
    /** What a press does on the item [own] that has the focus now; it lies on [on], see [LocalLayer]. */
    fun remember(own: Any, on: Any?, press: () -> Unit) { owner = own; layer = on; act = press }
    /** The item left the screen: it can't be pressed any more. */
    fun forget(own: Any) { if (owner === own) { owner = null; layer = null; act = null } }
    /** For a finger on the hint "A": presses the item that had the focus last, when it is still there, on the same layer as the hint. */
    fun press(from: Any?): Boolean { val a = act?.takeIf { layer === from } ?: return false; a(); return true }
}

/** What an item lies on: a page, the quick menu or a window. So a hint in a window never presses something on the page behind it. */
val LocalLayer = staticCompositionLocalOf<Any?> { null }

/** One layer of its own for [content], a new one for every [key]. */
@Composable
internal fun Layer(key: Any?, content: @Composable () -> Unit) = CompositionLocalProvider(LocalLayer provides remember(key) { Any() }, content = content)

/** The last place of an item. Not a state: nothing is drawn from it. */
private class Place { var at: androidx.compose.ui.layout.LayoutCoordinates? = null; fun rect() = at?.takeIf { it.isAttached }?.boundsInRoot() }

/** The first and the last focus stop of a list, and what scrolls it: [lazy] or [plain]. */
internal class ListEnd(val first: Boolean, val last: Boolean, val lazy: androidx.compose.foundation.lazy.LazyListState? = null, val plain: androidx.compose.foundation.ScrollState? = null)
internal val LocalListEnd = staticCompositionLocalOf<ListEnd?> { null }

/** Around a row of a list: when the first one gets the focus the list goes to its very top, with the last one to its very bottom, so what stands beyond is seen too. */
@Composable
internal fun Ends(first: Boolean, last: Boolean, lazy: androidx.compose.foundation.lazy.LazyListState? = null, plain: androidx.compose.foundation.ScrollState? = null, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalListEnd provides if (first || last) ListEnd(first, last, lazy, plain) else null, content = content)

/** The corner radius of [shape], for the kit's drawing. Circles and pills give more than any item needs, which draws the same. */
@Composable
private fun cornerOf(shape: Shape): Dp {
    val corner = (shape as? androidx.compose.foundation.shape.CornerBasedShape)?.topStart ?: return 0.dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    return with(density) { corner.toPx(androidx.compose.ui.geometry.Size(2000f, 2000f), density).toDp() }
}

/**
 * The one building block for everything that can be focused with a controller. It decides focus, clicks, long press and sounds;
 * what it looks like comes from the Firelight kit through [fireItem].
 */
@Composable
fun FocusBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(FireSpec.ROW_RADIUS),
    selected: Boolean = false,
    /** Glass for the palette's surface or button colour; anything else is the fill at rest, which gives way to the cream of focus. Only the red one stays. */
    background: Color? = null,
    onFocus: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    /** Tiles, cards and covers grow and glow (they need FireSpec.GAP around them); everything else gets the ring inside. */
    kind: FireFocusKind = FireFocusKind.Dense,
    /** Takes focus and clicks but draws nothing: the content shows its own focus (LocalItemFocused). */
    plain: Boolean = false,
    /** Shown as if it had the focus: the item a finger selected, because by touch nothing has the focus. */
    shown: Boolean = false,
    /** Only there to be read: the controller stops here so it can be scrolled to, but a press does nothing and makes no sound. */
    readOnly: Boolean = false,
    /** Where content shorter than the box sits. Rows with a minimum height pass CenterStart, so their text is centred vertically. */
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalPal.current
    var focused by remember { mutableStateOf(false) }
    val lit = focused || shown
    val own = remember { androidx.compose.ui.focus.FocusRequester() }
    // only the red button that switches the device off keeps its fill when focused; the cream ring shows the focus
    val red = background != null && background == p.fire.danger
    val keep = if (red) (if (focused) p.fire.dangerFocus else p.fire.danger) else null
    val share = fireFocusShare(lit && !plain && keep == null, LocalAnim.current)
    val surface = if (background != null && (background == p.surface || background == p.btn)) (if (LocalOnSolid.current) FireSurface.Quiet else FireSurface.Glass) else if (background == p.solid) FireSurface.Solid else FireSurface.None
    val rest = when {
        surface != FireSurface.None || keep != null -> null
        background != null && background != Color.Transparent -> background
        selected -> p.fire.text.copy(alpha = 0.14f)
        else -> null
    }
    val place = remember { Place() }
    // the bounds are read when the action runs, not when the focus arrives: the list may still have scrolled in between
    val long: (() -> Unit)? = if (onLongClick == null) null else ({ LastFocus.bounds = place.rect(); onLongClick() })
    val holder = remember { arrayOfNulls<(() -> Unit)?>(1) }
    holder[0] = long
    val held = remember(onLongClick != null) { if (onLongClick == null) null else ({ holder[0]?.invoke(); Unit }) }
    // the held A button runs the long-press action of the item that has focus
    androidx.compose.runtime.SideEffect { if (focused) LongPress.current = held }
    val layer = LocalLayer.current
    val press = androidx.compose.runtime.rememberUpdatedState { if (!readOnly) app.hearth.home.Sounds.tap(FireSound.Select) { onClick() } }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { LastFocus.forget(own) } }
    LocalListEnd.current?.let { e ->
        e.lazy?.let { list ->
            // a row of such a list can be drawn while the list is being measured: it scrolls only in the next frame
            var on by remember { mutableStateOf(false) }
            LaunchedEffect(focused) { if (focused) androidx.compose.runtime.withFrameNanos { }; on = focused }
            FireScrollEnds(on, e.first, e.last, list, LocalAnim.current)
        }
        e.plain?.let { FireScrollEnds(focused, e.first, e.last, it, LocalAnim.current) }
    }
    Box(
        modifier
            .then(if (plain) Modifier else Modifier.fireItem(lit, kind, cornerOf(shape), surface, LocalAnim.current, rest, keep))
            .onGloballyPositioned { place.at = it; if (focused) LastFocus.bounds = it.boundsInRoot() }
            .focusRequester(own)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) { LastFocus.current = own; LastFocus.bounds = place.rect(); LastFocus.readOnly = readOnly; LastFocus.remember(own, layer) { press.value() }; LongPress.current = held; app.hearth.home.Sounds.focus(onFocus) } else if (LongPress.current === held) LongPress.current = null
            }
            // no indication: the kit draws the focus, and the default one laid a dark rectangle over the whole focused row
            .combinedClickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = { press.value() }, onLongClick = held),
        contentAlignment = contentAlignment,
    ) {
        // on the cream fill the content reads a dark palette
        CompositionLocalProvider(LocalItemFocused provides lit, LocalPal provides p.onFocus(share)) { content() }
    }
}

/**
 * Focus, clicks and sounds of [FocusBox] for a part inside one of the kit's own layouts, which draws its focus itself: [focused] tells it.
 * [quiet]: A does nothing on it, so its press has no sound of its own.
 */
@Composable
internal fun Modifier.kitItem(focused: (Boolean) -> Unit, quiet: Boolean = false, /** False where a tap does something else: a bar that a finger drags. */ finger: Boolean = true, onClick: () -> Unit): Modifier {
    val own = remember { androidx.compose.ui.focus.FocusRequester() }
    val place = remember { Place() }
    val layer = LocalLayer.current
    val press = androidx.compose.runtime.rememberUpdatedState { app.hearth.home.Sounds.tap(if (quiet) null else FireSound.Select) { onClick() } }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { LastFocus.forget(own) } }
    val touch = androidx.compose.ui.platform.LocalInputModeManager.current.inputMode == androidx.compose.ui.input.InputMode.Touch
    val base = this.onGloballyPositioned { place.at = it }.focusRequester(own).onFocusChanged {
        focused(it.isFocused)
        if (it.isFocused) { LastFocus.current = own; LastFocus.bounds = place.rect(); LastFocus.readOnly = false; LastFocus.remember(own, layer) { press.value() }; LongPress.current = null; app.hearth.home.Sounds.focus(null) }
    }
    if (finger) return base.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { press.value() }
    // as clickable does it: by touch nothing takes the focus, and a button counts when it is let go after it was pressed here
    val down = remember { booleanArrayOf(false) }
    return base.focusProperties { canFocus = !touch }.onKeyEvent { e ->
        if (e.key != Key.DirectionCenter && e.key != Key.Enter && e.key != Key.NumPadEnter) return@onKeyEvent false
        if (e.type == KeyEventType.KeyDown) down[0] = true else if (down[0]) { down[0] = false; press.value() }
        true
    }.focusable()
}

/** Page is the main action of a page (Play, Next), Primary that of a dialog: both in the accent. Focused, all but Red turn cream. */
enum class BtnKind {
    Normal, Page, Primary, Danger,
    /** The main action of the dialog that switches the device off, and nothing else: red. */
    Red,
}

/**
 * The one button of the app. Always a full pill: with only an icon it has equal width and height, so it is a circle.
 * Secondary buttons are glass; page, primary and danger use the accent. The one with the focus is cream, and only that one.
 */
@Composable
fun HButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: List<String>? = null,
    label: String? = null,
    kind: BtnKind = BtnKind.Normal,
    size: Dp = 40.dp,
    selected: Boolean = false,
    /** Icon above a small label, for the narrow bottom bar. */
    stacked: Boolean = false,
    glyph: String? = null,
    /** Fills the icon (the favorite star when it is on). */
    iconFilled: Boolean = false,
    /** Colour of the icon, when it should not follow the button text (the favorite star). */
    iconColor: Color? = null,
    onFocus: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    /** What TalkBack reads for a button without a word. By itself it knows the usual icons. */
    spoken: String? = spokenIcon(icon, glyph),
) {
    val p = LocalPal.current
    val grow = LocalButtonsGrow.current
    val look = when (kind) { BtnKind.Normal -> if (LocalOnSolid.current) "quiet" else "glass"; BtnKind.Red -> "red"; else -> "accent" }
    val fill = when (kind) {
        BtnKind.Page, BtnKind.Primary, BtnKind.Danger -> p.accent
        BtnKind.Red -> p.fire.danger
        else -> if (selected) p.fire.text.copy(alpha = 0.14f) else p.btn
    }
    val iconOnly = label == null && !stacked
    val sizeMod = if (iconOnly) Modifier.size(size) else Modifier.heightIn(min = size)
    FocusBox(
        if (enabled) onClick else ({}), modifier.testTag(buttonTag(size, look)).then(if (iconOnly && spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier).then(sizeMod).then(if (enabled) Modifier else Modifier.alpha(0.4f)),
        RoundedCornerShape(50), background = fill, onFocus = onFocus, onLongClick = onLongClick, kind = if (grow) FireFocusKind.Grow else FireFocusKind.Dense,
    ) {
        val fg = when (kind) {
            BtnKind.Page, BtnKind.Primary, BtnKind.Danger -> fireInk(LocalItemFocused.current, p.fire.onFocus, p.onAccent, LocalAnim.current)
            BtnKind.Red -> p.fire.onDanger
            else -> LocalPal.current.text
        }
        if (stacked) {
            Column(Modifier.align(Alignment.Center).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (icon != null) SvgIcon(icon, color = fg)
                if (label != null) Label(label, size = FireType.CAPS, color = LocalPal.current.sub)
            }
        } else {
            Row(
                Modifier.align(Alignment.Center).padding(horizontal = if (iconOnly) 0.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) SvgIcon(icon, color = iconColor ?: fg, filled = iconFilled)
                if (glyph != null) Label(glyph, size = FireType.LIST_NAME_FOCUSED, color = fg)
                if (label != null) Label(label, size = FireType.BODY, color = fg, weight = FontWeight.SemiBold)
            }
        }
    }
}

/** Says to the tests that this is a button, how high it has to be (no window may squash one), and its [look] (on a window none may be glass). */
internal fun buttonTag(height: Dp, look: String = "") = "button:" + height.value.toInt() + if (look.isEmpty()) "" else ":$look"

/** The buttons of an empty or an error page grow with the focus, as everywhere in Firelight. */
internal val LocalButtonsGrow = staticCompositionLocalOf { false }

/** What TalkBack reads for a button that only has an icon. */
internal fun spokenIcon(icon: List<String>?, glyph: String? = null): String? = when {
    glyph != null -> "Options"
    icon == null -> null
    icon === Icons.back -> "Back"
    icon === Icons.search -> "Search"
    icon === Icons.star -> "Favorite"
    icon === Icons.close -> "Remove"
    icon === Icons.more -> "Options"
    icon === Icons.plus -> "Add"
    icon === FireIcons.quickMenu || icon === FireIcons.quickMenuUpright -> "Quick menu"
    icon === FireIcons.previous -> "Previous"
    icon === FireIcons.next -> "Next"
    icon === FireIcons.pause -> "Pause"
    icon === FireIcons.play -> "Play"
    else -> null
}

/** Buttons that lead back or do nothing: they sound like B, also when A presses them. */
private val backWords = setOf("Cancel", "Close", "Back", "Not now", "Later")

@Composable
fun CButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    primary: Boolean = false, danger: Boolean = false, /** The main action of a page. */ page: Boolean = false,
) = HButton(if (text in backWords) { { app.hearth.home.Sounds.play(FireSound.Back); onClick() } } else onClick, modifier, label = text, size = 44.dp, kind = if (page) BtnKind.Page else if (primary) BtnKind.Primary else if (danger) BtnKind.Danger else BtnKind.Normal)

/** Told which setting has the focus, so the settings page can say more about it. Null everywhere else. */
val LocalAbout = staticCompositionLocalOf<((String, String?) -> Unit)?> { null }

/**
 * A row of a settings page, a dialog or a menu. [value] is what it is set to: always at the right, in the quiet colour. [ember]: a lit ember in front of the name
 * for the current choice, a coal for the others.
 */
@Composable
fun SettingRow(
    title: String, sub: String? = null, value: String? = null, modifier: Modifier = Modifier,
    onFocus: (() -> Unit)? = null, icon: List<String>? = null,
    /** A lit ember right before [value]: something entered that is in use now (a key that is set). */
    lit: Boolean = false,
    /** On or off: a lit ember or a coal right before [value]. */
    dot: Boolean? = if (lit) true else null,
    ember: Boolean? = null,
    /** Nothing to change here now: see [FocusBox]. */
    readOnly: Boolean = false,
    /** What the panel beside the page says, when that is more than [sub]. */
    more: String? = null,
    /** It opens a choice: the kit's "›" after [value], which stays when a long value is cut. */
    opens: Boolean = false,
    onClick: () -> Unit,
) {
    val about = LocalAbout.current
    // a row that leads somewhere has only the sign
    val goes = opens || value == "\u203A"
    val shown = value?.takeIf { it.isNotBlank() && it != "\u203A" }
    FocusBox(onClick, modifier.fillMaxWidth().heightIn(min = 52.dp), onFocus = { about?.invoke(title, more ?: sub); onFocus?.invoke() }, readOnly = readOnly, contentAlignment = Alignment.CenterStart) {
        val f = LocalPal.current.fire
        val on = LocalItemFocused.current
        // what the row says can change while the focus is on it (an access that was just allowed)
        LaunchedEffect(more ?: sub) { if (on) about?.invoke(title, more ?: sub) }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            val most = minOf(260.dp, maxWidth * 0.5f)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (ember != null) FireEmberDot(ember, f)
                if (icon != null) SvgIcon(icon, size = 20.dp, color = fireInk(on, f.onFocusAccent, f.text, LocalAnim.current))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RowName(title, on)
                    if (!sub.isNullOrBlank()) SubLabel(sub, size = FireType.SMALL, maxLines = if (about != null) 1 else 2) // the panel beside the page shows all of it
                }
                if (dot != null) FireEmberDot(dot, f)
                // the value and the sign as the kit draws them (FireSettingValue)
                if (shown != null || goes) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (shown != null) Label(shown, Modifier.widthIn(max = most), FireType.BODY, LocalPal.current.sub, FontWeight.Medium)
                    if (goes) Label("\u203A", size = FireType.ARROW, color = LocalPal.current.sub)
                }
            }
        }
    }
}

/** The name of a row. A long one takes a second line on a narrow screen; on a wide one it is cut, and scrolls by while the row has the focus. */
@Composable
private fun RowName(title: String, focused: Boolean) = Label(
    title, if (fireNarrow()) Modifier else Modifier.fireLongName(focused, LocalAnim.current), FireType.ROW, weight = FontWeight.SemiBold, maxLines = if (fireNarrow()) 2 else 1,
)

@Composable
fun ToggleRow(title: String, sub: String? = null, checked: Boolean, /** See [SettingRow]. */ more: String? = null, onChange: (Boolean) -> Unit) {
    val about = LocalAbout.current
    FocusBox({ onChange(!checked); app.hearth.home.Sounds.switched() }, Modifier.fillMaxWidth().heightIn(min = 52.dp), onFocus = { about?.invoke(title, more ?: sub) }, contentAlignment = Alignment.CenterStart) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RowName(title, LocalItemFocused.current)
                if (!sub.isNullOrBlank()) SubLabel(sub, size = FireType.SMALL, maxLines = if (about != null) 1 else 2) // the panel beside the page shows all of it
            }
            FireSwitch(checked, LocalPal.current.fire, onFocusFill = LocalItemFocused.current)
        }
    }
}

@Composable
fun SectionTitle(text: String, start: Dp = 16.dp) {
    BasicText(text.uppercase(), Modifier.padding(start = start, top = 14.dp, bottom = 4.dp), style = fireCaps(LocalPal.current.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Cycles through options, so one row replaces a whole group of radio buttons. */
@Composable
fun ChoiceRow(title: String, sub: String? = null, options: List<String>, index: Int, onChange: (Int) -> Unit) {
    SettingRow(title, sub, options.getOrElse(index) { "" }) { onChange((index + 1) % options.size) }
}

/** A row that opens a list to pick from, like a drop-down. A opens it, A on an entry picks it. */
@Composable
fun DropRow(
    vm: app.hearth.home.AppViewModel, title: String, sub: String? = null, options: List<String>, index: Int,
    modifier: Modifier = Modifier, /** See [SettingRow]. */ more: String? = null, /** The value while none of them is picked. */ none: String = "", /** The row stands in a window with buttons, see [app.hearth.home.Dlg.Pick.solid]. */ solid: Boolean = false, onChange: (Int) -> Unit,
) {
    SettingRow(title, sub, options.getOrElse(index) { none }, modifier, more = more, opens = true) {
        vm.dialog = app.hearth.home.Dlg.Pick(title, options, index, null, solid = solid, onPick = onChange)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Segmented(
    options: List<String>, index: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier,
    focus: androidx.compose.ui.focus.FocusRequester? = null,
    /** An ember behind each word: lit when there is something, a coal when not. Null: none. */
    lit: List<Boolean?>? = null,
    /** For each entry, for a row that has to know which one has the focus. */
    entry: (Int) -> Modifier = { Modifier },
) {
    val p = LocalPal.current
    val scroll = rememberScrollState()
    val anim = LocalAnim.current
    // more than fits: the row fades out where it goes on, and the open entry stays clear of that
    LaunchedEffect(index, scroll.maxValue) {
        if (scroll.maxValue in 1 until Int.MAX_VALUE && options.size > 1) {
            val to = scroll.maxValue * index / (options.size - 1)
            if (anim) scroll.animateScrollTo(to) else scroll.scrollTo(to)
        }
    }
    CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides rememberAir(34.dp)) {
    Row(
        modifier.clip(RoundedCornerShape(50)).fireGlass(p.fire, RoundedCornerShape(50))
            .sideFade(scroll).horizontalScroll(scroll).padding(3.dp),
    ) {
        options.forEachIndexed { i, o ->
            val m = if (i == index && focus != null) entry(i).focusRequester(focus) else entry(i)
            FocusBox({ onChange(i) }, m.heightIn(min = 40.dp), RoundedCornerShape(50), background = if (i == index) p.fire.text.copy(alpha = 0.14f) else null) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 9.dp).align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Label(o, size = FireType.BODY, weight = if (i == index) FontWeight.SemiBold else FontWeight.Medium)
                    lit?.getOrNull(i)?.let { FireEmberDot(it, p.fire, size = 7.dp) }
                }
            }
        }
    }
    }
}

/** What has the focus is scrolled in with [air] around it, so it stays clear of a soft end. In a room too small for that it stands in the middle. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun rememberAir(air: Dp): androidx.compose.foundation.gestures.BringIntoViewSpec {
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { air.toPx() }
    return remember(px) {
        object : androidx.compose.foundation.gestures.BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = when {
                size + 2 * px > containerSize -> offset - (containerSize - size).coerceAtLeast(0f) / 2f
                offset < px -> offset - px
                offset + size > containerSize - px -> offset + size - (containerSize - px)
                else -> 0f
            }
        }
    }
}

/** The kit's soft ends for a row that scrolls sideways; they come in over the first 12 of what lies there. */
@Composable
internal fun Modifier.sideFade(scroll: androidx.compose.foundation.ScrollState, reach: Dp = 34.dp): Modifier {
    val soft = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
    return this.fireSideFade({ (scroll.value / soft).coerceIn(0f, 1f) }, { ((scroll.maxValue - scroll.value) / soft).coerceIn(0f, 1f) }, reach)
}

/** Around a list that fades (fireListFade): the row with the focus keeps clear of the fade. */
@Composable
internal fun Airy(content: @Composable () -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides rememberAir(FireSpec.LIST_AIR), content = content)

/** A small state: a lit ember when [ok], a coal when not, a quiet pill when it is neither. */
@Composable
fun Pill(text: String, ok: Boolean? = null) {
    val p = LocalPal.current
    if (ok == null) {
        Box(Modifier.clip(RoundedCornerShape(50)).background(p.text.copy(alpha = 0.10f)).padding(horizontal = 10.dp, vertical = 3.dp)) { Label(text, size = FireType.SMALL, color = p.sub) }
    } else {
        Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FireEmberDot(ok, p.fire)
            Label(text, size = FireType.SMALL, color = p.sub)
        }
    }
}

/** Hint keys that a finger can press too: they send the same event as the controller button. */
private fun padFor(key: String): app.hearth.home.Pad? = when (key) {
    "X" -> app.hearth.home.Pad.X
    "Y" -> app.hearth.home.Pad.Y
    "L1" -> app.hearth.home.Pad.L1
    "R1" -> app.hearth.home.Pad.R1
    "Start" -> app.hearth.home.Pad.START
    "Select" -> app.hearth.home.Pad.SELECT
    "L2" -> app.hearth.home.Pad.L2
    "R2" -> app.hearth.home.Pad.R2
    else -> null
}

/** A button badge, drawn by the kit in the kit's size. The area to tap is at least 40; a controller never stops on it. */
@Composable
internal fun HintKey(key: String, inert: Boolean, /** The quiet badge beside tabs. */ dim: Boolean = false, /** False when something around the key takes the tap. */ tappable: Boolean = true) {
    val p = LocalPal.current
    val badge = if (dim) FireSpec.HINT_KEY_COMPACT else FireSpec.HINT_KEY
    val act = if (tappable) hintAction(key, inert) else null
    Box(Modifier.heightIn(min = 40.dp).widthIn(min = 40.dp).fingerOnly(act), contentAlignment = Alignment.Center) { FireHintKey(LocalLetters.current.of(key), p.fire, dim = dim, size = badge) }
}

/**
 * What a tap on a hint does: the same as the button on the controller. A presses the item that had the focus last, because by touch nothing has it; when there is
 * none, or it is gone, nothing happens. [confirm] is for a bar where A always does the same (the only button of a window).
 */
@Composable
private fun hintAction(key: String, inert: Boolean, confirm: (() -> Unit)? = null): (() -> Unit)? {
    val back = LocalBackTap.current
    val pad = padFor(key)
    val layer = LocalLayer.current
    return when {
        inert -> null
        pad != null -> ({ app.hearth.home.InputBus.events.tryEmit(pad); Unit })
        key == "B" -> back
        key == "A" -> confirm ?: ({ if (!LastFocus.press(layer)) app.hearth.home.Sounds.hintEmpty() })
        else -> null
    }
}

/** For a finger only: the controller never stops here, it has the button itself. */
@Composable
internal fun Modifier.fingerOnly(act: (() -> Unit)?): Modifier = if (act == null) this else
    this.focusProperties { canFocus = false }.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { app.hearth.home.Sounds.hintTapped(); act() }

/**
 * The hints in the order of every bar (the kit's fireInOrder). A hint keeps the role of its button here; which letter stands on that button only
 * [HintKey] knows. [first]: which stay longest where there is no room for all, when that is not the usual order (0 always stays).
 */
private fun ordered(hints: List<Pair<String, String>>, first: ((String) -> Int)? = null): List<FireHint> =
    fireInOrder(hints.map { (k, v) -> if (first == null) FireHint(k, v) else FireHint(k, v, first(k)) })

/** True while an open window shows its own hints in the place of the page's bar ([WindowBar]). Only read while drawing. */
val LocalBarCovered = staticCompositionLocalOf<() -> Boolean> { { false } }

/** The bar at the bottom of a screen: [left] for Hearth's own button, the hints at the right. A hint's touch area is as high as the bar. */
@Composable
fun HintBar(
    hints: List<Pair<String, String>>, inert: Set<String> = emptySet(), order: ((String) -> Int)? = null, modifier: Modifier = Modifier,
    confirm: (() -> Unit)? = null,
    left: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    if (!LocalShowsHints.current) return  // a phone held upright is used by touch: the hint keys would only take space
    val covered = LocalBarCovered.current
    val all = ordered(hints, order).map { h ->
        val act = hintAction(h.key, h.key in inert, confirm)
        h.copy(onClick = act?.let { { app.hearth.home.Sounds.hintTapped(); it() } })
    }
    FireBottomBar(
        LocalPal.current.fire, all, modifier.graphicsLayer { alpha = if (covered()) 0f else 1f }, side = sidePad(),
        item = { HintItem(it.key, it.label, inert, confirm) }, left = left,
    )
}

@Composable
internal fun HintItem(k: String, v: String, inert: Set<String> = emptySet(), confirm: (() -> Unit)? = null) {
    val f = LocalPal.current.fire
    // centred, so the badge and its word share one centre line. The space to the next hint is outside the tour's ring
    // one key: its word can be tapped too. Two keys ("L1/R1") are tapped one by one
    val one = '/' !in k
    val letters = k.split("/").map { LocalLetters.current.of(it) }.joinToString(" or ")
    Row(LocalTourMark.current("hint-$k").semantics { contentDescription = if (v.isEmpty()) letters else letters + ", " + v.removePrefix("~") }.fingerOnly(if (one) hintAction(k, k in inert, confirm) else null), verticalAlignment = Alignment.CenterVertically) {
        k.split("/").forEachIndexed { n, part ->
            if (n > 0) Spacer(Modifier.width(4.dp))
            Box(LocalTourMark.current("key-$part")) {
                HintKey(part, part in inert, tappable = false)
                // as high as the bar, without making the row any higher
                if (!one) Box(Modifier.matchParentSize().layout { m, c ->
                    val pl = m.measure(androidx.compose.ui.unit.Constraints.fixed(c.maxWidth, FireSpec.BAR.roundToPx()))
                    layout(c.maxWidth, c.maxHeight) { pl.place(0, (c.maxHeight - pl.height) / 2) }
                }.fingerOnly(hintAction(part, part in inert)))
            }
        }
        // a label starting with ~ is shown struck through
        if (v.isNotEmpty()) BasicText(
            v.removePrefix("~"), Modifier.padding(start = 8.dp), maxLines = 1,
            style = fireText(FireType.HINT, if (f.isDark) f.hintKey else f.text)
                .copy(textDecoration = if (v.startsWith("~")) androidx.compose.ui.text.style.TextDecoration.LineThrough else null),
        )
    }
}

/** Standard screen: title row (with a back button for touch), content, hint bar. */
@Composable
fun Frame(
    title: String, hints: List<Pair<String, String>>, trailing: @Composable () -> Unit = {},
    inert: Set<String> = emptySet(),
    /** Replaces the plain title, for example with platform tabs. */
    headerCenter: (@Composable () -> Unit)? = null,
    /** Shows the clock and battery at the top right. */
    status: Boolean = false,
    /** False when [trailing] is empty, so a narrow screen does not reserve a blank row. */
    hasTrailing: Boolean = true,
    /** Replaces the hint bar at the bottom. */
    bar: (@Composable () -> Unit)? = null,
    /** A search button left of the clock. On a narrow screen used by touch search sits in the bottom bar. */
    onSearch: (() -> Unit)? = null,
    /** The button of the Quick Access Menu. False only where Select does something else. */
    quickMenu: Boolean = true,
    /** The content reaches the edges also beside the camera (a row that scrolls sideways) and keeps clear of it itself. */
    bleed: Boolean = false,
    /** The header lies right on a sharp picture: the clock gets a label of its own. */
    onArt: Boolean = false,
    /** A button at the very end of the header, right of the clock. */
    last: (@Composable () -> Unit)? = null,
    /** The header holds the platform tabs: the sign for running work never takes room from them. */
    tabs: Boolean = false,
    /** For the back arrow, when a screen has to hand it the focus. */
    backModifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val sides = LocalCameraSides.current
    val back = LocalBack.current
    val p = LocalPal.current
    val compact = LocalCompact.current
    val side = if (compact) 16.dp else 28.dp
    val running = app.hearth.home.ui.firelight.LocalFireWork.current
    // beside tabs there is the sign only where it fits with its number and the tabs keep all their room; else an ember stands where nothing makes way for it
    val free = remember(LocalScreenSize.current, LocalQamOpen.current != null) { TabsRoom() }
    val need = signRoom()
    val clock = rememberHeaderClock()
    val spot = running?.takeIf { tabs && free.left < need }
    Column(Modifier.fillMaxSize()) {
        CameraStrip(spot)
        val shut = LocalHeaderShut.current
        val work = if (spot != null) null else running
        val room = remember { app.hearth.home.ui.firelight.FireWorkRoom() }
        Row(Modifier.fillMaxWidth().focusProperties { if (shut()) canFocus = false }.padding(sides).height(FireSpec.HEADER).padding(horizontal = side).fireWorkRoom(room, work != null), verticalAlignment = Alignment.CenterVertically) {
            if (back != null) {
                HButton(back, backModifier, icon = Icons.back, size = 44.dp)
                Spacer(Modifier.width(12.dp))
            }
            if (headerCenter != null) Box(Modifier.weight(1f)) {
                if (tabs) Box(free.measure(signed = work != null, lent = if (back == null) BACK_ROOM else 0.dp)) { androidx.compose.runtime.CompositionLocalProvider(LocalHeaderClock provides clock) { headerCenter() } }
                else androidx.compose.runtime.CompositionLocalProvider(LocalHeaderRoom provides room) { headerCenter() }
            }
            else Label(title, Modifier.weight(1f), FireType.SCREEN_TITLE, weight = FontWeight.SemiBold)
            if (!compact) { trailing() }
            // what goes on behind the screen; the sign decides itself how much of it has room
            if (work != null) { Spacer(Modifier.width(8.dp)); app.hearth.home.ui.firelight.FireWorkSign(work, room, Modifier.testTag("work-sign")) }
            val searches = onSearch != null && (!compact || LocalController.current)
            if (searches) {
                if (compact) Spacer(Modifier.width(8.dp)) else if (status) Spacer(Modifier.width(12.dp))
                HButton(onSearch!!, LocalTourMark.current("search"), icon = Icons.search, size = 44.dp)
            }
            // the Quick Access Menu, on every screen where Select opens it: beside the search, or alone at the end on a narrow screen, where the menu comes from below
            val quick = LocalQamOpen.current
            if (quick != null && quickMenu) {
                Spacer(Modifier.width(if (compact) 8.dp else if (onSearch != null) 10.dp else 12.dp))
                HButton(quick, LocalTourMark.current("qam-button"), icon = if (compact) FireIcons.quickMenuUpright else FireIcons.quickMenu, size = 44.dp)
            }
            // held upright the time and the battery are in the strip beside the camera
            if (status && !upright()) {
                Box {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(16.dp))
                        if (onArt) FireArtLabel(p.fire) { Box(Modifier.offset(x = (-4).dp).then(clock.measured)) { StatusBar() } } else Box(clock.measured) { StatusBar() }
                    }
                    // in the gap between the last round button and the time, which is 24 wide (16 before a label). The area for the finger begins where the button ends
                    if (spot != null) Box(Modifier.matchParentSize().wrapContentHeight(Alignment.CenterVertically, unbounded = true)) {
                        Box(Modifier.fillMaxWidth().height(44.dp).testTag("work-sign").workTap(spot), contentAlignment = Alignment.CenterStart) {
                            app.hearth.home.ui.firelight.FireWorkEmber(app.hearth.home.ui.firelight.FireWork.Working, p.fire, Modifier.padding(start = if (onArt) 4.dp else 8.dp), animate = spot.animate)
                        }
                    }
                }
            }
            if (last != null) { Spacer(Modifier.width(12.dp)); last() }
        }
        if (compact && hasTrailing) {
            val actions = rememberScrollState()
            // the actions go on their own row that scrolls sideways, so nothing is cut off
            Row(Modifier.fillMaxWidth().padding(sides).sideFade(actions).horizontalScroll(actions).padding(start = side, end = side, top = 4.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                trailing()
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().then(if (bleed) Modifier else Modifier.padding(sides))) { content() }
        Box(Modifier.fillMaxWidth().padding(sides)) { if (bar != null) bar() else HintBar(hints, inert) }
    }
}

/**
 * A page's name with a quiet word beside it. The name is written smaller where it doesn't fit whole ([FireType.SCREEN_TITLE_LONG]), and the word goes where there is no room for both:
 * first for the sign of running work. What counts for the name is the room it has without that sign, so it stays as it is when the sign comes and goes.
 */
@Composable
internal fun PageTitle(title: String, word: String?) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val styles = listOf(FireType.SCREEN_TITLE, FireType.SCREEN_TITLE_LONG).map { fireTitle(it, Color.Unspecified, FontWeight.SemiBold) }
    val (large, little) = remember(title, density, styles) { styles.map { measurer.measure(title, it, softWrap = false, maxLines = 1).size.width } }
    val room = LocalHeaderRoom.current
    val work = app.hearth.home.ui.firelight.LocalFireWork.current != null
    var small by remember(title, density) { mutableStateOf(large > titleRoom) }
    androidx.compose.ui.layout.Layout(
        {
            Label(title, size = if (small) FireType.SCREEN_TITLE_LONG else FireType.SCREEN_TITLE, weight = FontWeight.SemiBold)
            if (word != null) SubLabel(word, Modifier.padding(bottom = 5.dp), size = FireType.BODY, maxLines = 1)
        },
        measurePolicy = object : androidx.compose.ui.layout.MeasurePolicy {
            override fun androidx.compose.ui.layout.MeasureScope.measure(measurables: List<androidx.compose.ui.layout.Measurable>, constraints: androidx.compose.ui.unit.Constraints): androidx.compose.ui.layout.MeasureResult {
                // what the sign takes now: with the words, with the percentage, or the ember alone, which is there only once the smaller name was counted
                val sign = if (!work || room == null) 0 else when (room.size) {
                    app.hearth.home.ui.firelight.FireWorkSize.Words -> room.words + 8.dp.roundToPx()
                    app.hearth.home.ui.firelight.FireWorkSize.Percent -> room.percent + 8.dp.roundToPx()
                    else -> -1
                }
                if (sign >= 0 && constraints.hasBoundedWidth) { titleRoom = constraints.maxWidth + sign; small = large > titleRoom }
                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                val name = measurables[0].measure(loose)
                val gap = 14.dp.roundToPx()
                val beside = measurables.getOrNull(1)?.takeIf { name.width + gap + it.maxIntrinsicWidth(androidx.compose.ui.unit.Constraints.Infinity) <= constraints.maxWidth }?.measure(loose)
                val h = maxOf(name.height, beside?.height ?: 0)
                return layout(name.width + if (beside == null) 0 else gap + beside.width, h) { name.placeRelative(0, h - name.height); beside?.placeRelative(name.width + gap, h - beside.height) }
            }
            override fun androidx.compose.ui.layout.IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>, height: Int): Int = if (small) little else large
        },
    )
}

/** How much room the platform tabs leave in the header beside them, in pixels. Nothing until it is known. */
private class TabsRoom {
    var left by mutableStateOf(-1)
    /** Around the tabs. [signed]: the sign stands beside them and has its part already. Then only tabs that fill all the rest say something: they got wider, and the sign has to go. */
    fun measure(signed: Boolean, /** Room that is only there while a window is open. */ lent: androidx.compose.ui.unit.Dp) = Modifier.layout { m, c ->
        val p = m.measure(c)
        if (c.hasBoundedWidth) { if (!signed) left = c.maxWidth - lent.roundToPx() - p.width else if (p.width >= c.maxWidth) left = 0 }
        layout(p.width, p.height) { p.place(0, 0) }
    }
}

/** What the kit's sign takes in a header with its number, and the gap before it. */
@Composable
private fun signRoom(): Int {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = fireText(FireType.BODY, Color.Unspecified, FontWeight.Medium)
    val dens = androidx.compose.ui.platform.LocalDensity.current
    return remember(style, dens) { with(dens) { (8.dp + 4.dp + 8.dp + 8.dp + 5.dp).roundToPx() } + measurer.measure("100%", style, softWrap = false, maxLines = 1).size.width }
}

/** The room a page's name had last, so the next page starts with the right size. */
private var titleRoom = Int.MAX_VALUE
/** How much of the sign for running work has room in this header. */
private val LocalHeaderRoom = staticCompositionLocalOf<app.hearth.home.ui.firelight.FireWorkRoom?> { null }

/** Side margin of a screen: tighter on a narrow phone. */
@Composable
fun sidePad(): androidx.compose.ui.unit.Dp = if (LocalCompact.current) 16.dp else 28.dp

/** The one colour of a favorite star everywhere: the kit's. */
@Composable
fun favColor(): Color = LocalPal.current.fire.star

/** The star that marks a favorite on covers and in lists: the same shape as the star on the favorite button. */
@Composable
fun FavStar(modifier: Modifier = Modifier, size: Dp = 18.dp) {
    SvgIcon(Icons.star, modifier, size, favColor(), stroke = 1.2f, filled = true)
}
