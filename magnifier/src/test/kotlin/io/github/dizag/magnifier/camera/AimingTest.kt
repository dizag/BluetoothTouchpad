package io.github.dizag.magnifier.camera

import io.github.dizag.magnifier.core.reading.FrameLook
import kotlin.test.Test
import kotlin.test.assertEquals

class AimingTest {
    private val torch = mutableListOf<Boolean>()
    private var captures = 0
    private val aiming = Aiming({ torch += it }, onSteady = { captures++ })
    private var now = 0L

    /** Two seconds of sharp and still frames. */
    private fun frames(light: Float) = repeat(20) {
        aiming.onFrame(FrameLook(now, sharpness = 1f, movement = 0f, light = light))
        now += 100
    }

    @Test
    fun nothingHappensBeforeAimingBegins() {
        frames(light = 0f)
        assertEquals(0, captures)
        assertEquals(emptyList(), torch)
    }

    @Test
    fun aSteadyPictureIsCapturedOncePerAiming() {
        aiming.begin()
        frames(light = 1000f)
        assertEquals(1, captures)
        aiming.begin()
        frames(light = 1000f)
        assertEquals(2, captures)
    }

    @Test
    fun pausedItNeitherCapturesNorTouchesTheTorch() {
        aiming.begin()
        aiming.pause()
        aiming.torchByHand(true)
        frames(light = 0f)
        assertEquals(0, captures)
        assertEquals(emptyList(), torch)
    }

    @Test
    fun theTorchIsLitInTheDark() {
        aiming.begin()
        frames(light = 0f)
        assertEquals(false, torch.first())
        assertEquals(true, torch.last())
    }

    @Test
    fun theButtonActsAtOnceAndWinsForTheNextPageToo() {
        aiming.begin()
        aiming.torchByHand(false)
        assertEquals(listOf(false), torch)
        frames(light = 0f)
        aiming.begin()
        frames(light = 0f)
        assertEquals(setOf(false), torch.toSet())
    }

    @Test
    fun afterAPhotoWithoutTextTheSamePictureIsNotCapturedAgain() {
        aiming.beginAgain()
        frames(light = 1000f)
        assertEquals(0, captures)
        aiming.onFrame(FrameLook(now, sharpness = 1f, movement = 1f, light = 1000f))
        frames(light = 1000f)
        assertEquals(1, captures)
    }

    @Test
    fun afterAPhotoWithoutTextTheTorchStillWorks() {
        aiming.beginAgain()
        frames(light = 0f)
        assertEquals(true, torch.last())
    }

    @Test
    fun aNewPageDoesNotWaitForAMove() {
        aiming.beginAgain()
        aiming.begin()
        frames(light = 1000f)
        assertEquals(1, captures)
    }

    @Test
    fun openedAgainTheButtonIsForgotten() {
        aiming.begin()
        aiming.torchByHand(false)
        aiming.opened()
        aiming.begin()
        frames(light = 0f)
        assertEquals(true, torch.last())
    }

    @Test
    fun aCaptureThatPausesLeavesTheTorchForThePhoto() {
        val sent = mutableListOf<Boolean>()
        lateinit var paused: Aiming
        paused = Aiming({ sent += it }, onSteady = { paused.pause() })
        paused.begin()
        repeat(7) { paused.onFrame(FrameLook(it * 100L, 1f, 0f, 0f)) }
        val atCapture = sent.toList()
        repeat(7) { paused.onFrame(FrameLook(700 + it * 100L, 1f, 0f, 0f)) }
        assertEquals(true, atCapture.last())
        assertEquals(atCapture, sent)
    }
}
