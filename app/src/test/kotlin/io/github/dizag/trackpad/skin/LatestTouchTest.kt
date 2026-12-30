package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals

class LatestTouchTest {
    private var wakes = 0
    private var wanted = true
    private val touch = LatestTouch({ wanted }) { wakes++ }

    @Test
    fun thereIsNoFingerAtFirst() {
        assertEquals(NO_FINGERS, touch.read())
    }

    @Test
    fun theNewestTouchWins() {
        touch.touched(oneFinger(1f, 2f))
        touch.touched(oneFinger(-3.5f, 4f))

        assertEquals(oneFinger(-3.5f, 4f), touch.read())
    }

    @Test
    fun aLiftedFingerIsGone() {
        touch.touched(oneFinger(1f, 2f))
        touch.touched(NO_FINGERS)

        assertEquals(NO_FINGERS, touch.read())
    }

    @Test
    fun clearForgetsTheFinger() {
        touch.touched(oneFinger(1f, 2f))
        touch.clear()

        assertEquals(NO_FINGERS, touch.read())
    }

    @Test
    fun everyChangeWakes() {
        touch.touched(oneFinger(1f, 2f))
        assertEquals(1, wakes)

        touch.touched(NO_FINGERS)
        assertEquals(2, wakes)
    }

    @Test
    fun aTouchNobodyWantsIsNotKeptAndWakesNobody() {
        wanted = false

        touch.touched(oneFinger(1f, 2f))
        assertEquals(NO_FINGERS, touch.read())

        touch.touched(NO_FINGERS)
        assertEquals(0, wakes)
    }

    @Test
    fun aKeptTouchGoesWithTheNextOneNobodyWants() {
        touch.touched(oneFinger(1f, 2f))
        wanted = false
        touch.touched(oneFinger(3f, 4f))
        wanted = true

        assertEquals(NO_FINGERS, touch.read())
    }

    @Test
    fun aFingerStillDownIsSeenOnceItIsWantedAgain() {
        wanted = false
        touch.touched(oneFinger(1f, 2f))
        wanted = true
        touch.touched(oneFinger(3f, 4f))

        assertEquals(oneFinger(3f, 4f), touch.read())
        assertEquals(1, wakes)
    }
}
