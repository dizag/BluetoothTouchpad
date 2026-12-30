package io.github.dizag.trackpad

import io.github.dizag.shared.TaskQueue
import io.github.dizag.trackpad.core.dictation.DictationActions
import io.github.dizag.trackpad.core.typing.SpokenLanguage

/** Carries what the owner does about dictation from the screen's thread to [queue]. */
class CoreDictationInput(
    private val queue: TaskQueue,
    /** Asked for only on the queue, where the target lives. */
    private val target: () -> DictationActions,
) : DictationActions {
    override fun press(spoken: SpokenLanguage) = queue.post { target().press(spoken) }

    override fun release(spoken: SpokenLanguage) = queue.post { target().release(spoken) }

    override fun cancel(spoken: SpokenLanguage) = queue.post { target().cancel(spoken) }

    override fun enter() = queue.post { target().enter() }

    override fun undo() = queue.post { target().undo() }

    override fun retype() = queue.post { target().retype() }
}
