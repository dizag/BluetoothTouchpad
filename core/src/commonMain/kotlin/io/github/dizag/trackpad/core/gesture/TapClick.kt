package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.hid.MouseButton

/**
 * The click of a one finger tap, sent at once, and the memory of it: a touch that lands soon after
 * a tap drags if it moves. The computer has then heard a click and a press, a double click whose
 * button stays down, so in a text the drag selects whole words.
 */
internal class TapClick(
    private val config: () -> GestureConfig,
    private val emit: (Intent) -> Unit,
) {
    private var tappedMs: Long? = null
    private var follows = false

    fun tap(timeMs: Long) {
        tappedMs = timeMs
        emit(Intent.Click(MouseButton.LEFT))
    }

    /** Another touch begins at [timeMs]. */
    fun land(timeMs: Long) {
        val tapped = tappedMs
        tappedMs = null
        follows = config().tapDrag && tapped != null && timeMs - tapped <= config().tapDragMs
    }

    /** True once if the touch landed soon after a tap. */
    fun take(): Boolean = follows.also { forget() }

    /** The touch is something else, or the tap did not count. */
    fun forget() {
        tappedMs = null
        follows = false
    }
}
