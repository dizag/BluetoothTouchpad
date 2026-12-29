package io.github.dizag.trackpad

import io.github.dizag.trackpad.bluetooth.ManualScheduler
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class KeyTimingLogTest {
    private val clock = ManualScheduler()
    private val lines = mutableListOf<String>()
    private var sendTakesMs = 0L
    private var accepted = true
    private val radio = object : HidLink {
        override fun send(report: HidReport): Boolean {
            clock.advance(sendTakesMs)
            return accepted
        }
    }
    private val log = KeyTimingLog(radio, clock) { lines += it }

    private fun down() = log.send(HidReport.Keyboard(0, 4))
    private fun up() = log.send(HidReport.Keyboard(0, 0))

    @Test
    fun saysOnceTypingIsOverHowItWent() {
        repeat(3) {
            down()
            clock.advance(12)
            up()
            clock.advance(12)
        }
        assertEquals(emptyList<String>(), lines)
        clock.advance(1000)
        assertEquals(listOf("6 key reports: longest down 12 ms, longest gap 12 ms, slowest send 0 ms"), lines)
    }

    @Test
    fun aKeyReleasedLateIsTold() {
        down()
        clock.advance(700)
        up()
        assertEquals(listOf("a key was down for 700 ms, report 2"), lines)
    }

    @Test
    fun aSlowSendCountsAsTimeTheKeyWasDown() {
        down()
        clock.advance(12)
        sendTakesMs = 300
        up()
        clock.advance(1000)
        assertEquals(
            listOf(
                "a key was down for 312 ms, report 2",
                "2 key reports: longest down 312 ms, longest gap 12 ms, slowest send 300 ms",
            ),
            lines,
        )
    }

    @Test
    fun aReleaseTheLinkRefusedLeavesTheKeyDown() {
        down()
        clock.advance(12)
        accepted = false
        assertFalse(up())
        accepted = true
        clock.advance(100)
        up()
        assertEquals(listOf("a key was down for 112 ms, report 3"), lines)
    }

    @Test
    fun movementIsNotTimed() {
        log.send(HidReport.Mouse(0, 1, 1, 0, 0))
        clock.advance(2000)
        assertEquals(emptyList<String>(), lines)
    }

    @Test
    fun aPauseBetweenTextsIsNotAGap() {
        down()
        up()
        clock.advance(5000)
        lines.clear()
        down()
        up()
        clock.advance(1000)
        assertEquals(listOf("2 key reports: longest down 0 ms, longest gap 0 ms, slowest send 0 ms"), lines)
    }
}
