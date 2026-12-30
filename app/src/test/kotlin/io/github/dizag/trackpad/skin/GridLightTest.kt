package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.Finger
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FINGER_X = 300f
private const val FINGER_Y = 300f

class GridLightTest {
    private val config = SkinConfig()
    private val mesh = HexagonGrid(config.cell).mesh(600f, 600f)
    private val light = GridLight(mesh, config)

    @Test
    fun untouchedTheGridIsQuietAndAtRest() {
        assertFalse(light.step(FRAME))
        assertTrue(light.lit.all { it == 0f })
    }

    @Test
    fun aTouchStartsToBrightenTheGridUnderIt() {
        light.touch(oneFinger(FINGER_X, FINGER_Y))

        assertTrue(light.step(FRAME))
        assertEquals(ease(0f, 1f, config.litRate, FRAME), light.lit.max())
    }

    @Test
    fun aHeldFingerLightsOnlyWhatIsAroundItAndThenNothingMoves() {
        light.touch(oneFinger(FINGER_X, FINGER_Y))
        fiveSeconds()

        for (corner in mesh.x.indices) {
            val away = hypot(mesh.x[corner] - FINGER_X, mesh.y[corner] - FINGER_Y)
            when {
                away <= config.sightRadius -> assertEquals(1f, light.lit[corner])
                away >= config.sightRadius + config.sightFade -> assertEquals(0f, light.lit[corner])
                else -> assertTrue(light.lit[corner] in 0f..1f)
            }
        }
        assertFalse(light.step(FRAME))
    }

    @Test
    fun aFingerInTheMiddleOfAPhoneDoesNotShowWhereTheGridEnds() {
        val shortSide = 420f
        val pad = HexagonGrid(config.cell).mesh(2 * shortSide, shortSide)
        val light = GridLight(pad, config)
        light.touch(oneFinger(shortSide, shortSide / 2))
        repeat((5 / FRAME).toInt()) { light.step(FRAME) }

        val outside = pad.y.indices.filter { pad.y[it] <= 0f || pad.y[it] >= shortSide }
        assertTrue(outside.isNotEmpty() && outside.all { light.lit[it] == 0f })
    }

    @Test
    fun theLightEndsWithoutAnEdge() {
        light.touch(oneFinger(FINGER_X, FINGER_Y))
        fiveSeconds()

        val steepest = mesh.from.indices.maxOf { abs(light.lit[mesh.from[it]] - light.lit[mesh.to[it]]) }
        assertTrue(steepest < 0.4f, "steepest $steepest")
    }

    @Test
    fun aMovingFingerLeavesALitTrailThatFades() {
        var x = 0f
        while (x < 600f) {
            light.touch(oneFinger(x, FINGER_Y))
            light.step(FRAME)
            x += 1500f * FRAME
        }
        val behind = mesh.x.indices.filter { mesh.x[it] in 100f..300f && mesh.y[it] in 280f..320f }

        assertTrue(behind.minOf { light.lit[it] } > 0.4f, "least ${behind.minOf { light.lit[it] }}")
        fiveSeconds()
        assertTrue(behind.all { light.lit[it] == 0f })
    }

    @Test
    fun afterTheFingerTheGridFadesSlowlyToRest() {
        light.touch(oneFinger(FINGER_X, FINGER_Y))
        fiveSeconds()
        light.touch(NO_FINGERS)

        assertTrue(light.step(FRAME))
        assertTrue(light.lit.max() > 0.95f)
        fiveSeconds()
        assertTrue(light.lit.all { it == 0f })
        assertFalse(light.step(FRAME))
    }

    @Test
    fun everyFingerLightsWhatIsAroundItAndNotTheMiddleBetweenThem() {
        light.touch(listOf(Finger(0, 50f, 50f), Finger(1, 550f, 550f)))
        fiveSeconds()

        fun litNear(x: Float, y: Float) =
            mesh.x.indices.filter { hypot(mesh.x[it] - x, mesh.y[it] - y) < 30f }.map { light.lit[it] }
        assertTrue(litNear(50f, 50f).all { it == 1f })
        assertTrue(litNear(550f, 550f).all { it == 1f })
        assertTrue(litNear(300f, 300f).all { it == 0f })
    }

    private fun fiveSeconds() = repeat((5 / FRAME).toInt()) { light.step(FRAME) }
}
