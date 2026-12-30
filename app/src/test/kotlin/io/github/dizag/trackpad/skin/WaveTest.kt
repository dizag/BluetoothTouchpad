package io.github.dizag.trackpad.skin

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FINGER_X = 150f
private const val FINGER_Y = 200f
private const val FRAME = 0.016f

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
        for (corner in mesh.x.indices.filter { moved(it) > 0.1f }) {
            val rayX = mesh.x[corner] - FINGER_X
            val rayY = mesh.y[corner] - FINGER_Y
            val movedX = wave.x[corner] - mesh.x[corner]
            val movedY = wave.y[corner] - mesh.y[corner]
            assertEquals(0f, (rayX * movedY - rayY * movedX) / distance(corner), 0.01f)
            assertTrue(rayX * movedX + rayY * movedY > 0f)
        }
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
        hold(wave)
        wave.lift()
        assertTrue(wave.step(FRAME))
        var seconds = FRAME
        while (wave.step(FRAME)) {
            seconds += FRAME
            assertTrue(seconds < 3f)
        }
        assertFalse(wave.step(FRAME))
        for (corner in mesh.x.indices) {
            assertTrue(abs(wave.x[corner] - mesh.x[corner]) < 0.1f)
            assertTrue(abs(wave.y[corner] - mesh.y[corner]) < 0.1f)
        }
    }

    @Test
    fun aFingerExactlyOnACornerGivesNumbers() {
        wave.press(mesh.x[0], mesh.y[0])
        wave.step(FRAME)
        assertTrue(wave.x.none { it.isNaN() } && wave.y.none { it.isNaN() })
        assertTrue(wave.glow.none { it.isNaN() })
    }

    private fun hold(wave: Wave) {
        wave.press(FINGER_X, FINGER_Y)
        repeat(10) { wave.step(1f) }
    }

    private fun distance(corner: Int) = hypot(mesh.x[corner] - FINGER_X, mesh.y[corner] - FINGER_Y)

    private fun moved(corner: Int) = hypot(wave.x[corner] - mesh.x[corner], wave.y[corner] - mesh.y[corner])
}
