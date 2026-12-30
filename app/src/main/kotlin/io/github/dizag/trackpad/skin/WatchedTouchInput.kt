package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.Finger
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.ports.TouchInput

/** Gives the touches to [next] first and only then tells [watcher] where the finger is. */
class WatchedTouchInput(
    private val next: TouchInput,
    private val watcher: TouchWatcher,
    private val fault: SkinFault,
) : TouchInput {
    override fun onFrame(f: TouchFrame) {
        next.onFrame(f)
        fault.guarded { tell(f.fingers) }
    }

    override fun onCancel() {
        next.onCancel()
        fault.guarded { watcher.lifted() }
    }

    /** Several fingers count as one in their middle. Counted by index: no iterator on this path. */
    private fun tell(fingers: List<Finger>) {
        if (fingers.isEmpty()) return watcher.lifted()
        var x = 0f
        var y = 0f
        for (i in fingers.indices) {
            x += fingers[i].x
            y += fingers[i].y
        }
        watcher.at(x / fingers.size, y / fingers.size)
    }
}
