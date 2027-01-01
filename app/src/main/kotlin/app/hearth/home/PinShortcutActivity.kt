package app.hearth.home

import android.app.Activity
import android.content.pm.LauncherApps
import android.os.Bundle
import android.widget.Toast

/**
 * Emulators can "pin a shortcut" for a game. When Hearth is the home app it receives that request here.
 * The shortcut is remembered for the game the player is teaching, so it can be started later.
 */
class PinShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val la = getSystemService(LauncherApps::class.java)
            val req = la.getPinItemRequest(intent)
            val info = req?.shortcutInfo
            val gameId = LearnState.pendingGameId
            if (req != null && info != null && gameId != null && req.accept()) {
                LearnState.learned.tryEmit(gameId to (info.`package` + "|" + info.id))
                Toast.makeText(this, "Learned: " + (info.shortLabel ?: ""), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "No game is waiting for a shortcut.", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            val store = Store.of(this)
            val id = LearnState.pendingGameId
            GameStart.note(store, store.state.value.games.values.firstNotNullOfOrNull { l -> l.find { it.id == id } }?.title ?: "Shortcut", "Could not read the shortcut: " + (e.message ?: e.javaClass.simpleName))
            Toast.makeText(this, UNREAD, Toast.LENGTH_LONG).show()
        }
        finish()
    }

    internal companion object { const val UNREAD = "The shortcut could not be read. Pin it again in the emulator." }
}

object LearnState {
    @Volatile var pendingGameId: String? = null
    val learned = kotlinx.coroutines.flow.MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 4)
}
