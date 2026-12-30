package io.github.dizag.magnifier.camera

import io.github.dizag.magnifier.core.reading.AimingLimits
import io.github.dizag.magnifier.core.reading.FrameLook
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FrameMeterTest {
    private val meter = FrameMeter()
    private val roomLight = Exposure(timeNs = 20_000_000, sensitivity = 200)

    /** Strokes of letters in lines, white between the lines, as print looks in a frame. */
    private val print = Random(7).let { random ->
        val strokes = Array(HEIGHT / 24 + 1) { BooleanArray(WIDTH + 100) }
        for (line in strokes) {
            var x = 60
            while (x < WIDTH + 40) {
                repeat(3) { line[x + it] = true }
                x += random.nextInt(5, 14)
            }
        }
        strokes
    }

    /** [soft] is over how many pixels an edge is spread, [shift] how far the page has moved to the left. */
    private fun page(soft: Int = 1, shift: Int = 0, ink: Int = 40, paper: Int = 200, rows: Int = HEIGHT): GreyFrame {
        val brightness = ByteArray(WIDTH * HEIGHT) { index ->
            val x = index % WIDTH + shift
            val y = index / WIDTH
            val inked = if (y % 24 < 14 && y < rows) (0 until soft).count { print[y / 24][x + it] } else 0
            (paper - (paper - ink) * inked / soft).toByte()
        }
        return GreyFrame(WIDTH, HEIGHT, brightness)
    }

    private fun flat(brightness: Int) = GreyFrame(WIDTH, HEIGHT, ByteArray(WIDTH * HEIGHT) { brightness.toByte() })
    private fun look(frame: GreyFrame, timeMs: Long = 0, exposure: Exposure? = roomLight): FrameLook =
        meter.look(timeMs, frame, exposure)

    private fun isSharp(frame: GreyFrame) = look(frame).sharpness >= AimingLimits.SHARP_FROM

    @Test
    fun printInFocusIsSharpAndOutOfFocusIsNot() {
        assertEquals(1f, look(page()).sharpness, 0.02f)
        assertTrue(isSharp(page(soft = 2)))
        assertFalse(isSharp(page(soft = 8)))
    }

    @Test
    fun sharpnessDoesNotDependOnTheLightOrOnHowMuchIsPrinted() {
        assertEquals(1f, look(page(ink = 20, paper = 80)).sharpness, 0.02f)
        assertEquals(1f, look(page(rows = 48)).sharpness, 0.02f)
        assertFalse(isSharp(page(soft = 8, ink = 0, paper = 255)))
    }

    @Test
    fun aTableWithNothingOnItIsNotSharp() {
        assertEquals(0f, look(flat(120)).sharpness)
        val noise = Random(1)
        val grainy = GreyFrame(WIDTH, HEIGHT, ByteArray(WIDTH * HEIGHT) { (100 + noise.nextInt(12)).toByte() })
        assertEquals(0f, look(grainy).sharpness)
    }

    @Test
    fun aHandThatTremblesIsStillAndOneThatMovesIsNot() {
        look(page())
        assertEquals(0f, look(page()).movement)
        assertTrue(look(page(shift = 1)).movement <= AimingLimits.STILL_UP_TO)
        assertTrue(look(page(shift = 16)).movement > AimingLimits.STILL_UP_TO)
    }

    @Test
    fun theSameMovementIsTheSameInALargerFrame() {
        look(page())
        val small = look(page(shift = 2)).movement
        look(page().twice())
        assertEquals(small, look(page(shift = 2).twice()).movement, 0.01f)
    }

    private fun GreyFrame.twice() = GreyFrame(
        2 * width,
        2 * height,
        ByteArray(4 * brightness.size) { brightness[it / (2 * width) / 2 * width + it % (2 * width) / 2] },
    )

    @Test
    fun lightThatIsStillChangingIsMovement() {
        look(page(ink = 20, paper = 100))
        assertTrue(look(page(ink = 40, paper = 200)).movement > AimingLimits.STILL_UP_TO)
    }

    @Test
    fun theFirstFrameIsNotKnownToBeStill() {
        assertTrue(look(page()).movement > AimingLimits.STILL_UP_TO)
    }

    @Test
    fun aFrameOfAnotherShapeIsLikeTheFirst() {
        look(page())
        val low = GreyFrame(WIDTH, HEIGHT / 2, ByteArray(WIDTH * HEIGHT / 2) { if (it % 2 == 0) 0 else 90 })
        assertTrue(look(low).movement > AimingLimits.STILL_UP_TO)
        assertTrue(look(page()).movement > AimingLimits.STILL_UP_TO)
    }

    @Test
    fun theSamePictureTakenLongerMeansADarkerPlace() {
        val lamp = look(flat(118), exposure = Exposure(20_000_000, 200)).light
        val candle = look(flat(118), exposure = Exposure(66_000_000, 3200)).light
        assertTrue(lamp > AimingLimits.DARK_BELOW, "$lamp")
        assertTrue(candle < AimingLimits.DARK_BELOW, "$candle")
        assertEquals(200f, lamp, 40f) // lux, by the rule of light meters
    }

    @Test
    fun aDarkerPictureTakenTheSameMeansADarkerPlace() {
        assertTrue(look(flat(40)).light < look(flat(118)).light)
        assertEquals(0f, look(flat(0)).light)
    }

    @Test
    fun withoutTheExposureThePictureAloneIsJudged() {
        assertTrue(look(flat(118), exposure = null).light > AimingLimits.DARK_BELOW)
        assertTrue(look(flat(15), exposure = null).light < AimingLimits.DARK_BELOW)
        assertEquals(look(flat(118), exposure = null).light, look(flat(118), exposure = Exposure(0, 0)).light)
    }

    @Test
    fun atMostTenLooksASecond() {
        val looked = (0L until 1000L step 33).filter { time -> meter.isDue(time).also { if (it) look(flat(9), time) } }
        assertEquals(listOf(0L, 132L, 264L, 396L, 528L, 660L, 792L, 924L), looked)
        assertFalse(meter.isDue(1023))
        assertTrue(meter.isDue(1024))
    }

    private companion object {
        const val WIDTH = 640
        const val HEIGHT = 480
    }
}
