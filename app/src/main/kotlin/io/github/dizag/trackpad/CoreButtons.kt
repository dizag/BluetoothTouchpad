package io.github.dizag.trackpad

import io.github.dizag.shared.TaskQueue
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.output.ButtonOut

/** Carries the presses of the visible buttons from the screen's thread to [queue]. */
class CoreButtons(
    private val queue: TaskQueue,
    /** Asked for only on the queue, where the target lives. */
    private val target: () -> ButtonOut,
) : ButtonOut {
    override fun button(b: MouseButton, down: Boolean) = queue.post { target().button(b, down) }
}
