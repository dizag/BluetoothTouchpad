package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import kotlin.test.Test
import kotlin.test.assertEquals

class ProbeRunTest {
    private val pending = ArrayDeque<(Boolean) -> Unit>()
    private var batches = 0
    private val out = object : KeyOut {
        override fun submit(
            batch: List<KeyStep>,
            onSent: (steps: Int) -> Unit,
            onDone: (completed: Boolean) -> Unit,
        ) {
            batches++
            pending += onDone
        }
    }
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

    private fun finish(completed: Boolean = true) = repeat(pending.size) { pending.removeFirst()(completed) }

    @Test
    fun allVariantsAreTypedAndCountAsAMoveOfTheCaret() {
        run.start()
        assertEquals(3, batches)
        assertEquals(1, caretMoves)
        assertEquals(listOf(ProbeState.TYPING), states)
        finish()
        assertEquals(listOf(ProbeState.TYPING, ProbeState.IDLE), states)
    }

    @Test
    fun aSecondStartWhileTypingDoesNothing() {
        run.start()
        pending.removeFirst()(true)
        run.start()
        assertEquals(3, batches)
        assertEquals(listOf(ProbeState.TYPING), states)
        finish()
        run.start()
        assertEquals(6, batches)
    }

    @Test
    fun itIsRefusedWhileADictationIsTyped() {
        dictating = true
        run.start()
        assertEquals(0, batches)
        assertEquals(0, caretMoves)
        assertEquals(listOf(ProbeState.DICTATION), states)
    }

    @Test
    fun withNoComputerNothingHappens() {
        connected = false
        run.start()
        assertEquals(0, batches)
        assertEquals(emptyList<ProbeState>(), states)
    }

    @Test
    fun aLostLinkEndsTheRun() {
        run.start()
        finish(completed = false)
        assertEquals(listOf(ProbeState.TYPING, ProbeState.IDLE), states)
    }
}
