package io.github.dizag.trackpad.skin

import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NewWordTest {
    private val config = SkinConfig()

    /** The times at which a word starts, while the loudness goes as [level] says. */
    private fun words(seconds: Float, level: (Float) -> Float): List<Float> {
        val newWord = NewWord(config)
        return List((seconds / FRAME).toInt()) { it * FRAME }.filter { newWord.step(level(it), FRAME) }
    }

    @Test
    fun silenceHasNoWords() {
        assertEquals(0, words(seconds = 10f) { 0f }.size)
    }

    @Test
    fun aHeldLevelIsOneWord() {
        for (level in listOf(0.8f, 1f)) assertEquals(1, words(seconds = 10f) { level }.size, "at $level")
    }

    @Test
    fun aSteadyRiseIsOneWord() {
        for (rise in listOf(0.3f, 0.5f, 0.7f, 1f)) {
            assertEquals(1, words(seconds = 5f) { (it / rise).coerceAtMost(1f) }.size, "over $rise s")
        }
    }

    @Test
    fun steadySpeechIsOneWord() {
        assertEquals(1, words(seconds = 10f) { 0.8f + 0.05f * sin(FULL_TURN_RADIANS * 5 * it) }.size)
    }

    @Test
    fun aSuddenLouderSoundIsAWordWithoutAPauseBeforeIt() {
        for (wait in listOf(1f, 2f, 10f)) {
            val words = words(seconds = wait + 2) { if (it < wait) 0.35f else 0.9f }

            assertEquals(2, words.size, "after $wait s")
            assertTrue(words.first() < wait && words.last() >= wait, "$words, louder after $wait s")
        }
    }

    @Test
    fun quickPulsesAreWordsAtLeastAPauseApart() {
        val words = words(seconds = 3f) { if ((it / 0.1f).toInt() % 2 == 0) 0f else 0.8f }

        assertEquals(5, words.size)
        words.zipWithNext { a, b -> b - a }.forEach { assertTrue(it >= config.turnPause, "$it s between words") }
    }
}
