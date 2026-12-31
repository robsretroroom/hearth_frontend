package app.hearth.home.ui

import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.hearth.home.AppViewModel
import app.hearth.home.Dlg
import app.hearth.home.InputBus
import app.hearth.home.Pad
import app.hearth.home.Sounds
import app.hearth.home.ui.firelight.FIRE_LICENCES_WIDE
import app.hearth.home.ui.firelight.FireAboutWords
import app.hearth.home.ui.firelight.FireApp
import app.hearth.home.ui.firelight.FireBackdrop
import app.hearth.home.ui.firelight.FireLicence
import app.hearth.home.ui.firelight.FireLicencePage
import app.hearth.home.ui.firelight.FireLicences
import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.fireScreenWidth
import kotlinx.coroutines.delay

/** A line made only of dashes or equals signs, which underlines a heading in the files. An empty line takes its place; no word ever changes. */
private val ruleLine = Regex("""(?m)^[ \t]*(-{5,}|={5,})[ \t]*$""")

/** Everything Hearth contains, one entry for each part, with the texts that are copied into the app when it is built. NOTICE.md lists the same parts; a test compares them. */
internal fun licences(ctx: Context): List<FireLicence> {
    fun read(name: String) = runCatching { ctx.assets.open("licences/$name").bufferedReader().use { it.readText() } }.getOrElse { "The text could not be read. It is in the source code: $name" }
    val notice = read("NOTICE.md")
    // the part of NOTICE.md under a heading, up to the next one
    fun part(from: String, to: String?) = notice.substringAfter("\n$from\n", "").let { if (to == null) it else it.substringBefore("\n$to\n") }
    val apache = part("APACHE LICENSE 2.0", null).trim('\n')
    val isc = part("ISC LICENSE (LUCIDE)", "APACHE LICENSE 2.0").trim('\n')
    fun apache(name: String, owner: String) = FireLicence(name, "Apache License 2.0", owner, apache)
    val all = listOf(
        FireLicence("Hearth", "GPL 3.0", FireAboutWords.COPYRIGHT, notice.substringBefore("\nTHIRD-PARTY SOFTWARE\n").trim('\n') + "\n\n" + read("LICENSE").trim('\n')),
        FireLicence("Fraunces", "SIL Open Font License 1.1", "Copyright 2020 The Fraunces Project Authors", read("FRAUNCES-OFL.txt").trim('\n')),
        apache("AndroidX and Jetpack Compose", "The Android Open Source Project"),
        apache("Kotlin", "JetBrains s.r.o. and contributors"),
        apache("kotlinx.coroutines", "JetBrains s.r.o. and contributors"),
        apache("kotlinx.serialization", "JetBrains s.r.o. and contributors"),
        apache("JetBrains Annotations", "JetBrains s.r.o."),
        apache("Coil", "Coil Contributors"),
        apache("OkHttp", "Square, Inc."),
        apache("Okio", "Square, Inc."),
        apache("Accompanist", "The Android Open Source Project"),
        apache("Guava (ListenableFuture)", "The Guava Authors"),
        FireLicence("Public Suffix List", "Mozilla Public License 2.0", "Mozilla and contributors, included in OkHttp", "https://publicsuffix.org/list/public_suffix_list.dat\n\n" + (read("MPL-2.0.txt"))),
        FireLicence("Bluetooth icon from Lucide", "ISC License", "Copyright (c) Lucide Icons and Contributors", isc),
    )
    return all.map { it.copy(text = it.text.replace(ruleLine, "")) }
}

/**
 * The kit's page of licences. It is opened like a window ([Dlg.Licences]), so the focus goes back to the row that opened it; [inside] keeps it here. On a narrow
 * screen the list comes first, and a text opens on a page of its own: B leads back to the list, see [AppViewModel.back].
 */
@Composable
internal fun LicencesPage(vm: AppViewModel, dlg: Dlg.Licences, inside: Modifier) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val all = remember { licences(ctx) }
    val narrow = fireScreenWidth() < FIRE_LICENCES_WIDE
    var at by remember { mutableIntStateOf(0) }
    val open = dlg.open.takeIf { narrow }
    // turned wide: the text stands beside the list again
    LaunchedEffect(narrow) { if (!narrow) dlg.open = null }
    val anim = LocalAnim.current
    // every text starts at its top
    val scroll = remember(open ?: at) { ScrollState(0) }
    val glide = rememberGlider(scroll)
    val press by rememberUpdatedState<(Pad) -> Unit> { pad ->
        if ((!narrow || open != null) && (pad == Pad.L1 || pad == Pad.R1)) {
            // nearly a page: the last lines stay, to read on from
            val by = scroll.viewportSize * 0.8f
            Sounds.step(if (pad == Pad.R1) scroll.canScrollForward else scroll.canScrollBackward)
            glide(if (pad == Pad.R1) by else -by)
        }
    }
    LaunchedEffect(Unit) { InputBus.events.collect { if (vm.dialog === dlg) press(it) } }

    val hints = if (narrow && open == null) listOf("A" to "Open", "B" to "Back") else listOf("L1/R1" to "Scroll", "B" to "Back")
    val back: () -> Unit = { vm.back() }
    // only out of the text: a tap that arrives twice never closes the page too
    val toList: () -> Unit = { if (dlg.open != null) vm.back() }
    FireBackdrop(p.fire) {
        CompositionLocalProvider(LocalBackTap provides back) {
            Column(inside.fillMaxSize()) {
                CameraStrip()
                val body = Modifier.weight(1f).padding(LocalCameraSides.current)
                val status: @Composable () -> Unit = { if (!upright()) StatusBar() }
                if (open != null) {
                    val fr = rememberAutoFocus()
                    var onBack by remember { mutableStateOf(false) }
                    FireLicencePage(
                        all[open], p.fire, body, side = sidePad(), animate = anim, headerRight = status, textScroll = scroll, bar = false,
                        onBack = toList, backFocused = onBack, backModifier = Modifier.focusRequester(fr).onPreviewKeyEvent(scrollKeys(glide)).kitItem({ onBack = it }, onClick = toList),
                    )
                } else {
                    val rows = remember { all.map { FocusRequester() } }
                    var inList by remember { mutableStateOf(false) }
                    // back from a text the focus is on its row again
                    LaunchedEffect(Unit) { delay(80); runCatching { rows[at].requestFocus() } }
                    val mods = all.indices.map { i ->
                        Modifier.focusRequester(rows[i]).kitItem({ if (it) at = i }, quiet = !narrow) {
                            // beside the list the text of the row with the focus is there already; a finger picks a row
                            if (narrow) { at = i; dlg.open = i } else if (at != i) { Sounds.play(FireSound.Select); at = i }
                        }
                    }
                    FireLicences(
                        FireApp.Hearth, all, at, p.fire, body.onFocusChanged { inList = it.hasFocus }, side = sidePad(), animate = anim, headerRight = status, textScroll = scroll,
                        bar = false, narrow = narrow, listFocused = inList, onBack = back,
                        rowModifier = { mods[it] },
                    )
                }
                Box(Modifier.padding(LocalCameraSides.current)) { HintBar(hints) }
            }
        }
    }
}
