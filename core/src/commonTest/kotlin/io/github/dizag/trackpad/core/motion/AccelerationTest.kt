package io.github.dizag.trackpad.core.motion

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AccelerationTest {
    /** Round numbers of its own, so that tuning the defaults does not touch these tests. */
    private val curve = MotionConfig(slowDpPerMs = 0.1f, slowGain = 1f, fastDpPerMs = 1.5f, fastGain = 3.5f)
    private var config = curve
    private val acc = Acceleration { config }

    @Test
    fun slowMotionKeepsFractions() {
        var x = 0
        repeat(10) { x += acc.apply(0.25f, 0f, 8).first }
        assertEquals(2, x)
    }

    @Test
    fun fractionsKeepTheirSignAndAxis() {
        var x = 0
        var y = 0
        repeat(12) {
            val (dx, dy) = acc.apply(-0.25f, 0.5f, 100)
            x += dx
            y += dy
        }
        assertEquals(-3, x)
        assertEquals(6, y)
    }

    @Test
    fun slowEndIsOneToOne() {
        assertEquals(10 to 0, acc.apply(10f, 0f, 100)) // 0.1 dp/ms
    }

    @Test
    fun fastEndIsCappedAtTheMaximum() {
        assertEquals(42 to 0, acc.apply(12f, 0f, 8)) // 1.5 dp/ms
        assertEquals(0 to -140, acc.apply(0f, -40f, 8)) // 5 dp/ms
    }

    @Test
    fun gainRisesLinearlyBetweenTheEnds() {
        assertEquals(180 to 0, acc.apply(80f, 0f, 100)) // 0.8 dp/ms is half way: 2.25
    }

    @Test
    fun speedOfTheWholeMoveDecidesTheGain() {
        assertEquals(31 to 42, acc.apply(9f, 12f, 10)) // 15 dp in 10 ms: 3.5 on both axes
    }

    @Test
    fun zeroDurationCountsAsOneMillisecond() {
        assertEquals(7 to 0, acc.apply(2f, 0f, 0))
    }

    @Test
    fun speedSettingMultipliesAndIsLimited() {
        config = curve.copy(speed = 2f)
        assertEquals(20 to 0, acc.apply(10f, 0f, 100))
        config = curve.copy(speed = 100f)
        assertEquals(40 to 0, acc.apply(10f, 0f, 100))
        config = curve.copy(speed = 0f)
        assertEquals(2 to 0, acc.apply(8f, 0f, 100))
    }

    @Test
    fun accelerationRaisesOnlyWhatIsAboveTheSlowEnd() {
        config = curve.copy(acceleration = 2f)
        assertEquals(10 to 0, acc.apply(10f, 0f, 100)) // the slow end stays
        assertEquals(280 to 0, acc.apply(80f, 0f, 100)) // half way: 1 + 2 * 1.25
        assertEquals(72 to 0, acc.apply(12f, 0f, 8)) // the fast end: 1 + 2 * 2.5
    }

    @Test
    fun accelerationIsLimited() {
        config = curve.copy(acceleration = 100f)
        assertEquals(132 to 0, acc.apply(12f, 0f, 8)) // 1 + 4 * 2.5
        config = curve.copy(acceleration = 0f)
        assertEquals(13 to 0, acc.apply(8f, 0f, 5)) // 1 + 0.25 * 2.5
    }

    @Test
    fun aShortMoveGoesFarByDefault() {
        config = MotionConfig()
        // About 10 mm in 200 ms, in steps of 8 ms: over three counts per dp.
        var x = 0
        repeat(25) { x += acc.apply(2.5f, 0f, 8).first }
        assertTrue(x in 190..215, "$x")
    }

    @Test
    fun theDefaultCurveEndsAtFive() {
        config = MotionConfig()
        assertEquals(15 to 0, acc.apply(10f, 0f, 1000))
        assertEquals(60 to 0, acc.apply(12f, 0f, 20))
    }
}
