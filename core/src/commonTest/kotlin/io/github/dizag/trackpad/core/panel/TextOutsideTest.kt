package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.text.TextComposer
import io.github.dizag.trackpad.core.typing.SpokenLanguage.BULGARIAN
import kotlin.test.Test
import kotlin.test.assertEquals

class TextOutsideTest {
    private var typistHeard = 0
    private val composer = TextComposer { true }
    private val outside = TextOutside({ typistHeard++ }, composer)

    /** What is typed for "и" after "а" was dictated and [change] followed. */
    private fun nextAfter(change: TextChange): String {
        composer.compose("а", BULGARIAN)
        outside.changed(change)
        return composer.compose("и", BULGARIAN)
    }

    @Test
    fun theNextDictationGoesOnFromWhatWasTyped() {
        assertEquals(" и", nextAfter(TextChange.TYPED))
        assertEquals("и", nextAfter(TextChange.SPACED))
        assertEquals("И", nextAfter(TextChange.CARET_MOVED))
        assertEquals(" и", nextAfter(TextChange.NONE))
    }

    /** What was dictated is not right before the caret any more, so undoing it would delete other text. */
    @Test
    fun whateverChangesTheTextEndsTheUndoOfTheDictation() {
        for (change in TextChange.entries) {
            typistHeard = 0
            outside.changed(change)
            assertEquals(if (change == TextChange.NONE) 0 else 1, typistHeard, "$change")
        }
    }
}
