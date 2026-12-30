package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.Finger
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
        folded.touch(oneFinger(0f, 0f))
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
        wave.touch(NO_FINGERS)
        wave.step(FRAME)
        val fading = mesh.x.indices.maxOf { moved(it) }
        assertTrue(fading > 0.1f && fading < held, "held $held, fading $fading")
        assertMovedStraightAwayFromTheFinger()
    }

    @Test
    fun aMovingFingerLeavesATrailOfShapeAloneThatFades() {
        swipe(speed = 600f)
        val behind = mesh.x.indices.filter { mesh.x[it] < 60f && abs(mesh.y[it] - FINGER_Y) < 60f }
        val lit = behind.maxOf { wave.glow[it] }
        val grown = behind.maxOf { moved(it) }
        assertTrue(lit < 0.02f && grown > 4f, "lit $lit, grown $grown")
        repeat(180) { wave.step(FRAME) }
        assertTrue(behind.maxOf { moved(it) } < grown / 10)
    }

    @Test
    fun theRingRisesFasterThanTheTrailFades() {
        wave.touch(oneFinger(FINGER_X, FINGER_Y))
        repeat(20) { wave.step(FRAME) }
        val risen = mesh.x.indices.maxOf { moved(it) }
        wave.touch(NO_FINGERS)
        repeat(20) { wave.step(FRAME) }
        val left = mesh.x.indices.maxOf { moved(it) }
        assertTrue(left > risen / 2, "risen $risen, left $left")
    }

    @Test
    fun noLineCollapsesOnTheTrail() {
        for (speed in listOf(150f, 600f, 2000f)) swipe(speed) {
            val shortest = shortestLine(mesh, wave)
            assertTrue(shortest > config.cell / 4, "shortest $shortest at $speed")
        }
    }

    /** One finger across the pad, [speed] in dp per second. */
    private fun swipe(speed: Float, eachFrame: () -> Unit = {}) {
        var x = 0f
        while (x < 300f) {
            wave.touch(oneFinger(x, FINGER_Y))
            wave.step(FRAME)
            eachFrame()
            x += speed * FRAME
        }
    }

    @Test
    fun aFingerExactlyOnACornerGivesNumbers() {
        wave.touch(oneFinger(mesh.x[0], mesh.y[0]))
        wave.step(FRAME)
        assertTrue(wave.x.none { it.isNaN() } && wave.y.none { it.isNaN() })
        assertTrue(wave.glow.none { it.isNaN() })
    }

    @Test
    fun fingersFarApartHaveAWaveEachAndNothingMovesBetweenThem() {
        val pad = HexagonGrid(config.cell).mesh(600f, 400f)
        val both = settled(pad, Finger(0, 120f, 200f), Finger(1, 480f, 200f))
        val left = settled(pad, Finger(0, 120f, 200f))
        val right = settled(pad, Finger(0, 480f, 200f))

        for (corner in pad.x.indices) {
            val near = if (pad.x[corner] < 300f) left else right
            assertEquals(near.x[corner], both.x[corner], 0.5f)
            assertEquals(near.y[corner], both.y[corner], 0.5f)
            assertEquals(near.glow[corner], both.glow[corner], 0.05f)
        }
    }

    @Test
    fun fingersSideBySideShareOneOutlineAndNothingMovesUnderThem() {
        val fingers = arrayOf(Finger(0, 110f, 200f), Finger(1, 190f, 200f))
        val wave = settled(mesh, *fingers)

        val under = mesh.x.indices.filter { corner -> fingers.any { away(corner, it) <= 20f } }
        val pushed = mesh.x.indices.maxOf { hypot(wave.x[it] - mesh.x[it], wave.y[it] - mesh.y[it]) }
        assertTrue(under.isNotEmpty())
        for (corner in under) {
            assertTrue(hypot(wave.x[corner] - mesh.x[corner], wave.y[corner] - mesh.y[corner]) < 0.5f)
        }
        assertTrue(pushed in 8f..11.5f, "pushed $pushed")
    }

    @Test
    fun noLineCollapsesBetweenFingersAtAnyDistance() {
        val pad = HexagonGrid(config.cell).mesh(400f, 400f)
        for (apart in 0..300 step 10) {
            val a = Finger(0, 50f, 200f)
            val b = Finger(1, 50f + apart, 200f)
            val c = Finger(2, 50f + apart / 2f, 200f + apart / 2f)
            for (fingers in listOf(arrayOf(a, b), arrayOf(a, b, c))) {
                val shortest = shortestLine(pad, settled(pad, *fingers))
                assertTrue(shortest > config.cell / 4, "shortest $shortest, ${fingers.size} fingers $apart apart")
            }
        }
    }

    @Test
    fun aSecondFingerDoesNotMakeTheWaveJump() {
        hold(wave)
        val x = wave.x.copyOf()
        wave.touch(oneFinger(FINGER_X, FINGER_Y) + Finger(1, FINGER_X + 90f, FINGER_Y))
        wave.step(FRAME)
        assertTrue(x.indices.maxOf { abs(wave.x[it] - x[it]) } < 2f)
    }

    @Test
    fun aLiftedFingerFadesWhereItWasWhileTheOtherStays() {
        val pad = HexagonGrid(config.cell).mesh(600f, 400f)
        val wave = settled(pad, Finger(0, 120f, 200f), Finger(1, 480f, 200f))
        wave.touch(listOf(Finger(1, 480f, 200f)))
        fun pushedAt(side: (Float) -> Boolean) = pad.x.indices.filter { side(pad.x[it]) }
            .maxOf { hypot(wave.x[it] - pad.x[it], wave.y[it] - pad.y[it]) }

        wave.step(FRAME)
        assertTrue(pushedAt { it < 300f } > 5f)
        repeat(420) { wave.step(FRAME) }
        assertTrue(pushedAt { it < 300f } < 0.1f)
        assertTrue(pushedAt { it > 300f } > 10f)
        assertFalse(wave.step(FRAME))
    }

    @Test
    fun aHandfulOfTouchesAndMoreIsNoError() {
        wave.touch(List(40) { Finger(it, it * 7f, it * 9f) })
        repeat(10) { wave.step(1f) }
        assertTrue(wave.x.none { it.isNaN() } && wave.glow.none { it.isNaN() })
        wave.touch(NO_FINGERS)
        repeat(10) { wave.step(1f) }
        assertFalse(wave.step(FRAME))
    }

    private fun settled(mesh: Mesh, vararg fingers: Finger) = Wave(mesh, config).apply {
        touch(fingers.toList())
        repeat(10) { step(1f) }
    }

    private fun away(corner: Int, finger: Finger) = hypot(mesh.x[corner] - finger.x, mesh.y[corner] - finger.y)

    private fun shortestLine(mesh: Mesh, wave: Wave) = mesh.from.indices.minOf { line ->
        val a = mesh.from[line]
        val b = mesh.to[line]
        hypot(wave.x[a] - wave.x[b], wave.y[a] - wave.y[b])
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
        wave.touch(oneFinger(fingerX, fingerY))
        repeat(10) { wave.step(1f) }
        wave.touch(NO_FINGERS)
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
        wave.touch(oneFinger(FINGER_X, FINGER_Y))
        repeat(10) { wave.step(1f) }
    }

    private fun distance(corner: Int) = hypot(mesh.x[corner] - FINGER_X, mesh.y[corner] - FINGER_Y)

    private fun moved(corner: Int) = hypot(wave.x[corner] - mesh.x[corner], wave.y[corner] - mesh.y[corner])
}
