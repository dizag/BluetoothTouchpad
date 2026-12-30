package io.github.dizag.trackpad.ui.panel

/**
 * Which finger is on which key. A finger stays with the key it landed on; a key is down from the
 * first of its fingers to the last.
 */
class KeyFingers(private val listener: KeyListener) {
    private val keys = mutableMapOf<Int, Int>()

    /** [key] is null for a finger that landed on none. */
    fun down(finger: Int, key: Int?) {
        if (key == null) return
        val first = key !in keys.values
        keys[finger] = key
        if (first) listener.keyDown(key)
    }

    fun up(finger: Int) {
        val key = keys.remove(finger) ?: return
        if (key !in keys.values) listener.keyUp(key)
    }

    /** Lets go of every key, with no finger lifted. */
    fun cancel() {
        val down = keys.values.toSet()
        keys.clear()
        down.forEach(listener::keyCancelled)
    }

    /** A press and a release of its own, as a screen reader clicks. */
    fun click(key: Int) {
        down(NO_FINGER, key)
        up(NO_FINGER)
    }

    private companion object {
        /** The screen numbers its fingers from 0. */
        const val NO_FINGER = -1
    }
}
