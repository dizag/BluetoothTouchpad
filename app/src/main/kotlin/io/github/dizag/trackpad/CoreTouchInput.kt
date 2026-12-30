package io.github.dizag.trackpad

import io.github.dizag.shared.TaskQueue
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.core.session.TouchReceiver
import io.github.dizag.trackpad.ports.TouchInput

/** Carries the touches from the screen's thread to [queue], timing each frame there. */
class CoreTouchInput(
    private val queue: TaskQueue,
    private val probe: LatencyProbe,
    /** Asked for only on the queue, where the receiver lives. */
    private val receiver: () -> TouchReceiver,
) : TouchInput {
    override fun onFrame(f: TouchFrame) = queue.post {
        probe.touched(f.timeMs)
        receiver().onTouch(f)
    }

    override fun onCancel() = queue.post { receiver().onTouchCancelled() }
}
