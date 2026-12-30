package io.github.dizag.trackpad.skin

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FINGER_X = 150f
private const val FINGER_Y = 200f

class WaveTest {
    private val config = SkinConfig()
    private val mesh = HexagonGrid(config.cell).mesh(300f, 400f)
    private val wave = Wave(mesh, config)

    @Test
    fun underTheFingerNothingMoves() {
        hold(wave)
        val under = mesh.x.indices.filter { distance(it) <= 20f }
        assertTrue(under.isNotEmpty())
        for (corner in under) assertTrue(moved(corner) < 0.2f)
    }

    @Test
    fun theRingIsPushedStraightAway() {
        hold(wave)
        assertEquals(11.09f, mesh.x.indices.maxOf { moved(it) }, 0.3f)
        assertMovedStraightAwayFromTheFinger()
    }

    @Test
    fun theRingLightsUpAndTheFarCellsStayDark() {
        hold(wave)
        assertTrue(wave.glow.max() in 0.4f..1f)
        for (corner in mesh.x.indices.filter { distance(it) > 160f }) {
            assertTrue(wave.glow[corner] < 0.01f)
        }
    }

    @Test
    fun theWaveNeverFoldsTheGrid() {
        val ray = Mesh(FloatArray(200) { it.toFloat() }, FloatArray(200), IntArray(0), IntArray(0))
        val folded = Wave(ray, config)
        folded.press(0f, 0f)
        repeat(10) { folded.step(1f) }
        for (corner in 1 until ray.x.size) assertTrue(folded.x[corner] > folded.x[corner - 1])
    }

    @Test
    fun itSettlesAndThenRests() {
        // The usual frame, a slow one and one so long that everything happens in it.
        for (frame in listOf(FRAME, 0.033f, 1f)) {
            // Fingers all over the pad, so that some corner is at the ring for one of them.
            for (column in 0..6) {
                for (row in 0..8) assertRestsInPlace(column * 49f, row * 49f, frame)
            }
        }
    }

    @Test
    fun theWaveFadesWhereTheFingerWas() {
        hold(wave)
        val held = mesh.x.indices.maxOf { moved(it) }
        wave.lift()
        wave.step(FRAME)
        val fading = mesh.x.indices.maxOf { moved(it) }
        assertTrue(fading > 0.1f && fading < held, "held $held, fading $fading")
        assertMovedStraightAwayFromTheFinger()
    }

    @Test
    fun aMovingFingerLeavesATrailThatFades() {
        swipe(speed = 600f)
        val behind = mesh.x.indices.filter { mesh.x[it] < 60f && abs(mesh.y[it] - FINGER_Y) < 60f }
        val lit = behind.maxOf { wave.glow[it] }
        val grown = behind.maxOf { moved(it) }
        assertTrue(lit > 0.2f && grown > 4f, "lit $lit, grown $grown")
        repeat(180) { wave.step(FRAME) }
        assertTrue(behind.maxOf { wave.glow[it] } < lit / 10)
        assertTrue(behind.maxOf { moved(it) } < grown / 10)
    }

    @Test
    fun theRingRisesFasterThanTheTrailFades() {
        wave.press(FINGER_X, FINGER_Y)
        repeat(20) { wave.step(FRAME) }
        val risen = wave.glow.max()
        wave.lift()
        repeat(20) { wave.step(FRAME) }
        assertTrue(wave.glow.max() > risen / 2, "risen $risen, left ${wave.glow.max()}")
    }

    @Test
    fun noLineCollapsesOnTheTrail() {
        for (speed in listOf(150f, 600f, 2000f)) swipe(speed) {
            val shortest = mesh.from.indices.minOf { line ->
                val a = mesh.from[line]
                val b = mesh.to[line]
                hypot(wave.x[a] - wave.x[b], wave.y[a] - wave.y[b])
            }
            assertTrue(shortest > config.cell / 4, "shortest $shortest at $speed")
        }
    }

    /** One finger across the pad, [speed] in dp per second. */
    private fun swipe(speed: Float, eachFrame: () -> Unit = {}) {
        var x = 0f
        while (x < 300f) {
            wave.press(x, FINGER_Y)
            wave.step(FRAME)
            eachFrame()
            x += speed * FRAME
        }
    }

    @Test
    fun aFingerExactlyOnACornerGivesNumbers() {
        wave.press(mesh.x[0], mesh.y[0])
        wave.step(FRAME)
        assertTrue(wave.x.none { it.isNaN() } && wave.y.none { it.isNaN() })
        assertTrue(wave.glow.none { it.isNaN() })
    }

    private fun assertMovedStraightAwayFromTheFinger() {
        for (corner in mesh.x.indices.filter { moved(it) > 0.1f }) {
            val rayX = mesh.x[corner] - FINGER_X
            val rayY = mesh.y[corner] - FINGER_Y
            val movedX = wave.x[corner] - mesh.x[corner]
            val movedY = wave.y[corner] - mesh.y[corner]
            assertEquals(0f, (rayX * movedY - rayY * movedX) / distance(corner), 0.01f)
            assertTrue(rayX * movedX + rayY * movedY > 0f)
        }
    }

    private fun assertRestsInPlace(fingerX: Float, fingerY: Float, frame: Float) {
        val wave = Wave(mesh, config)
        wave.press(fingerX, fingerY)
        repeat(10) { wave.step(1f) }
        wave.lift()
        var seconds = frame
        while (wave.step(frame)) {
            seconds += frame
            assertTrue(seconds < 7f)
        }
        // Measured at the first frame that reports rest, as no further frame is drawn.
        for (corner in mesh.x.indices) {
            val left = hypot(wave.x[corner] - mesh.x[corner], wave.y[corner] - mesh.y[corner])
            assertTrue(left < 0.1f, "corner $corner is $left away, finger $fingerX $fingerY, frame $frame")
            assertTrue(wave.glow[corner] < 0.01f, "corner $corner is lit, frame $frame")
        }
        assertFalse(wave.step(frame))
    }

    private fun hold(wave: Wave) {
        wave.press(FINGER_X, FINGER_Y)
        repeat(10) { wave.step(1f) }
    }

    private fun distance(corner: Int) = hypot(mesh.x[corner] - FINGER_X, mesh.y[corner] - FINGER_Y)

    private fun moved(corner: Int) = hypot(wave.x[corner] - mesh.x[corner], wave.y[corner] - mesh.y[corner])
}
