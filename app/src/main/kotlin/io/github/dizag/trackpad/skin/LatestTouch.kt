package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.Finger

/** Where the fingers of the skin are, none when all are up. Told on the touch path, so it must not wait. */
fun interface TouchWatcher {
    fun touched(fingers: List<Finger>)
}

/**
 * The newest places of the fingers, for the skin's thread to read when it comes to them.
 * [wanted] is asked at every touch: one that nobody wants wakes nobody, is not kept, and takes
 * the place of the one kept before. After a change of what is wanted, the next touch of a finger
 * that is still down decides. [wake] tells the skin's thread that something is new. Neither
 * may wait.
 */
class LatestTouch(private val wanted: () -> Boolean, private val wake: () -> Unit) : TouchWatcher {
    /** A list is never changed once told, so a reader always gets the fingers of one moment. */
    @Volatile
    private var latest: List<Finger> = emptyList()

    override fun touched(fingers: List<Finger>) {
        val wanted = wanted()
        latest = if (wanted) fingers else emptyList()
        if (wanted) wake()
    }

    fun read(): List<Finger> = latest

    fun clear() {
        latest = emptyList()
    }
}
