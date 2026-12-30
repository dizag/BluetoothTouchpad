package io.github.dizag.trackpad.ui

/**
 * A button held by one finger: the one that pressed it. Others change nothing. A hold ends either
 * with [onUp], when that finger lifts or the screen turns under it, or with [onCancel], when
 * something else interrupts it.
 */
class HoldFinger(
    private val onDown: () -> Unit,
    private val onUp: () -> Unit,
    private val onCancel: () -> Unit,
) {
    private var finger: Int? = null

    val isHeld: Boolean get() = finger != null

    fun down(id: Int) {
        if (isHeld) return
        finger = id
        onDown()
    }

    fun up(id: Int) {
        if (id == finger) end(onUp)
    }

    /** The system takes the touch or the button away; [byTurn] when that is because the screen turns. */
    fun interrupt(byTurn: Boolean) {
        if (isHeld) end(if (byTurn) onUp else onCancel)
    }

    private fun end(tell: () -> Unit) {
        finger = null
        tell()
    }
}
