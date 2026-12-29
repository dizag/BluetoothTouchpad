package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.dictation.DictationActions

/** Carries what the owner does about dictation from the screen's thread to [queue]. */
class CoreDictationInput(
    private val queue: TaskQueue,
    /** Asked for only on the queue, where the target lives. */
    private val target: () -> DictationActions,
) : DictationActions {
    override fun press() = queue.post { target().press() }

    override fun release() = queue.post { target().release() }

    override fun undo() = queue.post { target().undo() }

    override fun retype() = queue.post { target().retype() }
}
