package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.TaskQueue

/** Carries the pause from any thread to [core]. */
class QueuedReconnectPause(
    private val core: TaskQueue,
    /** Asked for only on the queue, where the target lives. */
    private val target: () -> ReconnectPause,
) : ReconnectPause {
    override fun pause(ms: Long) = core.post { target().pause(ms) }

    override fun resume() = core.post { target().resume() }
}
