package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.text.TextComposer

/** Tells the dictation what the keys of the panels did to the text it typed and will go on from. */
class TextOutside(
    private val typist: CaretListener,
    private val composer: TextComposer,
) {
    fun changed(change: TextChange) {
        if (change == TextChange.NONE) return
        typist.caretMoved()
        when (change) {
            TextChange.TYPED -> composer.typedOutside()
            TextChange.SPACED -> composer.spacedOutside()
            else -> composer.caretMoved()
        }
    }
}
