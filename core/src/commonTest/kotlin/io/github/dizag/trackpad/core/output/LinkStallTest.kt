package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys.A
import io.github.dizag.trackpad.core.hid.Keys.B
import io.github.dizag.trackpad.core.hid.StallingLink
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
}
