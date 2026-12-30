package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState

/** Whether the text of a page can be typed now. */
sealed interface PageTypingState {
    data object NoComputer : PageTypingState

    /** [skipped] are the characters of the last text that the computer's layout has no key for. */
    data class Ready(val skipped: String = "") : PageTypingState

    data object Typing : PageTypingState

    /** No more is typed after the piece that is on its way. */
    data object Stopping : PageTypingState
}

/**
 * Types the text of a page, one text at a time, while a computer is connected. A text that lost its
 * link is not gone on with. Lives on the core thread; the first state is reported at once.
 *
 * [onTyped] says that a text is over and that all or a part of it may be on the computer. It is not
 * called for a text that lost its link.
 */
class PageTyping(
    private val typing: TextTyping,
    private val keys: ComputerKeys,
    private val connected: () -> Boolean,
    private val onTyped: () -> Unit,
    private val onState: (PageTypingState) -> Unit,
) : LinkListener {
    private var run: PieceRun? = null
    private var state = notTyping()
        set(value) {
            if (value == field) return
            field = value
            onState(value)
        }

    init {
        onState(state)
    }

    fun send(text: String) {
        if (state !is PageTypingState.Ready || !connected()) return
        val pieces = piecesOf(text.withPlainMarks().withKeyedMarks(keys))
        if (pieces.isEmpty()) return
        val begun = PieceRun(typing, pieces, ::ended)
        run = begun
        state = PageTypingState.Typing
        begun.start()
    }

    /** The piece being typed still ends: no more are given. */
    fun stop() {
        val stopped = run ?: return
        stopped.stop()
        state = PageTypingState.Stopping
    }

    override fun onState(s: LinkState) {
        if (s !is LinkState.Connected) {
            run?.abandon()
            run = null
            state = PageTypingState.NoComputer
        } else if (state == PageTypingState.NoComputer) {
            state = PageTypingState.Ready()
        }
    }

    private fun ended(skipped: String) {
        run = null
        if (connected()) onTyped()
        state = notTyping(skipped)
    }

    private fun notTyping(skipped: String = ""): PageTypingState =
        if (connected()) PageTypingState.Ready(skipped) else PageTypingState.NoComputer
}
