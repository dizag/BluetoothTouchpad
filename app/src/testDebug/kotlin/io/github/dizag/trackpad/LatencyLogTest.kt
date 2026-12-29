package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.output.PointerOut
import io.github.dizag.trackpad.core.output.Releasable
import kotlin.test.Test
import kotlin.test.assertEquals

class LatencyLogTest {
    private var now = 0L
    private var up = true
    private val lines = mutableListOf<String>()
    private val log = LatencyLog({ now }, lines::add)
    private val link = log.link(object : HidLink {
        override fun send(report: HidReport) = up
    })
    private val pointer = log.pointer(object : PointerOut {
        override fun move(dx: Int, dy: Int) = Unit
        override fun wheel(v: Int, h: Int) = Unit
        override fun button(b: MouseButton, down: Boolean) = Unit
    })

    private val movement = HidReport.Mouse(0, 1, 0, 0, 0)

    /** A frame at [eventMs] that moves the cursor and whose report is out at [sentMs]. */
    private fun sample(eventMs: Long, sentMs: Long) {
        log.touched(eventMs)
        pointer.move(1, 0)
        now = sentMs
        link.send(movement)
    }

    /** 61 s of movement, a sample every 100 ms, taking [latency] of its number. */
    private fun move(latency: (Int) -> Long) {
        for (i in 0..600) sample(i * 100L, i * 100L + latency(i))
    }

    @Test
    fun reportsPercentilesOfSixtySecondsOfMovement() {
        move { i -> if (i == 300) 40 else if (i % 10 == 0) 8 else 2 }
        assertEquals(listOf("60 s of movement: p50 2 ms, p95 8 ms, worst 40 ms, 601 samples"), lines)
    }

    @Test
    fun aPauseStartsTheWindowAgain() {
        for (i in 0..300) sample(i * 100L, i * 100L + 30)
        for (i in 0..600) sample(40_000 + i * 100L, 40_000 + i * 100L + 3)
        assertEquals(listOf("60 s of movement: p50 3 ms, p95 3 ms, worst 3 ms, 601 samples"), lines)
    }

    @Test
    fun theOldestFrameWaitingInTheReportCounts() {
        for (i in 0..600) {
            log.touched(i * 100L)
            pointer.move(1, 0)
            log.touched(i * 100L + 4)
            pointer.move(1, 0)
            now = i * 100L + 9
            link.send(movement)
        }
        assertEquals("60 s of movement: p50 9 ms, p95 9 ms, worst 9 ms, 601 samples", lines.single())
    }

    @Test
    fun framesThatMoveNothingAndOtherReportsAreNotCounted() {
        for (i in 0..600) {
            log.touched(i * 100L - 50)
            log.touched(i * 100L)
            link.send(HidReport.Mouse(1, 0, 0, 0, 0))
            sample(i * 100L, i * 100L + 1)
        }
        assertEquals("60 s of movement: p50 1 ms, p95 1 ms, worst 1 ms, 601 samples", lines.single())
    }

    @Test
    fun aRefusedReportIsNotASample() {
        up = false
        move { 2 }
        assertEquals(emptyList(), lines)
    }

    @Test
    fun aLatencyBeyondTheHistogramIsStillTheWorst() {
        move { i -> if (i == 5) 500 else 1 }
        assertEquals("60 s of movement: p50 1 ms, p95 1 ms, worst 500 ms, 601 samples", lines.single())
    }

    /** One sample to open the window, then the movement to check, then 60 s of the rest. */
    private fun worstAfter(neverSent: () -> Unit) {
        sample(0, 2)
        neverSent()
        for (i in 5..605) sample(i * 100L, i * 100L + 2)
    }

    private val allTwo = "60 s of movement: p50 2 ms, p95 2 ms, worst 2 ms, 597 samples"

    @Test
    fun movementThatAddsUpToNothingDoesNotAgeTheNextSample() {
        worstAfter {
            log.touched(100)
            pointer.move(3, -1)
            pointer.move(-3, 1)
        }
        assertEquals(allTwo, lines.single())
    }

    private val released = mutableListOf<String>()
    private val releasable = log.releasable(object : Releasable {
        override fun releaseAll() {
            released.add("all")
        }

        override fun letGo() {
            released.add("let go")
        }

        override fun linkLost() {
            released.add("lost")
        }
    })

    @Test
    fun movementDroppedByAReleaseDoesNotAgeTheNextSample() {
        worstAfter {
            log.touched(100)
            pointer.move(1, 0)
            releasable.releaseAll()
        }
        assertEquals(allTwo, lines.single())
        assertEquals(listOf("all"), released)
    }

    @Test
    fun movementDroppedWithTheLinkDoesNotAgeTheNextSample() {
        worstAfter {
            log.touched(100)
            pointer.move(1, 0)
            releasable.linkLost()
        }
        assertEquals(allTwo, lines.single())
        assertEquals(listOf("lost"), released)
    }

    @Test
    fun movementDroppedByLettingGoDoesNotAgeTheNextSample() {
        worstAfter {
            log.touched(100)
            pointer.move(1, 0)
            releasable.letGo()
        }
        assertEquals(allTwo, lines.single())
        assertEquals(listOf("let go"), released)
    }
}
