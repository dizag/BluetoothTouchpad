package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.text.TextComposer
import io.github.dizag.trackpad.core.typing.TypeResult
import io.github.dizag.trackpad.core.typing.Typist

/**
 * Types the recognised texts one at a time, in the order they were spoken. One at a time, so that
 * [TextComposer.undoLast] always takes back the text that did not get there.
 */
internal class Delivery(
    private val composer: TextComposer,
    private val typist: Typist,
    private val connected: () -> Boolean,
    private val signals: DictationSignals,
) {
    private class Utterance {
        /** Null until recognised. */
        var result: Recognition? = null

        /** Spoken before the link was lost, so the place it was meant for is gone. */
        var stale = false
    }

    private val waiting = ArrayDeque<Utterance>()
    private var typing = false
    private var delivering = false

    val isBusy: Boolean get() = typing || waiting.isNotEmpty()

    /** Takes a place in the line; the result goes to what is returned. */
    fun expect(): (Recognition) -> Unit {
        val utterance = Utterance()
        waiting.add(utterance)
        return { result ->
            if (utterance.result == null) {
                utterance.result = result
                deliver()
            }
        }
    }

    fun linkLost() = waiting.forEach { it.stale = true }

    private fun deliver() {
        // A typist that answers at once comes back here; the loop below goes on for it.
        if (delivering) return
        delivering = true
        while (!typing) {
            val next = waiting.firstOrNull() ?: break
            val result = next.result ?: break
            waiting.removeFirst()
            when (result) {
                Recognition.NoModel -> signals.noModel()
                is Recognition.Text -> deliver(result.text, next.stale)
            }
        }
        delivering = false
    }

    private fun deliver(text: String, stale: Boolean) = when {
        text.isBlank() -> signals.nothingHeard()
        stale -> signals.notTyped(text)
        else -> type(composer.compose(text))
    }

    private fun type(text: String) {
        typing = true
        signals.typing(text)
        typist.type(text) { result ->
            typing = false
            report(result)
            deliver()
        }
    }

    private fun report(result: TypeResult) {
        if (!result.completed) {
            composer.undoLast()
            if (!connected()) signals.cutOff()
        } else if (result.skipped.isNotEmpty()) {
            signals.skipped(result.skipped)
        }
    }
}
