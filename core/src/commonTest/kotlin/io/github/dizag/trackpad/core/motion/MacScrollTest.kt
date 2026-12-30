package io.github.dizag.trackpad.core.motion

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.HidDescriptor
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.output.PointerOut
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the default curve makes of a Mac, which speeds the wheel up by itself. */
class MacScrollTest {
    private class Wheel : PointerOut {
        var down = 0
        var across = 0

        override fun wheel(v: Int, h: Int) {
            down += abs(v)
            across += abs(h)
        }

        override fun move(dx: Int, dy: Int) = error("scrolling moves no pointer")

        override fun button(b: MouseButton, down: Boolean) = error("scrolling presses no button")
    }

    private val out = Wheel()
    private var hostWheel = HostWheel.MAC
    private val s = ScrollMotion(out, FakeScheduler(), { ScrollConfig() }, { ScrollSettings() }, { hostWheel })

    /** Points a second a Mac scrolls for wheel steps a second, worked out from its own formula. */
    private val macScrolls = listOf(
        0f to 0f, 6f to 6f, 8f to 41f, 10f to 182f, 12f to 416f, 14f to 693f, 16f to 895f, 20f to 1300f,
        30f to 2369f, 40f to 3351f, 60f to 5323f, 80f to 7303f, 160f to 15223f,
    )

    private fun pointsFor(steps: Float): Float {
        val (from, to) = macScrolls.zipWithNext().first { (_, b) -> steps <= b.first }
        return from.second + (to.second - from.second) * (steps - from.first) / (to.first - from.first)
    }

    /** Scrolls for ten seconds at this speed; steps a second. */
    private fun stepsAt(dpPerMs: Float): Float {
        out.down = 0
        repeat(1250) { s.scroll(0f, dpPerMs * 8, 8) }
        return out.down / 10f
    }

    @Test
    fun aMacScrollsAboutAsFarAsTheFingersGoAtAnySpeed() {
        for (speed in listOf(0.05f, 0.1f, 0.2f, 0.4f, 0.8f, 1.5f, 3f)) {
            val pointsPerDp = pointsFor(stepsAt(speed)) / (speed * 1000)
            assertTrue(pointsPerDp in 0.8f..2.8f, "$pointsPerDp points per dp at $speed dp/ms")
        }
    }

    /** Four seconds at this speed on a Mac that knows the finer wheel, after two to settle: the points of each report. */
    private fun jumpsAt(dpPerMs: Float): List<Double> {
        hostWheel = HostWheel.FINER_MAC
        val mac = MacWheelModel(HidDescriptor.WHEEL_RESOLUTION)
        return (0 until 750L).map { report ->
            out.down = 0
            s.scroll(0f, dpPerMs * 8, 8)
            if (out.down == 0) 0.0 else mac.points(out.down, report * 8)
        }.drop(250)
    }

    @Test
    fun withTheFinerWheelASlowFingerNeverMakesThePageJump() {
        for (speed in listOf(0.01f, 0.02f, 0.05f, 0.1f, 0.2f)) {
            val jump = jumpsAt(speed).max()
            assertTrue(jump < 4, "$jump points at once at $speed dp/ms")
        }
    }

    @Test
    fun withTheFinerWheelAMacScrollsAboutAsFarAsTheFingersGoAtAnySpeed() {
        for (speed in listOf(0.01f, 0.02f, 0.05f, 0.1f, 0.2f, 0.4f, 0.8f, 1.5f, 3f)) {
            val pointsPerDp = jumpsAt(speed).sum() / (speed * 4000)
            assertTrue(pointsPerDp in 0.8..2.8, "$pointsPerDp points per dp at $speed dp/ms")
        }
    }

    @Test
    fun aLittleDriftScrollsNothingAcross() {
        repeat(125) { s.scroll(0.08f, 1.6f, 8) }
        assertTrue(out.down >= 10)
        assertEquals(0, out.across)
    }

    @Test
    fun fingersThatDoNotMoveScrollNothing() {
        repeat(1000) { s.scroll(0f, 0f, 8) }
        assertEquals(0, out.down)
    }

    @Test
    fun aMovementWithNoTimeIsStillScrolled() {
        s.scroll(0f, 120f, 0)
        assertEquals(2, out.down)
    }

    @Test
    fun theFineStepsAreEvenOnAMacToo() {
        s.fine = true
        s.scroll(0f, 80f, 8)
        assertEquals(120, out.down)
    }
}
