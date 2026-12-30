package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LatestTouchTest {
    private var wakes = 0
    private var wanted = true
    private val touch = LatestTouch({ wanted }) { wakes++ }
    private val into = FloatArray(2)

    @Test
    fun thereIsNoFingerAtFirst() {
        assertFalse(touch.read(into))
    }

    @Test
    fun theNewestTouchWins() {
        touch.at(1f, 2f)
        touch.at(-3.5f, 4f)

        assertTrue(touch.read(into))

        assertContentEquals(floatArrayOf(-3.5f, 4f), into)
    }

    @Test
    fun aLiftedFingerIsGone() {
        touch.at(1f, 2f)
        touch.lifted()

        assertFalse(touch.read(into))
    }

    @Test
    fun clearForgetsTheFinger() {
        touch.at(1f, 2f)
        touch.clear()

        assertFalse(touch.read(into))
    }

    @Test
    fun everyChangeWakes() {
        touch.at(1f, 2f)
        assertEquals(1, wakes)

        touch.lifted()
        assertEquals(2, wakes)
    }

    @Test
    fun aTouchNobodyWantsIsNotKeptAndWakesNobody() {
        wanted = false

        touch.at(1f, 2f)
        assertFalse(touch.read(into))

        touch.lifted()
        assertEquals(0, wakes)
    }

    @Test
    fun aKeptTouchGoesWithTheNextOneNobodyWants() {
        touch.at(1f, 2f)
        wanted = false
        touch.at(3f, 4f)
        wanted = true

        assertFalse(touch.read(into))
    }

    @Test
    fun aFingerStillDownIsSeenOnceItIsWantedAgain() {
        wanted = false
        touch.at(1f, 2f)
        wanted = true
        touch.at(3f, 4f)

        assertTrue(touch.read(into))
        assertEquals(1, wakes)
    }
}
