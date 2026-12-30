package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys.A
import io.github.dizag.trackpad.core.hid.Keys.B
import io.github.dizag.trackpad.core.hid.StallingLink
import io.github.dizag.trackpad.core.panel.TouchedKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A computer repeats a key that stays down, a Mac after 225 ms. A link that stands still must not cause it. */
class LinkStallTest {
    private val text = List(20) { KeyStep.Tap(KeyStroke(if (it % 2 == 0) A else B)) }
    private val typed = text.flatMap { listOf(Keyboard(0, it.stroke.usage), Keyboard(0, 0)) }

    @Test
    fun aStallAtAnyMomentLeavesNoTypedKeyDown() {
        for (startMs in 0L..500L) {
            val sched = FakeScheduler()
            val link = StallingLink(sched, startMs until startMs + 700)
            Output(link, sched).submit(text) {}
            sched.advanceBy(2_000)

            assertEquals(typed, link.arrivals.map { it.report })
            val longestDownMs = link.arrivals.chunked(2).maxOf { (down, up) -> up.atMs - down.atMs }
            assertTrue(longestDownMs < 225, "a stall at $startMs ms kept a key down for $longestDownMs ms")
        }
    }

    @Test
    fun aStallAtAnyMomentLeavesNoKeyOfAPanelDown() {
        for (startMs in 0L..300L) {
            val sched = FakeScheduler()
            val link = StallingLink(sched, startMs until startMs + 700)
            val output = Output(link, sched)
            val keys = TouchedKeys<Int>(output, sched)
            // Quick typing: a finger is down for 80 ms, and the next one comes 100 ms after it.
            repeat(4) { i ->
                sched.at(i * 100L) { keys.press(A, KeyStroke(A)) }
                sched.at(i * 100L + 80) { keys.release(A) }
            }
            sched.advanceBy(2_000)

            assertEquals(List(4) { listOf(Keyboard(0, A), Keyboard(0, 0)) }.flatten(), link.arrivals.map { it.report })
            val longestDownMs = link.arrivals.chunked(2).maxOf { (down, up) -> up.atMs - down.atMs }
            assertTrue(longestDownMs < 225, "a stall at $startMs ms kept a key down for $longestDownMs ms")
        }
    }
}
