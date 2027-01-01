package app.hearth.home.ui

import app.hearth.home.ui.firelight.hearth.LocalItemFocused
import app.hearth.home.ui.firelight.hearth.HearthRunningCard
import app.hearth.home.ui.firelight.hearth.HearthRunning
import app.hearth.home.ui.firelight.FireSpec
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hearth.home.AppViewModel
import app.hearth.home.RunningApp
import kotlinx.coroutines.delay
import app.hearth.home.ui.firelight.FireType
import androidx.compose.ui.unit.sp

/**
 * The app switcher, only reachable once root is granted. A row of cards, one per running app, each with its last screen
 * and a separate Close button below it. A on the card switches to the app, A on Close stops it, Close all is in the bar.
 */
@Composable
fun SwitcherScreen(vm: AppViewModel) {
    val p = LocalPal.current
    val compact = LocalCompact.current
    // 0 on a card, 1 on a Close button, 2 on Close all: A does something different on each, and the hint says which
    var kind by remember { mutableStateOf(0) }
    // what the screen shows: it follows vm.running a moment later, so the focus can move on before a button goes
    var list by remember { mutableStateOf(vm.running) }
    var onCards by remember { mutableStateOf(false) }
    var onCloseAll by remember { mutableStateOf(false) }
    val backArrow = remember { FocusRequester() }
    LaunchedEffect(vm.running) {
        if (vm.running.isEmpty() && (onCards || onCloseAll)) {
            // the last app is gone, and with it the button that has the focus: it goes to the back arrow. Nobody pressed an arrow, so it is silent
            app.hearth.home.Sounds.tap(null) { runCatching { backArrow.requestFocus() } }
            kind = 0
        }
        list = vm.running
    }
    val reqs = remember { HashMap<Int, FocusRequester>() }
    var focusAfter by remember { mutableStateOf(-1) }

    LaunchedEffect(vm.runningState) {
        if (vm.runningState == 2 && vm.running.isNotEmpty()) { delay(120); runCatching { reqs[0]?.requestFocus() } }
    }
    LaunchedEffect(list.size) {
        if (focusAfter >= 0 && list.isNotEmpty()) {
            delay(120)
            runCatching { reqs[focusAfter.coerceAtMost(list.lastIndex)]?.requestFocus() }
            focusAfter = -1
        }
    }

    // while it is looking and when no app is open A has nothing to do; "Try again" is a button like any other
    val some = vm.runningState == 2 && list.isNotEmpty()
    val aHint = when { vm.runningState == 3 -> "Select"; !some -> null; kind == 1 -> "Close"; kind == 2 -> "Close all"; else -> "Switch to" }
    val hints = listOfNotNull(aHint?.let { "A" to it }, "B" to "Back")

    Frame(
        "Running apps", hints,
        headerCenter = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Label("Running apps", size = FireType.SCREEN_TITLE, weight = FontWeight.SemiBold)
                if (vm.runningState == 2) SubLabel(list.size.toString() + " open", maxLines = 1)
            }
        },
        status = true,
        hasTrailing = false,
        backModifier = Modifier.focusRequester(backArrow),
        bar = {
            // Close all in the middle, the hints at the right
            Box(Modifier.fillMaxWidth().heightIn(min = FireSpec.BAR), contentAlignment = Alignment.Center) {
                HintBar(hints)
                if (some) HButton({ vm.confirmCloseAll() }, Modifier.onFocusChanged { onCloseAll = it.hasFocus }, label = "Close all", size = 42.dp, onFocus = { kind = 2 })
            }
        },
    ) {
        when {
            vm.runningState == 1 -> EmptyState("Looking for running apps…", "This takes a moment.")
            vm.runningState == 3 -> EmptyState("Root did not answer", "Check that Hearth is allowed in Magisk, then try again.") {
                CButton("Try again", { vm.requestRoot { ok -> if (ok) vm.loadRunning() } }, Modifier.focusRequester(rememberAutoFocus()), page = true)
                CButton("Back", { vm.back() })
            }
            list.isEmpty() -> EmptyState("No other apps are open", "Apps you start show up here.")
            else -> {
                val w = if (compact) 200.dp else 236.dp
                LazyRow(
                    Modifier.fillMaxSize().onFocusChanged { onCards = it.hasFocus }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = sidePad(), vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(list, key = { _, a -> a.pkg }) { i, a ->
                        Column(Modifier.width(w), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            AppCard(a, Modifier.focusRequester(reqs.getOrPut(i) { FocusRequester() }), { kind = 0 }) { vm.openApp(a.pkg) }
                            FocusBox(
                                { focusAfter = i; vm.closeRunning(a) },
                                Modifier.fillMaxWidth().heightIn(min = 44.dp), RoundedCornerShape(50), background = p.surface, onFocus = { kind = 1 },
                            ) {
                                Row(Modifier.align(Alignment.Center).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SvgIcon(Icons.close, size = 18.dp)
                                    Label("Close", size = FireType.BODY, weight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppCard(a: RunningApp, modifier: Modifier, onFocus: () -> Unit, onOpen: () -> Unit) {
    FocusBox(onOpen, modifier.fillMaxWidth(), plain = true, onFocus = onFocus) {
        val line = listOf(a.memory, a.ago).filter { it.isNotBlank() }.joinToString("  ·  ")
        HearthRunningCard(
            HearthRunning(a.label, line), LocalPal.current.fire, LocalItemFocused.current, animate = LocalAnim.current, pictureHeight = 132.dp,
            picture = {
                Box(Modifier.fillMaxSize().background(LocalPal.current.solid), contentAlignment = Alignment.Center) {
                    val shot = a.shot
                    if (shot != null) {
                        val img = remember(shot) { shot.asImageBitmap() }
                        Image(img, contentDescription = a.label, contentScale = if (shot.width >= shot.height) ContentScale.Crop else ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    } else AppIcon(a.pkg, 48.dp)
                }
            },
            icon = { AppIcon(a.pkg, 28.dp, bar = true) },
        )
    }
}
