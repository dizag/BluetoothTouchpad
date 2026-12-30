package io.github.dizag.magnifier.camera

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaceChangeTest {
    private val change = PlaceChange()

    @Test
    fun theFirstPlaceIsNoChange() {
        assertFalse(change.isNew(CameraPlace(1080, 1900, 0)))
        assertFalse(change.isNew(CameraPlace(1080, 1900, 0)))
    }

    @Test
    fun anotherSizeOrTurnIsAChangeOnce() {
        change.isNew(CameraPlace(1080, 1900, 0))
        assertTrue(change.isNew(CameraPlace(1080, 900, 0)))
        assertFalse(change.isNew(CameraPlace(1080, 900, 0)))
        assertTrue(change.isNew(CameraPlace(1080, 900, 2)))
    }

    @Test
    fun aViewWithoutASizeSaysNothing() {
        assertFalse(change.isNew(CameraPlace(0, 0, 0)))
        assertFalse(change.isNew(CameraPlace(1080, 1900, 0)))
        assertFalse(change.isNew(CameraPlace(0, 0, 1)))
        assertFalse(change.isNew(CameraPlace(1080, 1900, 0)))
    }
}
