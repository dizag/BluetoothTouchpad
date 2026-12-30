package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.ports.TouchInput

/**
 * Lets a surface forget the fingers that are on it: after [drop] they say nothing more, while a
 * finger that lands later is a touch of its own.
 */
class StaleFingers(private val next: TouchInput) : TouchInput {
    /** The fingers of the last frame. */
    private var down = emptySet<Int>()
    private var stale = emptySet<Int>()

    /** [next] has not yet been told that the touch it had is over. */
    private var mustEnd = false

    /** The last frame passed on had fingers. */
    private var open = false

    /** The receiver must cancel its touch in progress by itself. */
    fun drop() {
        stale = down
        mustEnd = down.isNotEmpty()
        open = false
    }

    override fun onFrame(f: TouchFrame) {
        down = f.fingers.mapTo(mutableSetOf()) { it.id }
        // A lifted finger is forgotten: its id may be given to the next one.
        stale = stale intersect down
        val live = f.fingers.filter { it.id !in stale }
        if (live.isEmpty()) {
            // Stale fingers alone say nothing; the end of a touch that was passed on does.
            if (open || f.fingers.isEmpty() && !mustEnd) next.onFrame(f.copy(fingers = live))
        } else {
            if (mustEnd) next.onFrame(TouchFrame(f.timeMs, emptyList()))
            mustEnd = false
            next.onFrame(f.copy(fingers = live))
        }
        open = live.isNotEmpty()
    }

    override fun onCancel() {
        val onlyStale = stale.isNotEmpty() && stale.containsAll(down)
        down = emptySet()
        stale = emptySet()
        mustEnd = false
        open = false
        if (!onlyStale) next.onCancel()
    }
}
