package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.text.TextComposer
import io.github.dizag.trackpad.core.typing.SpokenLanguage
import io.github.dizag.trackpad.core.typing.TypeResult
import io.github.dizag.trackpad.core.typing.Typist

/**
 * Types the recognised texts one at a time, in the order they were spoken, with each Enter in its
 * place between them. One at a time, so that [TextComposer.undoLast] always takes back the text
 * that did not get there.
 */
internal class Delivery(
    private val composer: TextComposer,
    private val typist: Typist,
    private val connected: () -> Boolean,
    private val signals: DictationSignals,
) {
    private sealed class Item {
        /** From before the link was lost, so the place it was meant for is gone. */
        var stale = false
    }

    private class Utterance(val spoken: SpokenLanguage) : Item() {
        /** Null until recognised. */
        var result: Recognition? = null
    }

    private class Enter : Item()

    private val waiting = ArrayDeque<Item>()
    private var typing = false
    private var delivering = false

    val isBusy: Boolean get() = typing || waiting.isNotEmpty()

    /** Takes a place in the line; the result goes to what is returned. */
    fun expect(spoken: SpokenLanguage): (Recognition) -> Unit {
        val utterance = Utterance(spoken)
        waiting.add(utterance)
        return { result ->
            if (utterance.result == null) {
                utterance.result = result
                deliver()
            }
        }
    }

    fun enter() {
        if (!connected()) return signals.noLink()
        waiting.add(Enter())
        deliver()
    }

    fun linkLost() = waiting.forEach { it.stale = true }

    private fun deliver() {
        // A typist that answers at once comes back here; the loop below goes on for it.
        if (delivering) return
        delivering = true
        while (!typing) {
            val next = waiting.firstOrNull() ?: break
            if (next is Utterance && next.result == null) break
            waiting.removeFirst()
            when (next) {
                is Utterance -> deliver(next)
                is Enter -> if (!next.stale) pressEnter()
            }
        }
        delivering = false
    }

    private fun deliver(utterance: Utterance) = when (val result = utterance.result) {
        null -> Unit
        Recognition.NoModel -> signals.noModel()
        is Recognition.Text -> deliver(result.text, utterance)
    }

    private fun deliver(text: String, from: Utterance) = when {
        text.isBlank() -> signals.nothingHeard()
        from.stale -> signals.notTyped(text)
        else -> type(composer.compose(text, from.spoken), from.spoken.writtenIn)
    }

    private fun type(text: String, language: Language) {
        typing = true
        signals.typing(text)
        typist.type(text, language) { result ->
            typing = false
            report(result)
            deliver()
        }
    }

    private fun pressEnter() {
        typing = true
        composer.caretMoved()
        signals.entered()
        typist.press(KeyStroke(Keys.ENTER)) {
            typing = false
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
