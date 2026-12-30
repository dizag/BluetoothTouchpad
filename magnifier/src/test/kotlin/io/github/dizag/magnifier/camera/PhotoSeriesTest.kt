package io.github.dizag.magnifier.camera

import io.github.dizag.magnifier.ManualQueue
import io.github.dizag.magnifier.core.reading.FrameLook
import kotlin.test.Test
import kotlin.test.assertEquals

class PhotoSeriesTest {
    private val main = ManualQueue()
    private val lens = FakeLens()
    private val lit = mutableListOf<Boolean>()
    private val series = PhotoSeries(lens, main) { lit += it }
    private val given = mutableListOf<List<String>>()

    private fun take() = series.take { given += it }

    /** Turns the torch on, as it is when a page is aimed at in the dark. */
    private fun light() {
        series.torch(true)
        lens.lightDone()
    }

    @Test
    fun withoutTheTorchOnePhoto() {
        take()
        lens.shot("page")
        main.runAll()
        assertEquals(listOf(listOf("page")), given)
        assertEquals(listOf("shoot"), lens.asked)
    }

    @Test
    fun withTheTorchOneWithItAndOneWithout() {
        light()
        take()
        lens.shot("lit")
        assertEquals(listOf("light true", "shoot", "light false"), lens.asked) // not before it is dark
        lens.lightDone()
        lens.shot("dark")
        main.runAll()
        assertEquals(listOf(listOf("lit", "dark")), given)
        assertEquals(listOf("light true", "shoot", "light false", "shoot"), lens.asked) // it stays off
        assertEquals(listOf(true, false), lit)
    }

    @Test
    fun aPhotoWaitsForTheLightThatWasAskedFor() {
        series.torch(true)
        take()
        assertEquals(listOf("light true"), lens.asked)
        lens.lightDone()
        assertEquals(listOf("light true", "shoot"), lens.asked)
        lens.shot("lit")
        lens.lightDone()
        lens.shot("dark")
        main.runAll()
        assertEquals(listOf(listOf("lit", "dark")), given)
    }

    @Test
    fun aTorchThatFailedDoesNotHoldThePhoto() {
        series.torch(true)
        take()
        assertEquals(listOf("light true"), lens.asked)
        lens.lightDone(worked = false)
        assertEquals(listOf("light true", "shoot"), lens.asked)
        lens.shot("page")
        main.runAll()
        assertEquals(listOf(listOf("page")), given)
    }

    @Test
    fun onlyTheLatestLightIsWaitedFor() {
        series.torch(true)
        series.torch(false)
        take()
        lens.lightDone(worked = false) // the first, overtaken by the second
        assertEquals(listOf("light true", "light false"), lens.asked)
        lens.lightDone()
        assertEquals("shoot", lens.asked.last())
    }

    @Test
    fun closedWhileTheLightChangesItTakesNoPhoto() {
        series.torch(true)
        take()
        series.close()
        lens.lightDone()
        main.runAll()
        assertEquals(listOf(emptyList()), given)
        assertEquals(listOf("light true"), lens.asked)
    }

    @Test
    fun aStillPageInTheDarkIsLitBeforeItsPhoto() {
        val aiming = Aiming(series::torch, onSteady = ::take)
        aiming.begin()
        repeat(10) { aiming.onFrame(FrameLook(it * 100L, sharpness = 1f, movement = 0f, light = 0f)) }
        assertEquals(listOf("light true"), lens.asked)
        lens.lightDone()
        assertEquals(listOf("light true", "shoot"), lens.asked)
    }

    @Test
    fun whatCouldNotBeTakenIsLeftOut() {
        light()
        take()
        lens.shot(null)
        lens.lightDone()
        lens.shot("dark")
        take()
        lens.shot(null)
        main.runAll()
        assertEquals(listOf(listOf("dark"), emptyList()), given)
    }

    @Test
    fun aTorchThatWouldNotGoOffDoesNotLoseThePhoto() {
        light()
        take()
        lens.shot("lit")
        lens.lightDone(worked = false)
        main.runAll()
        assertEquals(listOf(listOf("lit")), given)
        assertEquals(listOf(true, false, true), lit)
    }

    @Test
    fun theTorchIsAskedOnlyForAChange() {
        repeat(3) { series.torch(true) }
        repeat(3) { series.torch(false) }
        assertEquals(listOf("light true", "light false"), lens.asked)
        assertEquals(listOf(true, false), lit)
    }

    @Test
    fun aTorchThatFailedIsTriedAgain() {
        series.torch(true)
        lens.lightDone(worked = false)
        series.torch(true)
        assertEquals(listOf("light true", "light true"), lens.asked)
        assertEquals(listOf(true, false, true), lit)
    }

    @Test
    fun theFailureOfAnEarlierWishIsOld() {
        series.torch(true)
        series.torch(false)
        lens.lightDone(worked = false) // the first, overtaken by the second
        assertEquals(listOf(true, false), lit)
    }

    @Test
    fun theTorchIsLeftAloneDuringATake() {
        light()
        take()
        series.torch(false)
        lens.shot("lit")
        series.torch(true)
        lens.lightDone()
        series.torch(true)
        lens.shot("dark")
        assertEquals(listOf("light true", "shoot", "light false", "shoot"), lens.asked)
        series.torch(true)
        assertEquals("light true", lens.asked.last())
    }

    @Test
    fun aTakeDuringAnotherIsMadeAfterIt() {
        take()
        take()
        assertEquals(listOf("shoot"), lens.asked)
        lens.shot("first")
        assertEquals(listOf("shoot", "shoot"), lens.asked)
        lens.shot("second")
        main.runAll()
        assertEquals(listOf(listOf("first"), listOf("second")), given)
    }

    @Test
    fun closedItGivesWhatItHasAndNothingToTheRest() {
        light()
        take()
        take()
        lens.shot("lit")
        series.close()
        assertEquals(emptyList(), given) // never from inside a call
        main.runAll()
        assertEquals(listOf(listOf("lit"), emptyList()), given)
        lens.lightDone()
        main.runAll()
        assertEquals(2, given.size)
        assertEquals(false, lit.last())
    }

    @Test
    fun aPhotoThatComesAfterTheEndIsNotUsed() {
        take()
        series.close()
        lens.shot("late")
        main.runAll()
        assertEquals(listOf(emptyList()), given)
    }

    @Test
    fun closedItTakesNothingAndLightsNothing() {
        series.close()
        take()
        series.torch(true)
        main.runAll()
        assertEquals(listOf(emptyList()), given)
        assertEquals(emptyList(), lens.asked)
    }

    /** Keeps what was asked; the test decides when and how each is done. */
    private class FakeLens : Lens<String> {
        val asked = mutableListOf<String>()
        private val shots = ArrayDeque<(String?) -> Unit>()
        private val lights = ArrayDeque<(Boolean) -> Unit>()

        override fun shoot(onPhoto: (String?) -> Unit) {
            asked += "shoot"
            shots += onPhoto
        }

        override fun light(on: Boolean, onDone: (Boolean) -> Unit) {
            asked += "light $on"
            lights += onDone
        }

        fun shot(photo: String?) = shots.removeFirst()(photo)
        fun lightDone(worked: Boolean = true) = lights.removeFirst()(worked)
    }
}
