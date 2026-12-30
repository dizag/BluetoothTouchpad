package io.github.dizag.trackpad.core.motion

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.output.PointerOut
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScrollMotionTest {
    private class Wheel : PointerOut {
        var wheelSum = 0
        var panSum = 0
        var reports = 0

        override fun wheel(v: Int, h: Int) {
            wheelSum += v
            panSum += h
            reports++
        }

        override fun move(dx: Int, dy: Int) = error("scrolling moves no pointer")

        override fun button(b: MouseButton, down: Boolean) = error("scrolling presses no button")
    }

    private val out = Wheel()
    private val sched = FakeScheduler()
    private var settings = ScrollSettings()
    private var hostWheel = HostWheel.EVEN
    /** Round numbers of its own, so that tuning the defaults does not touch these tests. */
    private var config = ScrollConfig(coarseStepDp = 12f, fineNotchDp = 40f)
    private val s = ScrollMotion(out, sched, { config }, { settings }, { hostWheel })

    @Test
    fun fineScrollUsesHighResolution() {
        s.fine = true
        s.scroll(0f, 40f, 8)
        assertEquals(120, out.wheelSum)
    }

    @Test
    fun byDefaultAStepTakes24DpAndAFineNotch80() {
        config = ScrollConfig()
        s.scroll(0f, 48f, 8)
        assertEquals(2, out.wheelSum)
        s.fine = true
        s.scroll(0f, 80f, 8)
        assertEquals(122, out.wheelSum)
    }

    @Test
    fun coarseKeepsRemainder() {
        repeat(4) { s.scroll(0f, 6f, 8) }
        assertEquals(2, out.wheelSum)
    }

    @Test
    fun windowsAndLinuxFollowTheFingers() {
        s.scroll(12f, 12f, 8)
        assertEquals(1, out.wheelSum)
        assertEquals(-1, out.panSum)
    }

    @Test
    fun macReversesBothAxes() {
        hostWheel = HostWheel.MAC
        s.scroll(60f, 60f, 8)
        assertEquals(-1, out.wheelSum)
        assertEquals(1, out.panSum)
    }

    @Test
    fun invertReversesBothAxes() {
        settings = ScrollSettings(invert = true)
        s.scroll(12f, 12f, 8)
        assertEquals(-1, out.wheelSum)
        assertEquals(1, out.panSum)
    }

    @Test
    fun speedMultipliesTheDistance() {
        settings = ScrollSettings(speed = 2f)
        s.scroll(0f, 12f, 8)
        assertEquals(2, out.wheelSum)
    }

    @Test
    fun lessThanAStepSendsNothing() {
        s.scroll(5f, 5f, 8)
        assertEquals(0, out.reports)
    }

    @Test
    fun aChangeOfDirectionOwesNothingToTheOldOne() {
        s.scroll(0f, 11f, 8)
        s.scroll(0f, -12f, 8)
        assertEquals(-1, out.wheelSum)
    }

    @Test
    fun theRemainderDoesNotCrossToTheFineSteps() {
        s.scroll(0f, 11f, 8)
        s.fine = true
        s.scroll(0f, 1f, 8)
        assertEquals(3, out.wheelSum)
    }

    @Test
    fun theRemainderDoesNotCrossToTheCoarseSteps() {
        s.fine = true
        s.scroll(0f, 0.3f, 8) // 0.9 of a unit
        s.fine = false
        s.scroll(0f, 2f, 8)
        assertEquals(0, out.wheelSum)
    }

    @Test
    fun aScrollDoesNotInheritTheRemainderOfTheOneBefore() {
        s.scroll(0f, 11f, 8)
        s.fling(0f, 0f)
        s.scroll(0f, 2f, 8)
        assertEquals(0, out.wheelSum)
    }

    @Test
    fun flingDecaysAndEnds() {
        s.fling(0f, 1f)
        assertTrue(s.isRunning())
        sched.advanceBy(3000)
        assertFalse(s.isRunning())
        // The whole way is v0 times the time constant, less the tail that is cut off: about 320 dp.
        assertTrue(out.wheelSum in 24..28, "${out.wheelSum}")
    }

    @Test
    fun aFlingSlowsDown() {
        s.fine = true
        s.fling(0f, 1f)
        sched.advanceBy(325)
        val first = out.wheelSum
        sched.advanceBy(325)
        assertTrue(out.wheelSum - first in 1 until first / 2, "$first then ${out.wheelSum - first}")
    }

    @Test
    fun aFlingStepsEveryEightMilliseconds() {
        s.fine = true
        s.fling(0f, 1f)
        sched.advanceBy(7)
        assertEquals(0, out.reports)
        sched.advanceBy(1)
        assertEquals(1, out.reports)
        sched.advanceBy(8)
        assertEquals(2, out.reports)
    }

    @Test
    fun aSlowFingerDoesNotFling() {
        s.fling(0f, 0.149f)
        assertFalse(s.isRunning())
        s.fling(0f, 0.15f)
        assertTrue(s.isRunning())
    }

    @Test
    fun aFlingGoesTheWayOfTheScroll() {
        hostWheel = HostWheel.MAC
        s.fling(1f, 1f)
        sched.advanceBy(500)
        assertTrue(out.wheelSum < 0 && out.panSum > 0, "${out.wheelSum} ${out.panSum}")
    }

    @Test
    fun noInertiaMeansNoFling() {
        settings = ScrollSettings(inertia = false)
        s.fling(0f, 1f)
        assertFalse(s.isRunning())
        sched.advanceBy(1000)
        assertEquals(0, out.reports)
    }

    @Test
    fun theStepsComeFromTheConfig() {
        config = ScrollConfig(coarseStepDp = 6f, fineNotchDp = 20f)
        s.scroll(0f, 12f, 8)
        assertEquals(2, out.wheelSum)
        s.fine = true
        s.scroll(0f, 20f, 8)
        assertEquals(122, out.wheelSum)
    }

    @Test
    fun theInertiaCurveComesFromTheConfig() {
        config = ScrollConfig(stepMs = 20, startDpPerMs = 0.5f)
        s.fling(0f, 0.4f)
        assertFalse(s.isRunning())
        s.fine = true
        s.fling(0f, 1f)
        sched.advanceBy(19)
        assertEquals(0, out.reports)
        sched.advanceBy(1)
        assertEquals(1, out.reports)

        config = ScrollConfig(decayMs = 50f, stopDpPerMs = 0.5f)
        s.fling(0f, 1f)
        sched.advanceBy(100) // e^-2 of the speed is under the new stop
        assertFalse(s.isRunning())
    }

    @Test
    fun stopIsImmediate() {
        s.fling(0f, 1f)
        sched.advanceBy(50)
        s.stop()
        val n = out.wheelSum
        assertFalse(s.isRunning())
        sched.advanceBy(1000)
        assertEquals(n, out.wheelSum)
    }
}
