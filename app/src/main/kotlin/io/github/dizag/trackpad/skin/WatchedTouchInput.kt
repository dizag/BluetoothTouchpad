package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.ports.TouchInput

/** Gives the touches to [next] first and only then tells [watcher] where the fingers are. */
class WatchedTouchInput(
    private val next: TouchInput,
    private val watcher: TouchWatcher,
    private val fault: SkinFault,
) : TouchInput {
    override fun onFrame(f: TouchFrame) {
        next.onFrame(f)
        fault.guarded { watcher.touched(f.fingers) }
    }

    override fun onCancel() {
        next.onCancel()
        fault.guarded { watcher.touched(emptyList()) }
    }
}
