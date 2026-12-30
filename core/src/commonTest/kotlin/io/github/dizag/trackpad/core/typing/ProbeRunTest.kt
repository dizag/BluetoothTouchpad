package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.output.FakeKeyOut
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import kotlin.test.Test
import kotlin.test.assertEquals

class ProbeRunTest {
    private val out = FakeKeyOut().apply { atOnce = false }
    private var connected = true
    private var dictating = false
    private var caretMoves = 0
    private val states = mutableListOf<ProbeState>()
    private val run = ProbeRun(
        LayoutProbe(out, { false }, { LanguageSwitch.Manual }),
        connected = { connected },
        dictating = { dictating },
        caret = CaretListener { caretMoves++ },
        onState = { states += it },
    )

    private fun finish(completed: Boolean = true) = repeat(out.waiting) { out.finish(completed) }

    @Test
    fun allVariantsAreTypedAndCountAsAMoveOfTheCaret() {
        run.start()
        assertEquals(3, out.batches.size)
        assertEquals(1, caretMoves)
        assertEquals(listOf(ProbeState.TYPING), states)
        finish()
        assertEquals(listOf(ProbeState.TYPING, ProbeState.IDLE), states)
    }

    @Test
    fun aSecondStartWhileTypingDoesNothing() {
        run.start()
        out.finish()
        run.start()
        assertEquals(3, out.batches.size)
        assertEquals(listOf(ProbeState.TYPING), states)
        finish()
        run.start()
        assertEquals(6, out.batches.size)
    }

    @Test
    fun itIsRefusedWhileADictationIsTyped() {
        dictating = true
        run.start()
        assertEquals(0, out.batches.size)
        assertEquals(0, caretMoves)
        assertEquals(listOf(ProbeState.DICTATION), states)
    }

    @Test
    fun withNoComputerNothingHappens() {
        connected = false
        run.start()
        assertEquals(0, out.batches.size)
        assertEquals(emptyList<ProbeState>(), states)
    }

    @Test
    fun aLostLinkEndsTheRun() {
        run.start()
        finish(completed = false)
        assertEquals(listOf(ProbeState.TYPING, ProbeState.IDLE), states)
    }
}
