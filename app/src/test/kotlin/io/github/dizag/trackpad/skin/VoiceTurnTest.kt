package io.github.dizag.trackpad.skin

import kotlin.math.IEEErem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val TURN = (2 * PI).toFloat()

/** What the rounding of an angle can add to a speed, in radians a second. */
private const val ROUNDING = 1e-4f

class VoiceTurnTest {
    private val config = SkinConfig()
    private val turn = VoiceTurn(config)

    /** Of each step so far, in radians a second, seen from outside. */
    private val speeds = mutableListOf(0f)

    private fun run(seconds: Float, turning: Boolean = true, level: (Float) -> Float) =
        repeat((seconds / FRAME).toInt()) { frame ->
            val before = turn.turned
            turn.step(level(frame * FRAME), turning, FRAME)
            speeds += way(before, turn.turned) / FRAME
        }

    /** The shortest way between two angles, as the eye sees it. */
    private fun way(from: Float, to: Float) = (to - from).IEEErem(TURN)

    private fun pause() = run(seconds = 1f) { 0f }

    @Test
    fun withoutARecordingNothingTurns() {
        run(seconds = 2f, turning = false) { 0.8f }

        assertEquals(0f, turn.turned)
        assertEquals(0f, turn.traceTurned)
    }

    @Test
    fun inSilenceTheSpeedSettles() {
        run(seconds = 2f) { 0f }

        assertEquals(0.35f, speeds.last(), 0.0035f)
    }

    @Test
    fun theTraceTurnsTheOtherWayAndSlower() {
        run(seconds = 2f) { 0f }

        assertTrue(turn.turned > 0f)
        assertEquals(-0.8f * turn.turned, turn.traceTurned, 1e-5f)
    }

    @Test
    fun aWordAfterAPauseChangesTheDirectionWithoutAJump() {
        pause()
        run(seconds = 2f) { 0.8f }

        assertEquals(-config.turnSpeed, speeds.last(), 0.0035f)
        val most = 2 * config.turnSpeed * (1 - wayLeft(config.turnRate, FRAME))
        speeds.zipWithNext { before, after -> assertTrue(abs(after - before) <= most + ROUNDING, "$before to $after") }
    }

    @Test
    fun afterTheRecordingItComesToAStop() {
        run(seconds = 2f) { 0f }
        assertTrue(speeds.last() > 0.3f)

        run(seconds = 2f, turning = false) { 0f }

        assertEquals(0f, speeds.last(), ROUNDING)
    }

    @Test
    fun aLoudSoundAfterTheRecordingChangesNothing() {
        run(seconds = 2f) { 0f }

        run(seconds = 0.5f, turning = false) { 0.8f }
        run(seconds = 2f) { 0.8f }

        assertEquals(config.turnSpeed, speeds.last(), 0.0035f)
    }

    @Test
    fun theNextRecordingGoesOnTheWayTheLastOneEnded() {
        pause()
        run(seconds = 1f) { 0.8f }
        run(seconds = 2f, turning = false) { 0f }

        run(seconds = 2f) { 0f }

        assertEquals(-config.turnSpeed, speeds.last(), 0.0035f)
    }

    @Test
    fun afterHoursBothAnglesAreSmallAndHaveNeverJumped() {
        val most = config.turnSpeed * FRAME + 1e-5f
        repeat(3 * 60 * 60 * 60) {
            val turned = turn.turned
            val traceTurned = turn.traceTurned

            turn.step(level = 0f, turning = true, FRAME)

            assertTrue(abs(turn.turned) <= TURN && abs(turn.traceTurned) <= TURN)
            assertTrue(way(turned, turn.turned) in 0f..most)
            assertTrue(way(traceTurned, turn.traceTurned) in -most..0f)
        }
        assertTrue(turn.turned != 0f && turn.traceTurned != 0f)
    }
}
