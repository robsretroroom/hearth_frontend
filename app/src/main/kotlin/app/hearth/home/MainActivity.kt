package app.hearth.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.hearth.home.ui.AppRoot
import app.hearth.home.ui.firelight.FireController

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private var folderCb: ((String) -> Unit)? = null
    private var imageCb: ((Uri) -> Unit)? = null

    private val folderLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) Scanner.treeUriToPath(uri)?.let { folderCb?.invoke(it) }
        folderCb = null
    }
    private val imageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) imageCb?.invoke(uri)
        imageCb = null
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let {
            it.hide(WindowInsetsCompat.Type.systemBars())
            it.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        vm.pickFolder = { cb -> folderCb = cb; folderLauncher.launch(null) }
        vm.pickImage = { cb -> imageCb = cb; imageLauncher.launch("image/*") }
        FireController.start(this)
        // With the animations off everything Compose moves by itself (a list that scrolls to the focused row) is there at once, as with Android's
        // own "Remove animations". What follows a finger still moves.
        val speed = object : androidx.compose.ui.MotionDurationScale {
            override val scaleFactor: Float get() = if (!vm.moving()) 0f else android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }
        setContent(window.decorView.createLifecycleAwareWindowRecomposer(speed, lifecycle)) { AppRoot(vm) }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshApps()
        vm.resumeScan()
        vm.syncShared()
        vm.syncSticks()
        vm.checkUpdateIfDue()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home while Hearth is the home app brings the player back to the platform list.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) vm.goHome()
    }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var aDown = false
    private var aLong = false
    private val longRun = Runnable {
        val action = LongPress.current
        if (aDown && action != null) {
            aLong = true
            window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            action()
        }
    }

    private fun synthetic(e: KeyEvent, code: Int) = KeyEvent(
        e.downTime, e.eventTime, e.action, code, e.repeatCount, e.metaState, e.deviceId, e.scanCode, e.flags, e.source,
    )

    override fun dispatchTouchEvent(e: android.view.MotionEvent): Boolean {
        if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN) vm.byTouch = true
        return super.dispatchTouchEvent(e)
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (KeyEvent.isGamepadButton(e.keyCode) || e.keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_CENTER) vm.byTouch = false
        FireController.onKey(e)
        // any button skips the setup splash; the release of that button is swallowed too, so B cannot also go back
        if (vm.setupSplash || System.currentTimeMillis() - vm.splashEndedAt < 500) {
            if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) vm.endSetupSplash()
            return true
        }
        // while the "press the confirm button" dialog is open, the next A or B press decides the layout
        val dlg = vm.dialog
        if (dlg is Dlg.Info && dlg.title == AppViewModel.LEARN_CONFIRM_TITLE) {
            if (e.keyCode == KeyEvent.KEYCODE_BUTTON_A || e.keyCode == KeyEvent.KEYCODE_BUTTON_B) {
                if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) vm.learnConfirm(e.keyCode)
                return true
            }
            // nothing has the focus there, so Start is the way out with a controller
            if (e.keyCode == KeyEvent.KEYCODE_BUTTON_START) {
                if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) vm.back()
                return true
            }
            return super.dispatchKeyEvent(e)
        }
        val nintendo = vm.data.value.settings.nintendoLayout
        val confirmKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A
        val backKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B
        val xKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_Y else KeyEvent.KEYCODE_BUTTON_X
        val yKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_X else KeyEvent.KEYCODE_BUTTON_Y
        val code = e.keyCode
        val down = e.action == KeyEvent.ACTION_DOWN
        val pad: Pad? = when (code) {
            xKey -> Pad.X
            yKey -> Pad.Y
            KeyEvent.KEYCODE_BUTTON_L1 -> Pad.L1
            KeyEvent.KEYCODE_BUTTON_R1 -> Pad.R1
            KeyEvent.KEYCODE_BUTTON_START -> Pad.START
            KeyEvent.KEYCODE_BUTTON_SELECT -> Pad.SELECT
            // only while a text is typed: they move the cursor
            KeyEvent.KEYCODE_BUTTON_L2 -> if (dlg is Dlg.Text) Pad.L2 else null
            KeyEvent.KEYCODE_BUTTON_R2 -> if (dlg is Dlg.Text) Pad.R2 else null
            else -> null
        }
        // the Quick Access Menu is sliding or held by a finger: Select (below) and B turn it around, everything else waits until it stands
        if (vm.qamMoving && vm.dialog == null && pad != Pad.SELECT && (KeyEvent.isGamepadButton(code) || code in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER)) {
            if (code == backKey && e.action == KeyEvent.ACTION_UP) vm.qam = !vm.qam
            aDown = false
            handler.removeCallbacks(longRun)
            return true
        }
        if (pad != null) {
            // Select opens and closes the Quick Access Menu (when it is on). The search and the page for a text keep Select for clearing it.
            if (pad == Pad.SELECT && BuildConfig.QAM && vm.data.value.settings.qam && vm.current !is Screen.Search && dlg !is Dlg.Text && (vm.dialog == null || vm.qam)) {
                if (down && e.repeatCount == 0 && vm.dialog == null) vm.toggleQam()
                return true
            }
            // the cursor goes on while the button is held
            if (down && (e.repeatCount == 0 || pad == Pad.L2 || pad == Pad.R2)) InputBus.events.tryEmit(pad)
            return true
        }
        if (code == confirmKey) {
            // A held for half a second acts as a long press (the game menu and so on); a short press is a normal click
            if (e.action == KeyEvent.ACTION_DOWN) {
                if (e.repeatCount == 0) {
                    aLong = false
                    aDown = true
                    handler.removeCallbacks(longRun)
                    handler.postDelayed(longRun, 500)
                }
                return true
            }
            handler.removeCallbacks(longRun)
            val wasDown = aDown
            aDown = false
            if (aLong) { aLong = false; return true }
            if (wasDown) {
                super.dispatchKeyEvent(synthetic(KeyEvent(e.downTime, e.downTime, KeyEvent.ACTION_DOWN, code, 0), KeyEvent.KEYCODE_DPAD_CENTER))
                return super.dispatchKeyEvent(synthetic(e, KeyEvent.KEYCODE_DPAD_CENTER))
            }
            return true
        }
        if (code == backKey) {
            if (e.action == KeyEvent.ACTION_UP) vm.back()
            return true
        }
        return walk(e)
    }

    private var atEdge = false
    /** The arrows, as ever. When a press led nowhere, neither to another item nor to anything that answered, it sounds like the end: once, also while it is held. */
    private fun walk(e: KeyEvent): Boolean {
        if (e.keyCode !in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT || e.action != KeyEvent.ACTION_DOWN) {
            if (e.action == KeyEvent.ACTION_UP) atEdge = false
            return super.dispatchKeyEvent(e)
        }
        val answered = Sounds.count
        val at = app.hearth.home.ui.LastFocus.current
        val used = super.dispatchKeyEvent(e)
        // a dialog and the quick menu keep the focus inside and take the press for it
        val nowhere = Sounds.count == answered && app.hearth.home.ui.LastFocus.current === at && (!used || ((vm.dialog != null || vm.qamUp) && !Sounds.typing))
        if (nowhere && !atEdge) Sounds.play(app.hearth.home.ui.firelight.FireSound.Edge)
        atEdge = nowhere
        return used
    }
}
