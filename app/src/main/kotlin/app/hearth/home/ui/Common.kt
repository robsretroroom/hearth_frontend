package app.hearth.home.ui

import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.hearth.LocalItemFocused
import app.hearth.home.ui.firelight.fireLightOutline
import app.hearth.home.ui.firelight.fireInk
import app.hearth.home.ui.firelight.fireGlass
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import app.hearth.home.AppViewModel
import app.hearth.home.ui.firelight.hearth.LocalFire
import app.hearth.home.InputBus
import app.hearth.home.Pad
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File

/** Gives a controller something to be on as soon as a screen appears. */
@Composable
fun rememberAutoFocus(key: Any? = Unit): FocusRequester {
    val fr = remember { FocusRequester() }
    LaunchedEffect(key) {
        delay(80)
        runCatching { fr.requestFocus() }
    }
    return fr
}

/** Listens for the controller buttons that Compose does not handle (L1, R1, X, Y and so on). */
@Composable
fun PadEffect(vm: AppViewModel, onPad: (Pad) -> Unit) {
    val handler by rememberUpdatedState(onPad)
    LaunchedEffect(Unit) {
        InputBus.events.collect { 
            // the press that has just closed a menu isn't one for the page below it
            if (vm.dialog == null && vm.dialogSeen == null && vm.padsFree() && vm.launching == null && !vm.qamUp) app.hearth.home.Sounds.tap(null) { vm.padNow = true; try { handler(it) } finally { vm.padNow = false } }
        }
    }
}

fun ratioValue(r: String): Float {
    val parts = r.split(":")
    val w = parts.getOrNull(0)?.toFloatOrNull() ?: 3f
    val h = parts.getOrNull(1)?.toFloatOrNull() ?: 4f
    return if (h == 0f) 0.75f else w / h
}

/** The least width of a column of covers in a grid: [tall] for the tall and square shapes, [landscape] for 4:3, [wide] for 16:9. */
fun coverColumn(ratio: String, tall: Dp, landscape: Dp, wide: Dp): Dp = when (ratio) { "16:9" -> wide; "4:3" -> landscape; else -> tall }

/**
 * A cover in a box of the given shape. With [uniform] the box shape wins over the picture: portrait pictures are cropped to fill it,
 * wide and square ones are fitted inside so nothing important is cut off. A wide box (4:3, 16:9) also crops wide ones:
 * SteamGridDB's are a little wider than 16:9, and it has no 4:3 ones. Box art of about 4:3 stays whole in 16:9.
 */
@Composable
fun CoverArt(
    file: File?, title: String, ratio: String, modifier: Modifier = Modifier, uniform: Boolean = false,
    radius: Dp = 10.dp, /** False where the name already stands on the cover. */ missingTitle: Boolean = true,
) {
    val f = LocalFire.current
    var imgRatio by remember(file) { androidx.compose.runtime.mutableFloatStateOf(0f) }
    Box(
        modifier.aspectRatio(ratioValue(ratio)).clip(RoundedCornerShape(radius)).background(f.solid),
        contentAlignment = Alignment.Center,
    ) {
        if (file != null) {
            val fit = uniform && imgRatio > 0.95f && !(imgRatio > (when (ratio) { "4:3" -> 1.2f; "16:9" -> 1.6f; else -> Float.MAX_VALUE })) && kotlin.math.abs(imgRatio - ratioValue(ratio)) > 0.12f
            AsyncImage(
                model = file, contentDescription = title,
                contentScale = if (fit) ContentScale.Fit else ContentScale.Crop,
                onSuccess = { st ->
                    val sz = st.painter.intrinsicSize
                    if (sz.width > 0f && sz.height > 0f && sz.width.isFinite() && sz.height.isFinite()) imgRatio = sz.width / sz.height
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // no picture: the kit's warm tile, with the name when there is room for it
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                app.hearth.home.ui.firelight.FireMissingCover(title, f, Modifier.fillMaxSize(), showTitle = missingTitle && maxHeight > 90.dp)
            }
        }
    }
}

/** An app icon, and whether it is a light outline (almost all of it white or very light grey, with a see-through background). */
private class LoadedIcon(val image: androidx.compose.ui.graphics.ImageBitmap, val lightOutline: Boolean)

private val iconCache = android.util.LruCache<String, LoadedIcon>(150)

/** [bar]: the icon stands beside the name in the bar of a tile ([app.hearth.home.ui.firelight.FireIconTile]), so a one-colour one flips with the text there. */
@Composable
fun AppIcon(pkg: String, size: Dp, bar: Boolean = false) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    // icons load in the background, so scrolling the app list never waits on the package manager
    val pack = app.hearth.home.IconPacks.active
    val key = "$pack|$pkg"
    val darken = LocalDarkenIcons.current
    val bmp by androidx.compose.runtime.produceState<LoadedIcon?>(iconCache.get(key), key) {
        if (value == null) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                // the icon pack's icon when it has one, else the app's own
                val themed = app.hearth.home.IconPacks.icon(ctx, pkg)
                runCatching {
                    val raw = themed ?: ctx.packageManager.getApplicationIcon(pkg).toBitmap(128, 128)
                    LoadedIcon(raw.asImageBitmap(), fireLightOutline(raw))
                }.getOrNull()
            }
            value?.let { iconCache.put(key, it) }
        }
    }
    val b = bmp
    if (b != null) {
        // a white outline would vanish on the light background, so it is drawn in the text colour there
        val dark = !p.dark && darken
        val rest = if (dark) p.text else androidx.compose.ui.graphics.Color.White
        val ink = if (bar) fireInk(LocalItemFocused.current, p.fire.onFocus, rest, LocalAnim.current) else rest
        val tint = if (b.lightOutline && (dark || ink != rest)) androidx.compose.ui.graphics.ColorFilter.tint(ink) else null
        Image(b.image, contentDescription = null, modifier = Modifier.size(size), colorFilter = tint)
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(p.surface2))
    }
}

/** The glass panel a list sits in: the margins of the screen, the panel, and its rounded clip. */
@Composable
fun Modifier.firePanel(): Modifier {
    val shape = RoundedCornerShape(app.hearth.home.ui.firelight.FireSpec.TILE_RADIUS)
    return this.padding(start = sidePad(), end = sidePad(), top = 6.dp, bottom = 8.dp).fireGlass(LocalFire.current, shape).clip(shape)
}

@Composable
fun EmptyState(title: String, body: String, content: @Composable () -> Unit = {}) {
    // everything stands in the middle: nothing is in the corner of the pill
    pillRoom()
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        // the dimmed logo only where the text and the buttons leave room for it
        val roomy = maxHeight > 300.dp
        app.hearth.home.ui.firelight.FireStateScreen(title, body, LocalFire.current, mark = { if (roomy) app.hearth.home.ui.firelight.FireDimMark(app.hearth.home.ui.firelight.FireApp.Hearth, LocalFire.current) }) {
            // the buttons grow with the focus, so they stand a little apart
            androidx.compose.runtime.CompositionLocalProvider(LocalButtonsGrow provides true) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
            }
        }
    }
}

/** The Hearth mark: a fireplace arch made of tiles with a flame, in one colour (white, dark brown on Light). [flame] scales the flame from 0 (cold) to 1 (full). */
@Composable
fun Mark(size: Dp, flame: Float = 1f) {
    app.hearth.home.ui.firelight.FireMark(app.hearth.home.ui.firelight.FireApp.Hearth, LocalFire.current, size, flame = flame)
}
