package io.github.dizag.trackpad

import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenCounterTest {
    private val calls = mutableListOf<String>()
    private val counter = ScreenCounter(onFirst = { calls.add("first") }, onNone = { calls.add("none") })

    /** Android starts the new screen before it stops the one under it, in both directions. */
    @Test
    fun openingAndClosingSettingsNeverLeavesNoScreen() {
        counter.started() // trackpad
        counter.started() // settings over it
        counter.stopped(changingConfigurations = false) // trackpad
        counter.started() // back to the trackpad
        counter.stopped(changingConfigurations = false) // settings
        assertEquals(listOf("first"), calls)
        counter.stopped(changingConfigurations = false)
        assertEquals(listOf("first", "none"), calls)
    }

    /** Hiding would let everything go and end the link in the middle of a page being typed. */
    @Test
    fun theMagnifierTurnedOverTheTrackpadNeverLeavesNoScreen() {
        counter.started() // trackpad
        counter.started() // magnifier over it
        counter.stopped(changingConfigurations = false) // trackpad
        counter.stopped(changingConfigurations = true) // the phone is turned
        counter.started() // magnifier again
        counter.started() // back to the trackpad
        counter.stopped(changingConfigurations = false) // magnifier
        assertEquals(listOf("first"), calls)
    }

    @Test
    fun leavingTheApplicationFromTheMagnifierHidesIt() {
        counter.started() // trackpad
        counter.started() // magnifier over it
        counter.stopped(changingConfigurations = false) // trackpad
        counter.stopped(changingConfigurations = false) // magnifier
        assertEquals(listOf("first", "none"), calls)
    }

    @Test
    fun aScreenThatIsOnlyRecreatedDoesNotCountAsGone() {
        counter.started()
        counter.stopped(changingConfigurations = true)
        counter.started()
        assertEquals(listOf("first"), calls)
    }
}
