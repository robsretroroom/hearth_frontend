package app.hearth.home.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import app.hearth.home.AppData
import app.hearth.home.Crash
import app.hearth.home.Settings
import app.hearth.home.ui.firelight.FireApp
import app.hearth.home.ui.firelight.FireBackdrop
import app.hearth.home.ui.firelight.FireDimMark
import app.hearth.home.ui.firelight.FireMessage
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.FireStateScreen

/**
 * The page after a crash, before anything of Hearth is loaded. It knows only [look]: no library, no settings, no view model. So it makes no sound either, and nothing on it moves. "Continue" has
 * the focus and B does the same; it never goes on by itself. [copy] says whether the details are in the clipboard. [controller]: only for the pictures, null finds it out.
 */
@Composable
fun StoppedPage(look: Crash.Look, copy: () -> Boolean, goOn: () -> Unit, controller: Boolean? = null) {
    val s = remember(look, controller) {
        Settings(theme = look.theme, accent = look.accent, nintendoLayout = look.swapped, confirmLetter = look.letter, animations = false, controllerMode = when (controller) { null -> 0; true -> 1; false -> 2 })
    }
    app.hearth.home.ui.firelight.FireSounds.enabled = false
    HearthTheme(AppData(settings = s), still = true) {
        Sized(s) {
            val fire = LocalPal.current.fire
            // by finger nothing has the focus
            val fr = if (controller == false) remember { androidx.compose.ui.focus.FocusRequester() } else rememberAutoFocus()
            var said by remember { mutableStateOf<Boolean?>(null) }
            var times by remember { mutableIntStateOf(0) }
            LaunchedEffect(times) { if (times > 0) { kotlinx.coroutines.delay(3000); said = null } }
            BackHandler { goOn() }
            FireBackdrop(fire) {
                Layer(Unit) {
                    CompositionLocalProvider(LocalBackTap provides goOn) {
                        Frame("", listOf("A" to "Select", "B" to "Continue"), hasTrailing = false, quickMenu = false) {
                            BoxWithConstraints(Modifier.fillMaxSize()) {
                                // the logo only where the words and the buttons leave room for it, as on every empty page
                                val roomy = maxHeight > 300.dp
                                FireStateScreen(
                                    "Hearth stopped", "Something went wrong the last time. Your games and settings are safe.", fire, mark = { if (roomy) FireDimMark(FireApp.Hearth, fire) },
                                ) {
                                    CompositionLocalProvider(LocalButtonsGrow provides true) {
                                        CButton("Continue", goOn, Modifier.focusRequester(fr), page = true)
                                        CButton("Copy details", { said = copy(); times++ })
                                    }
                                }
                            }
                        }
                    }
                }
                said?.let { ok ->
                    Box(Modifier.fillMaxSize().padding(bottom = FireSpec.EDGE + if (LocalShowsHints.current) FireSpec.BAR else 0.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.BottomCenter) {
                        FireMessage(if (ok) "Copied" else "Could not copy", fire, ok = ok)
                    }
                }
            }
        }
    }
}
