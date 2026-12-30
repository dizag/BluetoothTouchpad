package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.profile.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LastDictationTest {
    private val last = LastDictation()
    private val typed = Dictation("а", Language.BULGARIAN, 1)

    @Test
    fun aTypedTextIsRememberedUntilTaken() {
        last.started()
        assertNull(last.current)
        last.ended(typed)
        assertEquals(typed, last.current)
        assertEquals(typed, last.take())
        assertNull(last.take())
    }

    @Test
    fun aCaretMoveForgetsItAlsoWhileItIsBeingTyped() {
        last.started()
        last.ended(typed)
        last.caretMoved()
        assertNull(last.current)

        last.started()
        last.caretMoved()
        last.ended(typed)
        assertNull(last.current)

        last.started()
        last.ended(typed)
        assertEquals(typed, last.current)
    }
}
