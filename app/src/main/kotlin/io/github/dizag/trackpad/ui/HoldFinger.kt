package io.github.dizag.trackpad.ui

/** A button held by one finger: the one that pressed it. Others change nothing. */
class HoldFinger(private val actions: TalkActions) {
    private var finger: Int? = null

    val isHeld: Boolean get() = finger != null

    fun down(id: Int) {
        if (isHeld) return
        finger = id
        actions.talkDown()
    }

    fun up(id: Int) {
        if (id == finger) cancel()
    }

    fun cancel() {
        if (!isHeld) return
        finger = null
        actions.talkUp()
    }
}
