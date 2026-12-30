package io.github.dizag.magnifier.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class OnePressTest {
    private var now = 0L
    private var done = 0
    private val button = OnePress { now }

    private fun pressAt(timeMs: Long) {
        now = timeMs
        button.press { done++ }
    }

    @Test
    fun theFirstPressIsAlwaysTaken() {
        pressAt(3)
        assertEquals(1, done)
    }

    @Test
    fun quickPressesAreOne() {
        for (time in listOf(1_000L, 1_150L, 1_300L, 1_499L)) pressAt(time)
        assertEquals(1, done)
    }

    @Test
    fun aLaterPressIsAnother() {
        pressAt(1_000)
        pressAt(1_500)
        assertEquals(2, done)
    }
}
