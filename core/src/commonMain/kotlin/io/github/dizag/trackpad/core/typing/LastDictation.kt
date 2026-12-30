package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.profile.Language

/** A typed text in [language] that can still be deleted: [typed] characters before the caret. */
internal data class Dictation(val text: String, val language: Language, val typed: Int)

/** Remembers the last dictation for as long as it is certain to be just before the caret. */
internal class LastDictation : CaretListener {
    var current: Dictation? = null
        private set

    /** The caret moved after the text now being typed was begun. */
    private var moved = false

    /** Something is about to be typed. */
    fun started() {
        current = null
        moved = false
    }

    /** Typing is over; [dictation] is null if it did not all arrive. */
    fun ended(dictation: Dictation?) {
        current = dictation.takeUnless { moved }
    }

    /** Returns the dictation and forgets it. */
    fun take(): Dictation? = current.also { current = null }

    override fun caretMoved() {
        current = null
        moved = true
    }
}
