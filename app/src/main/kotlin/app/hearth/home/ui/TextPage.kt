package app.hearth.home.ui

import android.content.ClipboardManager
import android.view.InputDevice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import android.view.KeyEvent as Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.home.AppViewModel
import app.hearth.home.Dlg
import app.hearth.home.InputBus
import app.hearth.home.Pad
import app.hearth.home.Sounds
import app.hearth.home.TextKind
import app.hearth.home.ui.firelight.FireBackdrop
import app.hearth.home.ui.firelight.FireField
import app.hearth.home.ui.firelight.FireKey
import app.hearth.home.ui.firelight.FireKeys
import app.hearth.home.ui.firelight.FireLines
import app.hearth.home.ui.firelight.FireLinesField
import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.FireSpec
import app.hearth.home.ui.firelight.fireGlass
import app.hearth.home.ui.firelight.fireText
import app.hearth.home.ui.firelight.hearth.LocalItemFocused
import app.hearth.home.ui.firelight.FireType
import app.hearth.home.ui.firelight.fireSearchKey

/**
 * Hearth's own keys, for the search and for every text ([TextPage]): five rows and a row of wide ones, so they fit even on a short screen held sideways.
 * [onKeys] tells whether the focus is on one of them, [onKey] on which.
 */
@Composable
internal fun HearthKeys(
    fr: FocusRequester, shift: Boolean, keyDp: Dp, keyGap: Dp, // [fr] is Q, where typing starts
    type: (Char) -> Unit, turnShift: () -> Unit, space: () -> Unit, delete: () -> Unit, clear: () -> Unit,
    onKeys: ((Boolean) -> Unit)? = null, /** The rows and the height of a key: fewer and lower on a low screen, see the kit's fireSearchLow. */ rows: List<String> = if (shift) FireKeys.SHIFTED else FireKeys.PLAIN, high: Dp = keyDp,
    onKey: ((FocusRequester) -> Unit)? = null,
) {
    val p = LocalPal.current
    val width = keyDp * 10 + keyGap * 9
    Column(Modifier.width(width).then(if (onKeys == null) Modifier else Modifier.onFocusChanged { onKeys(it.hasFocus) })) {
        rows.forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(keyGap), modifier = Modifier.padding(bottom = keyGap)) {
                row.forEachIndexed { c, ch ->
                    val own = remember { FocusRequester() }
                    FocusBox({ type(ch) }, (if (r == 1 && c == 0) Modifier.focusRequester(fr) else Modifier).focusRequester(own), onFocus = { onKey?.invoke(own) }, plain = true) {
                        FireKey(ch.toString(), p.fire, LocalItemFocused.current, size = high, width = keyDp, animate = LocalAnim.current)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
            val wide = width - keyGap * 3
            @Composable
            fun Wide(label: String, part: Float, lit: Boolean = false, onClick: () -> Unit) {
                val own = remember { FocusRequester() }
                FocusBox(onClick, Modifier.focusRequester(own), onFocus = { onKey?.invoke(own) }, plain = true) {
                    FireKey(label, p.fire, LocalItemFocused.current, size = high, width = wide * (part / 7f), lit = lit, animate = LocalAnim.current)
                }
            }
            Wide("Shift", 1.4f, shift) { turnShift() }
            Wide("Space", 3f) { space() }
            Wide("Delete", 1.4f) { delete() }
            Wide("Clear", 1.2f) { clear() }
        }
    }
}

/** The key and the gap, the same in every app: smaller ones below 800 units wide (the Retroid Classic and 4:3 handhelds). */
@Composable
internal fun keySize(): Pair<Dp, Dp> = LocalScreenSize.current.width.let { w -> fireSearchKey(w) to if (w < 800.dp) FireKeys.GAP_SMALL else FireKeys.GAP }

/**
 * Which keyboard, for every text field. Without a controller a narrow screen uses Android's. Held upright a finger always gets it, also with a
 * controller connected or built in: when it opened the field, or when it touches it ([finger]). Opened with a button, Hearth's own keys stand
 * there, because Android's can't be used with a controller.
 */
@Composable
internal fun androidKeyboard(finger: Boolean): Boolean = (LocalCompact.current && !LocalController.current) || (upright() && finger)

/** What "Paste" makes of the text on the clipboard. A key replaces the old one: behind the dots nobody sees that something is left of it. */
internal fun pasted(was: FireLines, clip: String, kind: TextKind): FireLines = when (kind) {
    TextKind.KEY -> FireLines(clip.filterNot { it.isWhitespace() || it == '\uFEFF' || it == '\u200B' })
    TextKind.LOGIN -> FireLines(clip.replace(Regex("[\\r\\n]+"), "").trim())
    TextKind.COMMAND -> was.type(oneLine(clip))
    TextKind.LINE -> was.type(clip.replace(Regex("[\\r\\n]+"), ""))
}

/** A command has no line breaks: each becomes a space, so two words don't stick together. The \ that carries a line on goes too. */
internal fun oneLine(t: String): String = t.replace(Regex("[ \\t]*\\\\?(\\r\\n|\\r|\\n)[ \\t]*"), " ")

/** Whether there is text to paste. Android is only asked what kind of thing it is; the text itself is read when "Paste" is pressed. */
@Composable
private fun rememberCanPaste(): Boolean {
    val cm = LocalContext.current.getSystemService(ClipboardManager::class.java)
    fun there() = runCatching { cm.hasPrimaryClip() && cm.primaryClipDescription?.hasMimeType("text/*") == true }.getOrDefault(false)
    var can by remember { mutableStateOf(there()) }
    DisposableEffect(cm) {
        val l = ClipboardManager.OnPrimaryClipChangedListener { can = there() }
        cm.addPrimaryClipChangedListener(l)
        onDispose { cm.removePrimaryClipChangedListener(l) }
    }
    // Android only answers the app in front: asked again on the way back from the browser the key was copied in
    val front = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(front) { if (front) can = there() }
    return can
}

/**
 * A page of its own for typing one text: Hearth's own keys at the left, the field and "Done" at the right; held upright the field above the keys. Or
 * Android's keyboard, see [androidKeyboard]. It is opened like a window ([Dlg.Text]), so the focus goes back to the row that opened it; [inside] keeps it here.
 */
@Composable
internal fun TextPage(vm: AppViewModel, t: Dlg.Text, inside: Modifier) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val shown = remember { vm.dialog }
    var at by remember(t) { mutableStateOf(FireLines(t.initial)) }
    var shift by remember { mutableStateOf(false) }
    var onKeys by remember { mutableStateOf(true) }
    var finger by remember { mutableStateOf(vm.byTouch) }
    val android = androidKeyboard(finger)
    val command = t.kind == TextKind.COMMAND
    val canPaste = rememberCanPaste()
    val fr = remember { FocusRequester() }
    val field = remember { FocusRequester() }

    fun key(s: FireSound, act: () -> Unit) { Sounds.play(s); act() }
    fun type(c: Char) = key(FireSound.Key) { at = at.type(c.toString()); shift = false }
    fun space() = key(FireSound.KeySpace) { if (at.text.isNotEmpty()) at = at.type(" ") }
    fun delete() = key(FireSound.KeyDelete) { at = at.delete() }
    fun clear() = key(FireSound.KeyDelete) { at = FireLines("") }
    fun turnShift() = key(FireSound.Key) { shift = !shift }
    fun move(by: Int) = at.move(by).let { Sounds.step(it.caret != at.caret); at = it }
    fun done() { val text = at.text; vm.dialog = null; t.onOk(text) }
    fun paste() {
        val clip = runCatching { ctx.getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString() }.getOrNull()
        if (!clip.isNullOrEmpty()) at = pasted(at, clip, t.kind)
    }

    val press by rememberUpdatedState<(Pad) -> Unit> { pad ->
        if (pad == Pad.START) Sounds.tap(FireSound.Select) { done() }
        // Android's keyboard has the other keys itself, and no hint names them then
        else if (!android) when (pad) {
            Pad.X -> delete()
            Pad.Y -> space()
            Pad.L1 -> turnShift()
            Pad.SELECT -> clear()
            Pad.L2 -> if (command) move(-1)
            Pad.R2 -> if (command) move(1)
            else -> {}
        }
    }
    LaunchedEffect(Unit) { InputBus.events.collect { if (vm.dialog === shown) press(it) } }
    // in a real text field the arrows move the cursor
    DisposableEffect(android) { Sounds.typing = android; onDispose { Sounds.typing = false } }
    LaunchedEffect(android) { kotlinx.coroutines.delay(if (android) 150 else 80); runCatching { (if (android) field else fr).requestFocus() } }

    /** A real keyboard types into Hearth's own field too. */
    fun real(e: KeyEvent): Boolean {
        val n = e.nativeKeyEvent
        if (android || (n.device?.keyboardType ?: InputDevice.KEYBOARD_TYPE_ALPHABETIC) != InputDevice.KEYBOARD_TYPE_ALPHABETIC) return false
        val down = n.action == Key.ACTION_DOWN
        when {
            n.isCtrlPressed && n.keyCode == Key.KEYCODE_V -> if (down) paste()
            n.isCtrlPressed || n.isAltPressed -> return false
            n.keyCode == Key.KEYCODE_ENTER || n.keyCode == Key.KEYCODE_NUMPAD_ENTER -> if (down && n.repeatCount == 0) done()
            n.keyCode == Key.KEYCODE_DEL -> if (down) delete()
            n.unicodeChar >= 32 -> if (down) { if (n.unicodeChar == 32) space() else type(n.unicodeChar.toChar()) }
            else -> return false
        }
        return true
    }

    val hints = buildList {
        add("A" to if (!android && onKeys) "Type" else "Select")
        // Delete, Space and Clear only do something once there is text
        val typed = !android && at.text.isNotEmpty()
        if (typed) { add("X" to "Delete"); add("Y" to "Space") }
        if (!android) add("L1" to "Shift")
        if (typed && command) add("L2/R2" to "Move")
        if (typed) add("Select" to "Clear")
        add("Start" to "Done"); add("B" to "Cancel")
    }
    // what goes first on a narrow bar. In a command moving the cursor is worth more than Space, which is on the keys too
    val wide = LocalScreenSize.current.width >= 800.dp
    fun order(k: String) = when (k) { "Y" -> if (command && !wide) 3 else 1; "L2/R2" -> 2; "L1" -> 4; "Select" -> 5; else -> 0 }
    val pad = sidePad()

    val own: @Composable ColumnScope.() -> Unit = {
        val shape = RoundedCornerShape(if (command) FireSpec.ROW_RADIUS else 50.dp)
        // a tap on the field of a screen held upright asks for Android's keyboard
        val touch = Modifier.fillMaxWidth().fingerOnly(if (upright()) ({ finger = true }) else null)
        if (android) Box(Modifier.fillMaxWidth().fireGlass(p.fire, shape).padding(horizontal = 18.dp, vertical = 11.dp)) {
            var typed by remember { mutableStateOf(TextFieldValue(at.text, TextRange(at.caret))) }
            BasicTextField(
                value = if (typed.text == at.text) typed else TextFieldValue(at.text, TextRange(at.caret)),
                onValueChange = { v -> val n = if (command) v.copy(text = v.text.replace('\n', ' ')) else v; typed = n; at = FireLines(n.text, n.selection.end) },
                textStyle = fireText(FireType.ROW, p.text).let { if (command) it.copy(lineHeight = 24.sp) else it },
                cursorBrush = SolidColor(p.accent), singleLine = !command,
                visualTransformation = if (t.secret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { done() }),
                modifier = Modifier.fillMaxWidth().then(if (command) Modifier.height(176.dp) else Modifier).focusRequester(field),
            )
        }
        else if (command) FireLinesField(at, "", p.fire, false, touch, animate = LocalAnim.current, onPlace = if (upright()) null else ({ c -> at = at.copy(caret = c) }))
        else FireField(if (t.secret) "•".repeat(at.text.length) else at.text, "", p.fire, false, touch, icon = null, height = 42.dp, animate = LocalAnim.current, typing = true)
        if (t.note != null) SubLabel(t.note, Modifier.padding(horizontal = 18.dp), FireType.BODY, 2)
        var onPaste by remember { mutableStateOf(false) }
        // there is nothing to paste any more: the button goes, but only after the focus has left it
        LaunchedEffect(canPaste) { if (!canPaste && onPaste && !runCatching { (if (android) field else fr).requestFocus() }.isSuccess) onPaste = false }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CButton("Done", { done() }, page = true)
            if (canPaste || onPaste) CButton("Paste", { paste() }, Modifier.onFocusChanged { onPaste = it.hasFocus })
        }
    }
    val keys = @Composable { val (k, g) = keySize(); HearthKeys(fr, shift, k, g, ::type, ::turnShift, ::space, ::delete, ::clear, { onKeys = it }) }

    FireBackdrop(p.fire) {
        // no Quick Access Menu here: Select clears the text
        CompositionLocalProvider(LocalBack provides ({ vm.back(); Unit }), LocalQamOpen provides null) {
            Box(inside.fillMaxSize().onPreviewKeyEvent(::real)) {
                Frame(
                    t.title, hints, status = true, hasTrailing = false,
                    // a long name still fits beside the clock
                    headerCenter = if (t.title.length <= 20) null else ({ Label(t.title, size = FireType.SCREEN_TITLE_LONG, weight = androidx.compose.ui.text.font.FontWeight.SemiBold) }),
                    bar = { HintBar(hints, order = ::order) },
                ) {
                    if (upright()) Column(Modifier.fillMaxSize().padding(horizontal = pad, vertical = FireSpec.EDGE), horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), content = own)
                        if (!android) { Spacer(Modifier.height(24.dp)); keys() }
                    } else Row(Modifier.fillMaxSize().padding(horizontal = pad, vertical = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        if (!android) keys()
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = own)
                    }
                }
            }
        }
    }
}
