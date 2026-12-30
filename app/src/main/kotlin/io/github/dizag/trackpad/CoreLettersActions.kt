package io.github.dizag.trackpad

import io.github.dizag.shared.TaskQueue
import io.github.dizag.trackpad.ui.panel.KeyActions
import io.github.dizag.trackpad.ui.panel.LettersActions

/** Carries what is done on the letters panel from the screen's thread to [queue]. */
class CoreLettersActions(
    private val queue: TaskQueue,
    /** Asked for only on the queue, where the target lives. */
    private val target: () -> LettersActions,
) : LettersActions, KeyActions<Int> by CoreKeyActions(queue, target) {
    override fun modDown(mod: Int) = queue.post { target().modDown(mod) }

    override fun modUp(mod: Int) = queue.post { target().modUp(mod) }

    override fun modCancelled(mod: Int) = queue.post { target().modCancelled(mod) }
}
