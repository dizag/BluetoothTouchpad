package io.github.dizag.magnifier.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EnlargementTest {
    /** Seen whole it is 500 wide, with 250 free at each side, and as high as its place. */
    private val photo = Enlargement(1000, 800, 1000, 1600)

    private fun assertPlace(scale: Float, left: Float, top: Float, of: Enlargement = photo) {
        assertEquals(scale, of.scale, 0.001f)
        assertEquals(left, of.left, 0.01f)
        assertEquals(top, of.top, 0.01f)
    }

    private fun assertWhole() = assertPlace(0.5f, 250f, 0f)

    @Test
    fun aTallPhotoStartsWholeInTheMiddle() = assertWhole()

    @Test
    fun aWidePhotoStartsWholeInTheMiddle() = assertPlace(0.5f, 0f, 200f, Enlargement(1000, 800, 2000, 800))

    @Test
    fun aSmallPhotoFillsItsPlaceToo() = assertPlace(10f, 0f, 0f, Enlargement(1000, 800, 100, 80))

    @Test
    fun thePointBetweenTheFingersStaysUnderThem() {
        photo.enlargeBy(4f, 500f, 200f)
        assertPlace(2f, -500f, -600f)
        photo.enlargeBy(0.75f, 300f, 400f)
        assertPlace(1.5f, -300f, -350f)
    }

    @Test
    fun growsToEightTimesTheWholePhoto() {
        photo.enlargeBy(100f, 500f, 400f)
        assertEquals(4f, photo.scale)
    }

    @Test
    fun isNeverSmallerThanTheWholePhoto() {
        photo.enlargeBy(4f, 300f, 700f)
        photo.enlargeBy(0.001f, 900f, 100f)
        assertWhole()
    }

    @Test
    fun anEnlargedPhotoMovesWithTheFinger() {
        photo.enlargeBy(4f, 500f, 200f)
        photo.moveBy(30f, -40f)
        assertPlace(2f, -470f, -640f)
    }

    @Test
    fun anEnlargedPhotoLeavesNoEmptyEdge() {
        photo.enlargeBy(4f, 500f, 200f)
        photo.moveBy(10_000f, 10_000f)
        assertPlace(2f, 0f, 0f)
        photo.moveBy(-10_000f, -10_000f)
        assertPlace(2f, -1000f, -2400f)
    }

    @Test
    fun whereItIsSmallerThanItsPlaceItStaysInTheMiddle() {
        photo.enlargeBy(1.5f, 900f, 400f)
        assertPlace(0.75f, 125f, -200f)
        photo.moveBy(50f, 50f)
        assertPlace(0.75f, 125f, -150f)
    }

    @Test
    fun aPhotoSeenWholeDoesNotMove() {
        photo.moveBy(50f, -50f)
        assertWhole()
    }

    @Test
    fun aDoubleTapEnlargesThreeTimesAroundThePoint() {
        photo.tapTwiceAt(500f, 200f)
        assertPlace(1.5f, -250f, -400f)
    }

    @Test
    fun aDoubleTapOnAnEnlargedPhotoShowsItWhole() {
        photo.tapTwiceAt(500f, 200f)
        photo.tapTwiceAt(600f, 700f)
        assertWhole()
        photo.enlargeBy(1.2f, 500f, 200f)
        photo.tapTwiceAt(500f, 200f)
        assertWhole()
    }

    @Test
    fun aSpreadThatIsNoNumberChangesNothing() {
        photo.enlargeBy(Float.NaN, 500f, 200f)
        assertWhole()
    }

    @Test
    fun withoutAPlaceOrAPhotoTheFingersDoNoHarm() {
        for (nothing in listOf(Enlargement(0, 0, 1000, 1600), Enlargement(1000, 800, 0, 0), Enlargement(0, 0, 0, 0))) {
            nothing.enlargeBy(2f, 10f, 10f)
            nothing.moveBy(5f, 5f)
            nothing.tapTwiceAt(10f, 10f)
            assertTrue(listOf(nothing.scale, nothing.left, nothing.top).all { it.isFinite() })
        }
    }
}
