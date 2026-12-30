package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.Finger
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.ports.TouchInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WatchedTouchInputTest {
    private val log = mutableListOf<String>()
    private var receiverFails = false
    private var watcherFails = false
    private val reports = mutableListOf<String>()
    private val fault = SkinFault(reports::add) {}

    private val next = object : TouchInput {
        override fun onFrame(f: TouchFrame) = receive("next frame ${f.timeMs}")

        override fun onCancel() = receive("next cancel")

        private fun receive(call: String) {
            log.add(call)
            if (receiverFails) error("the link is gone")
        }
    }
    private val watcher = object : TouchWatcher {
        override fun at(x: Float, y: Float) = watch("at $x $y")

        override fun lifted() = watch("lifted")

        private fun watch(call: String) {
            log.add(call)
            if (watcherFails) throw NoClassDefFoundError()
        }
    }
    private val input = WatchedTouchInput(next, watcher, fault)

    private fun frame(timeMs: Long, vararg fingers: Finger) = input.onFrame(TouchFrame(timeMs, fingers.toList()))

    @Test
    fun theComputerHearsFirst() {
        frame(1, Finger(0, 10f, 20f))
        input.onCancel()

        assertEquals(listOf("next frame 1", "at 10.0 20.0", "next cancel", "lifted"), log)
    }

    @Test
    fun severalFingersAreTheirMiddle() {
        frame(1, Finger(0, 10f, 20f), Finger(1, 30f, 60f))
        frame(2, Finger(1, 30f, 60f))
        frame(3)
        input.onCancel()

        assertEquals(
            listOf("at 20.0 40.0", "at 30.0 60.0", "lifted", "lifted"),
            log.filterNot { it.startsWith("next") },
        )
    }

    @Test
    fun aWatcherThatThrowsStopsNothing() {
        watcherFails = true

        frame(1, Finger(0, 10f, 20f))
        frame(2, Finger(0, 10f, 20f))
        frame(3)
        input.onCancel()

        assertEquals(listOf("next frame 1", "at 10.0 20.0", "next frame 2", "next frame 3", "next cancel"), log)
        assertEquals(listOf("NoClassDefFoundError"), reports)
    }

    @Test
    fun aThrowingReportStillTurnsTheSkinOff() {
        var turnedOff = 0
        watcherFails = true
        val input = WatchedTouchInput(next, watcher, SkinFault({ error("no log") }) { turnedOff++ })

        input.onFrame(TouchFrame(1, emptyList()))
        input.onCancel()

        assertEquals(listOf("next frame 1", "lifted", "next cancel"), log)
        assertEquals(1, turnedOff)
    }

    @Test
    fun aThrowingOnFailedStopsNothing() {
        watcherFails = true
        val input = WatchedTouchInput(next, watcher, SkinFault(reports::add) { error("no screen") })

        input.onFrame(TouchFrame(1, emptyList()))
        input.onCancel()

        assertEquals(listOf("next frame 1", "lifted", "next cancel"), log)
        assertEquals(listOf("NoClassDefFoundError"), reports)
    }

    @Test
    fun aWakeThatThrowsIsAnErrorOfTheSkin() {
        val input = WatchedTouchInput(next, LatestTouch({ true }) { error("no thread") }, fault)

        input.onFrame(TouchFrame(1, emptyList()))

        assertEquals(listOf("next frame 1"), log)
        assertTrue(fault.failed)
    }

    @Test
    fun anErrorOfTheReceiverIsNotTheSkins() {
        receiverFails = true

        assertFailsWith<IllegalStateException> { frame(1) }
        assertFailsWith<IllegalStateException> { input.onCancel() }

        assertFalse(fault.failed)
    }

    @Test
    fun aSkinThatHangsDelaysNothing() {
        val touch = LatestTouch({ true }) {}
        val input = WatchedTouchInput(next, touch, fault)

        whileTheSkinHangs(read = { touch.read(FloatArray(2)) }) {
            repeat(1000) { input.onFrame(TouchFrame(it.toLong(), listOf(Finger(0, 1f, 2f)))) }
        }

        assertEquals(1000, log.size)
    }
}
