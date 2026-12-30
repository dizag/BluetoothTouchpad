package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.bluetooth.ManualScheduler
import io.github.dizag.trackpad.core.Cancellable
import kotlin.test.Test
import kotlin.test.assertEquals

private const val AGAIN_MS = 1000L

class MotionAllowedTest {
    private class FakeSignal : Signal {
        val watchers = mutableListOf<() -> Unit>()

        override fun watch(onSignal: () -> Unit): Cancellable {
            watchers += onSignal
            return object : Cancellable {
                override fun cancel() {
                    watchers -= onSignal
                }
            }
        }

        fun give() = watchers.toList().forEach { it() }
    }

    private var saver = false
    private var animations = true
    private var questions = 0
    private val saverSignal = FakeSignal()
    private val scaleSignal = FakeSignal()
    private val scheduler = ManualScheduler()
    private val seen = mutableListOf<Boolean>()
    private val observer: (Boolean) -> Unit = { seen += it }

    /** Android 13 and later: the system tells of the animations too. */
    private val told = motion(saverSignal, scaleSignal)

    /** Before that only battery saver is told of. */
    private val repeated = motion(RepeatedSignal(saverSignal, scheduler, AGAIN_MS))

    private fun motion(vararg signals: Signal) = MotionAllowed(signals.toList()) {
        questions++
        animations && !saver
    }

    private fun saverGoesOn() {
        saver = true
        animations = false
        saverSignal.give()
    }

    /** The animations are still off when the end of battery saver is told. */
    private fun saverGoesOff() {
        saver = false
        saverSignal.give()
    }

    @Test
    fun motionReturnsWhenTheAnimationsComeBackAfterTheSignalOfBatterySaver() {
        told.observe(observer)
        saverGoesOn()
        saverGoesOff()
        animations = true
        scaleSignal.give()

        assertEquals(listOf(true, false, true), seen)
    }

    @Test
    fun whereNothingTellsOfTheAnimationsTheyAreLookedAtAgain() {
        repeated.observe(observer)
        saverGoesOn()
        scheduler.advance(AGAIN_MS)
        saverGoesOff()
        animations = true
        assertEquals(listOf(true, false), seen)

        scheduler.advance(AGAIN_MS)
        assertEquals(listOf(true, false, true), seen)
    }

    @Test
    fun aQuickSecondChangeOfBatterySaverStartsTheWaitAnew() {
        repeated.observe(observer)
        saverGoesOn()
        scheduler.advance(AGAIN_MS - 1)
        saverGoesOff()
        questions = 0
        scheduler.advance(AGAIN_MS - 1)
        assertEquals(0, questions)

        animations = true
        scheduler.advance(1)
        assertEquals(1, questions)
        assertEquals(listOf(true, false, true), seen)
    }

    @Test
    fun animationsSwitchedWhileFollowedAreHeard() {
        told.observe(observer)
        animations = false
        scaleSignal.give()
        animations = true
        scaleSignal.give()

        assertEquals(listOf(true, false, true), seen)
    }

    @Test
    fun theSameAnswerIsNotRepeated() {
        told.observe(observer)
        saverSignal.give()
        saverGoesOn()
        scaleSignal.give()

        assertEquals(listOf(true, false), seen)
    }

    @Test
    fun aNewObserverHearsTheAnswerOfThatMomentAndSoDoTheOthers() {
        val second = mutableListOf<Boolean>()
        told.observe(observer)
        animations = false
        told.observe { second += it }

        assertEquals(listOf(true, false), seen)
        assertEquals(listOf(false), second)
    }

    @Test
    fun nothingIsWatchedOrAskedAfterTheLastObserver() {
        val second: (Boolean) -> Unit = {}
        told.observe(observer)
        told.observe(second)
        told.stopObserving(observer)
        assertEquals(1, saverSignal.watchers.size)
        assertEquals(1, scaleSignal.watchers.size)

        told.stopObserving(second)
        assertEquals(0, saverSignal.watchers.size)
        assertEquals(0, scaleSignal.watchers.size)
    }

    @Test
    fun theRepeatedQuestionIsWithdrawnWithTheLastObserver() {
        repeated.observe(observer)
        saverGoesOn()
        repeated.stopObserving(observer)
        questions = 0
        scheduler.advance(AGAIN_MS)

        assertEquals(0, saverSignal.watchers.size)
        assertEquals(0, questions)
    }

    @Test
    fun followingAgainStartsWithTheAnswerOfThatMoment() {
        told.observe(observer)
        told.stopObserving(observer)
        animations = false
        told.observe(observer)
        animations = true
        scaleSignal.give()

        assertEquals(listOf(true, false, true), seen)
    }
}
