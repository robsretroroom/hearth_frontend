package app.hearth.home.ui

import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.FireSplashSpec
import app.hearth.home.ui.firelight.FireSplashFrame
import app.hearth.home.ui.firelight.fireFlame
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hearth.home.Sounds

/** One stone of the arch, as an SVG path in the 48 x 48 logo box. [group] is the order the stones are set in. */
private class Stone(val d: String, val group: Int)

private val stones = listOf(
    Stone("M7.000 21.100A17 17 0 0 1 9.322 13.423L12.670 15.625A13 13 0 0 0 11.000 21.100Z", 2),
    Stone("M10.311 11.920A17 17 0 0 1 16.450 6.769L18.037 10.448A13 13 0 0 0 13.659 14.122Z", 3),
    Stone("M17.825 5.412A17.7 17.7 0 0 1 30.175 5.412L28.032 10.380A12.3 12.3 0 0 0 19.968 10.380Z", 4),
    Stone("M31.550 6.769A17 17 0 0 1 37.689 11.920L34.341 14.122A13 13 0 0 0 29.963 10.448Z", 3),
    Stone("M38.678 13.423A17 17 0 0 1 41.000 21.100L37.000 21.100A13 13 0 0 0 35.330 15.625Z", 2),
    Stone("M7.000,22.900H11.000V31.550H7.000Z", 1),
    Stone("M37.000,22.900H41.000V31.550H37.000Z", 1),
    Stone("M7.000,33.350H11.000V42.000H7.000Z", 0),
    Stone("M37.000,33.350H41.000V42.000H37.000Z", 0),
)

/** Position of [t] between [a] and [b], from 0 to 1. All times are in percent of the whole splash. */
private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)

private const val SPLASH_MS = FireSplashSpec.TOTAL_MS

/**
 * The splash that plays once after the setup: the stones are set one group at a time, an ember lights, the flame opens and
 * "Hearth" appears, then everything fades into the home screen. Any button or a tap skips it.
 */
@Composable
fun SetupSplash(vm: app.hearth.home.AppViewModel) {
    val p = LocalPal.current
    val clock = remember { Animatable(0f) }
    val paths = remember { stones.map { PathParser().parsePathString(it.d).toPath() } }
    LaunchedEffect(Unit) { clock.animateTo(100f, tween(SPLASH_MS, easing = LinearEasing)); vm.endSetupSplash() }
    // one sound for all of it: the stones and the flame are timed in it
    LaunchedEffect(Unit) { Sounds.play(FireSound.SplashHearth) }
    val t = clock.value
    val flameScale = when {
        t < 29f -> 0.18f
        t < 32f -> 0.18f + 0.10f * seg(t, 29f, 32f)
        t < 45f -> 0.28f + 0.82f * seg(t, 32f, 45f)
        t < 50f -> 1.10f - 0.10f * seg(t, 45f, 50f)
        else -> 1f
    }
    val flameAlpha = if (t < 29f) 0f else seg(t, 29f, 32f)
    // the kit's frame: the warm room, the glow, the name and the byline, and the fade into the home screen
    FireSplashFrame("Hearth", p.fire, t, Modifier.pointerInput(Unit) { detectTapGestures { vm.endSetupSplash() } }) {
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 48f
            stones.forEachIndexed { i, s ->
                val start = (4 + 7 * s.group) * 0.8f
                val a = seg(t, start, start + 4f)
                val dy = -3f * (1f - a)
                withTransform({ translate(0f, dy * u); scale(u, u, pivot = Offset.Zero) }) { drawPath(paths[i], p.fire.mark, alpha = a) }
            }
            if (flameAlpha > 0f) withTransform({ scale(u, u, pivot = Offset.Zero); scale(flameScale, flameScale, pivot = Offset(24f, 37f)) }) {
                drawPath(fireFlame, p.fire.mark, alpha = flameAlpha)
            }
        }
    }
}
