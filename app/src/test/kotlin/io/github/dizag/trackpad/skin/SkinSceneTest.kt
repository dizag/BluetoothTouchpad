package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SkinSceneTest {
    private class FakeLayer(var moving: Boolean = false) : SkinLayer {
        val voices = mutableListOf<Float>()
        val moments = mutableListOf<Moment>()
        var size: Pair<Float, Float>? = null

        override fun resize(width: Float, height: Float) {
            size = width to height
        }

        override fun step(moment: Moment): Boolean {
            moments += moment
            voices += moment.voice
            return moving
        }

        override fun draw(canvas: Canvas) = Unit
    }

    private val config = SkinConfig()
    private val first = FakeLayer()
    private val second = FakeLayer()
    private var made = 0
    private var voiced = false
    private val threads = SkinThreads(Waker(), SkinFault({}, {}), config.pace, config.longestWaitMs, onThread = {}, beforeStart = {})
    private val scene = SkinScene(threads, config, { voiced }) {
        made++
        listOf(first, second)
    }

    @Test
    fun theLayersAreMadeWhenFirstNeeded() {
        assertEquals(0, made)

        scene.resize(300f, 500f)
        scene.step(FRAME)

        assertEquals(1, made)
        assertEquals(300f to 500f, first.size)
        assertEquals(300f to 500f, second.size)
    }

    @Test
    fun everyLayerStepsAndOneThatMovesIsEnough() {
        assertFalse(scene.step(FRAME))
        first.moving = true

        assertTrue(scene.step(FRAME))

        assertEquals(2, second.voices.size)
    }

    @Test
    fun aFrameLeavesNoMomentBehind() {
        repeat(2) { scene.step(FRAME) }

        assertSame(first.moments[0], first.moments[1])
    }

    @Test
    fun theVoiceComesAndGoesSmoothly() {
        voiced = true
        scene.step(FRAME)
        assertEquals(ease(0f, 1f, config.voiceRate, FRAME), first.voices.last())

        repeat(120) { scene.step(FRAME) }
        assertEquals(1f, first.voices.last(), 0.001f)

        voiced = false
        scene.step(FRAME)
        assertTrue(first.voices.last() in 0.8f..0.9f)
    }

    @Test
    fun aVoiceThatIsHardlySeenIsGone() {
        voiced = true
        repeat(120) { scene.step(FRAME) }
        voiced = false

        repeat(60) { scene.step(FRAME) }

        assertEquals(0f, first.voices.last())
        assertTrue(first.voices.none { it > 0f && it <= config.restVoice })
    }
}
