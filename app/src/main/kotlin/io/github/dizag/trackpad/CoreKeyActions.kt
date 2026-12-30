package io.github.dizag.trackpad

import io.github.dizag.shared.TaskQueue
import io.github.dizag.trackpad.ui.panel.KeyActions

/** Carries the presses of keys from the screen's thread to [queue]. */
class CoreKeyActions<K>(
    private val queue: TaskQueue,
    /** Asked for only on the queue, where the target lives. */
    private val target: () -> KeyActions<K>,
) : KeyActions<K> {
    override fun keyDown(k: K) = queue.post { target().keyDown(k) }

    override fun keyUp(k: K) = queue.post { target().keyUp(k) }
}
