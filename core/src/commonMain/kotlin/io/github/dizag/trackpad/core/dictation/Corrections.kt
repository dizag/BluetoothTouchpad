package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.text.TextComposer
import io.github.dizag.trackpad.core.typing.Typist

/** Takes the last dictation back, or types it again in the other language. */
internal class Corrections(
    private val typist: Typist,
    private val composer: TextComposer,
    private val signals: DictationSignals,
    private val dictating: () -> Boolean,
) {
    private var typing = false

    fun undo() = correct {
        typist.undo().also { undone ->
            if (undone) {
                composer.undoLast()
                signals.deleted()
            }
        }
    }

    fun retype() = correct { typist.retypeInOtherLanguage() }

    private fun correct(start: () -> Boolean) {
        if (typing || dictating()) return signals.stillTyping()
        if (!start()) return signals.caretElsewhere()
        typing = true
        // An empty text types nothing and takes its turn after the correction: that is its end.
        typist.type("", Language.BULGARIAN) { typing = false }
    }
}
