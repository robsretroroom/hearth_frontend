package app.hearth.home

import kotlinx.coroutines.flow.MutableSharedFlow

/** Controller buttons that Compose does not handle by itself. */
enum class Pad { L1, R1, X, Y, START, SELECT, L2, R2 }

object InputBus {
    val events = MutableSharedFlow<Pad>(extraBufferCapacity = 8)
}

/** The long-press action of the item that has the controller focus. A held A button runs it, like a long press with a finger. */
object LongPress {
    @Volatile var current: (() -> Unit)? = null
}
