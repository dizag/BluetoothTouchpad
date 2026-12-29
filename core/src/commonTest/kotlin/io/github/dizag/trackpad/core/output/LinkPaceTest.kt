package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.HidReport.Mouse
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys.A
import io.github.dizag.trackpad.core.hid.Keys.B
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import io.github.dizag.trackpad.core.hid.SlowLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** With its own intervals the output gives Bluetooth no more than it takes: what it loses it does not tell. */
class LinkPaceTest {
    private val sched = FakeScheduler()
    private val link = SlowLink(sched)
    private val out = Output(link, sched)

    private val text = List(300) { KeyStep.Tap(KeyStroke(if (it % 2 == 0) A else B)) }
    private val typed = text.flatMap { listOf(Keyboard(0, it.stroke.usage), Keyboard(0, 0)) }

    private fun keyboard() = link.taken.filterIsInstance<Keyboard>()

    @Test
    fun aLongTextLosesNothing() {
        out.submit(text) {}
        sched.advanceBy(10_000)
        assertEquals(0, link.lost)
        assertEquals(typed, keyboard())
    }

    @Test
    fun aLongTextWhileTheFingerMovesLosesNothing() {
        out.submit(text) {}
        repeat(5_000) {
            out.move(1, 0)
            sched.advanceBy(4)
        }
        assertEquals(0, link.lost)
        assertTrue(link.mostWaiting <= 2, "waiting: ${link.mostWaiting}")
        assertEquals(typed, keyboard())
    }

    /** Neither the text nor the cursor stands still for the other; a key is two reports, a movement one. */
    @Test
    fun theTextAndTheMovementTakeTurns() {
        out.submit(text) {}
        repeat(250) {
            out.move(1, 0)
            sched.advanceBy(4)
        }
        val moves = link.taken.filterIsInstance<Mouse>().size
        assertTrue(moves in 25..35, "moves: $moves")
        assertTrue(keyboard().size in 50..70, "keys: ${keyboard().size}")
    }

    /** Fine steps at a high speed ask for more than one report can carry. */
    @Test
    fun aVeryFastScrollNeitherFloodsTheLinkNorHoldsTheKeysBack() {
        repeat(100) {
            out.wheel(400, 0)
            sched.advanceBy(8)
        }
        out.key(A, true)
        out.key(A, false)
        sched.advanceBy(100)
        assertEquals(0, link.lost)
        assertTrue(link.mostWaiting <= 5, "waiting: ${link.mostWaiting}")
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0)), keyboard())
        val sent = link.taken.size
        sched.advanceBy(1_000)
        assertEquals(sent, link.taken.size)
    }

    @Test
    fun aPauseInTheTextLeavesTheWholePaceToTheMovement() {
        out.submit(listOf(KeyStep.Tap(KeyStroke(A)), KeyStep.Pause(1_000), KeyStep.Tap(KeyStroke(B)))) {}
        repeat(200) {
            out.move(1, 0)
            sched.advanceBy(4)
        }
        val moves = link.taken.filterIsInstance<Mouse>().size
        assertTrue(moves >= 60, "moves: $moves")
    }

    @Test
    fun aClickIsSentAtOnceWhileTheFingerMoves() {
        out.move(1, 0)
        sched.advanceBy(0)
        out.button(LEFT, true)
        sched.advanceBy(0)
        assertEquals(Mouse(1, 0, 0, 0, 0), link.taken.last())
    }
}
