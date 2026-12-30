package io.github.dizag.trackpad

import io.github.dizag.magnifier.core.text.OutletState
import io.github.dizag.magnifier.core.text.TextOutlet
import io.github.dizag.shared.Observed
import io.github.dizag.shared.TaskQueue
import io.github.dizag.trackpad.core.typing.PageTyping
import io.github.dizag.trackpad.core.typing.PageTypingState

/** Types the text of a page on the computer. Asks on the core thread; [state] is where the typing says how it goes. */
class PageOutlet(
    private val queue: TaskQueue,
    override val state: Observed<OutletState>,
    private val typing: () -> PageTyping,
) : TextOutlet {
    override fun send(text: String) = queue.post { typing().send(text) }

    override fun stop() = queue.post { typing().stop() }
}

/** The state in the words of the magnifier, which knows of no computer. */
fun PageTypingState.forOutlet(): OutletState = when (this) {
    PageTypingState.NoComputer -> OutletState.Closed
    is PageTypingState.Ready -> OutletState.Open(skipped)
    PageTypingState.Typing -> OutletState.Sending
    PageTypingState.Stopping -> OutletState.Stopping
}
