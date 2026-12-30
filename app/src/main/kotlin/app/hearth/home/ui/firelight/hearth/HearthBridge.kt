package app.hearth.home.ui.firelight.hearth

import app.hearth.home.ui.firelight.fireFocusFill
import app.hearth.home.ui.firelight.LocalFireBand
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.home.ui.firelight.FireFocusKind
import app.hearth.home.ui.firelight.FireMode
import app.hearth.home.ui.firelight.FirePal
import app.hearth.home.ui.firelight.fireFocus
import app.hearth.home.ui.firelight.fireGlass
import app.hearth.home.ui.firelight.firePal
import app.hearth.home.ui.firelight.fireSolid
import app.hearth.home.ui.Pal
import app.hearth.home.ui.LocalPal

/*
 * The bridge from Hearth's own drawing parts to Firelight.
 *
 * Hearth's screens are drawn by its own small kit: UiKit.kt (FocusBox, HButton, SettingRow, HintKey, HintBar). Those parts decide focus (focus requesters, onFocus,
 * long press, where focus goes) and that stays exactly as it is. Only what they draw moves to Firelight, through this
 * file:
 *
 *  1. Wrap the app's root once in [ProvideFire]: it gives every screen the Firelight palette ([LocalFire]) and type.
 *  2. In the app's own parts, replace the drawing (background, border, shadow, the focus ring) by [fireItem] and the
 *     text colours by [onItem] / [onItemSub]. Keep every focus and click modifier where it is, in the same order.
 *  3. Whole screens follow the layouts of Hearth's kit; the table in the guide (firelight_kit/FIRELIGHT.md) says which board each one follows.
 */

/** The Firelight palette of the screen being drawn. */
val LocalFire = staticCompositionLocalOf { firePal(FireMode.Dark) }

/** True inside an item that has focus. FocusBox sets it, so the kit's parts inside one know how to draw themselves. */
val LocalItemFocused = compositionLocalOf { false }

/** Gives [content] the Firelight palette of [pal], Firelight's type (Fraunces for titles) and bottom bars without a band. */
@Composable
fun ProvideFire(pal: Pal = LocalPal.current, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFire provides pal.fire, LocalFireBand provides false) { HearthFireType(content) }
}

/** What an item sits on when it is not focused. */
enum class FireSurface { Glass, Solid, Quiet, None }

/** True inside a solid card (a dialog, a menu, a tour card): buttons there are the kit's quiet ones, because glass on a solid card cannot be seen. */
val LocalOnSolid = staticCompositionLocalOf { false }

/**
 * Firelight's drawing of one focusable item, in place of the app's own background, border, shadow and ring: the focus
 * glow ([FireFocusKind.Grow] for tiles and cards, [FireFocusKind.Dense] for rows, keys, tabs and buttons), the cream
 * fill when [focused], and glass, solid or nothing otherwise. It draws only; it never takes or moves focus.
 * [rest] is another fill while not focused (a quiet active tab, the accent of a main action). [keep] is a fill that stays
 * when focused, only for the red button that switches the device off; its ring is cream then, so the focus shows.
 */
@Composable
fun Modifier.fireItem(
    focused: Boolean,
    kind: FireFocusKind = FireFocusKind.Dense,
    radius: Dp = 12.dp,
    surface: FireSurface = FireSurface.Glass,
    animate: Boolean = true,
    rest: Color? = null,
    keep: Color? = null,
): Modifier {
    val pal = LocalFire.current
    val shape = RoundedCornerShape(radius)
    return this
        .fireFocus(focused, kind, radius, if (keep != null) pal.copy(innerRing = pal.focusFill) else pal, animate)
        .clip(shape)
        .then(
            when {
                keep != null -> Modifier.background(keep, shape)
                rest != null -> Modifier.fireFocusFill(focused, pal, shape, animate, Modifier.background(rest, shape))
                else -> Modifier.fireFocusFill(
                    focused, pal, shape, animate,
                    when (surface) {
                        FireSurface.Glass -> Modifier.fireGlass(pal, shape)
                        FireSurface.Solid -> Modifier.fireSolid(pal, shape)
                        FireSurface.Quiet -> Modifier.background(pal.text.copy(alpha = 0.08f), shape).border(1.dp, pal.line, shape)
                        FireSurface.None -> Modifier
                    },
                )
            },
        )
}

/** The text colour on an item drawn by [fireItem]. */
@Composable
fun onItem(focused: Boolean): Color = LocalFire.current.let { if (focused) it.onFocus else it.text }

/** The colour of a second line on an item drawn by [fireItem]. */
@Composable
fun onItemSub(focused: Boolean): Color = LocalFire.current.let { if (focused) it.onFocusSub else it.sub }
