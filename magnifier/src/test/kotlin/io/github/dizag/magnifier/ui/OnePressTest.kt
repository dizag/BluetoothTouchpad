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

    private fun showAt(timeMs: Long, key: SendKey) {
        now = timeMs
        button.shows(key)
    }

    /** The person meant to stop; the text would be typed again from its start. */
    @Test
    fun aPressRightAfterTheSendingEndedByItselfSendsNothing() {
        showAt(1_000, SendKey.STOP)
        showAt(9_000, SendKey.SEND)
        pressAt(9_000)
        pressAt(9_999)
        assertEquals(0, done)
        pressAt(10_000)
        assertEquals(1, done)
    }

    @Test
    fun aSecondPressOnStopSendsNothingWhenTheLastWordsAreTyped() {
        showAt(1_000, SendKey.STOP)
        pressAt(2_000)
        showAt(2_010, SendKey.STOPPING)
        showAt(5_000, SendKey.SEND)
        pressAt(5_300)
        assertEquals(1, done)
    }

    @Test
    fun drawingTheSameAgainKeepsNoPressAway() {
        showAt(1_000, SendKey.SEND)
        showAt(2_500, SendKey.SEND)
        pressAt(2_510)
        assertEquals(1, done)
    }

    @Test
    fun stopIsHeardAtOnce() {
        showAt(1_000, SendKey.SEND)
        pressAt(3_000)
        showAt(3_490, SendKey.STOP)
        pressAt(3_500)
        assertEquals(2, done)
    }
}
