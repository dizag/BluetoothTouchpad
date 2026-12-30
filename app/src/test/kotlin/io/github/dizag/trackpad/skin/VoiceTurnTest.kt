package io.github.dizag.trackpad.skin

import kotlin.math.IEEErem
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the rounding of an angle can add to a speed, in radians a second. */
private const val ROUNDING = 1e-4f

class VoiceTurnTest {
    private val config = SkinConfig()
    private val turn = VoiceTurn(config)

    /** A speed this close to the full one has settled. */
    private val settled = 0.01f * config.turnSpeed

    /** Of each step so far, in radians a second, seen from outside. */
    private val speeds = mutableListOf(0f)

    private fun run(seconds: Float, turning: Boolean = true, level: (Float) -> Float) =
        repeat((seconds / FRAME).toInt()) { frame ->
            val before = turn.turned
            turn.step(level(frame * FRAME), turning, FRAME)
            speeds += way(before, turn.turned) / FRAME
        }

    /** The shortest way between two angles, as the eye sees it. */
    private fun way(from: Float, to: Float) = (to - from).IEEErem(FULL_TURN_RADIANS)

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

        assertEquals(config.turnSpeed, speeds.last(), settled)
    }

    @Test
    fun theTraceTurnsTheOtherWayAndSlower() {
        run(seconds = 2f) { 0f }

        assertTrue(turn.turned > 0f)
        assertEquals(config.traceTurn * turn.turned, turn.traceTurned, 1e-5f)
    }

    @Test
    fun aWordAfterAPauseChangesTheDirectionWithoutAJump() {
        pause()
        run(seconds = 2f) { 0.8f }

        assertEquals(-config.turnSpeed, speeds.last(), settled)
        val most = 2 * config.turnSpeed * (1 - wayLeft(config.turnRate, FRAME))
        val changes = speeds.zipWithNext { before, after -> abs(after - before) }
        assertTrue(changes.max() <= most + ROUNDING, "${changes.max()} in one step")
    }

    @Test
    fun aSecondWordTurnsThemBack() {
        pause()
        run(seconds = 2f) { 0.8f }
        assertEquals(-config.turnSpeed, speeds.last(), settled)

        pause()
        run(seconds = 2f) { 0.8f }

        assertEquals(config.turnSpeed, speeds.last(), settled)
    }

    @Test
    fun afterTheRecordingItComesToAStop() {
        run(seconds = 2f) { 0f }
        assertEquals(config.turnSpeed, speeds.last(), settled)

        run(seconds = 2f, turning = false) { 0f }

        assertEquals(0f, speeds.last(), ROUNDING)
    }

    @Test
    fun aLoudSoundAfterTheRecordingChangesNothing() {
        run(seconds = 2f) { 0f }

        run(seconds = 0.5f, turning = false) { 0.8f }
        run(seconds = 2f) { 0.8f }

        assertEquals(config.turnSpeed, speeds.last(), settled)
    }

    @Test
    fun theNextRecordingGoesOnTheWayTheLastOneEnded() {
        pause()
        run(seconds = 1f) { 0.8f }
        run(seconds = 2f, turning = false) { 0f }

        run(seconds = 2f) { 0f }

        assertEquals(-config.turnSpeed, speeds.last(), settled)
    }

    @Test
    fun afterHoursBothAnglesAreSmallAndHaveNeverJumped() {
        val most = config.turnSpeed * FRAME + 1e-5f
        repeat(3 * 60 * 60 * 60) {
            val turned = turn.turned
            val traceTurned = turn.traceTurned

            turn.step(level = 0f, turning = true, FRAME)

            assertTrue(abs(turn.turned) <= FULL_TURN_RADIANS && abs(turn.traceTurned) <= FULL_TURN_RADIANS)
            assertTrue(way(turned, turn.turned) in 0f..most)
            assertTrue(way(traceTurned, turn.traceTurned) in -most..0f)
        }
        assertTrue(turn.turned != 0f && turn.traceTurned != 0f)
    }
}
