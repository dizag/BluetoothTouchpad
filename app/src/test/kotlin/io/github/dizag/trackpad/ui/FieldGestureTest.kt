package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import kotlin.test.Test
import kotlin.test.assertEquals

class FieldGestureTest {
    /** A clock that runs the waiting blocks as the test passes their time. */
    private class Clock : Scheduler {
        private var now = 0L
        private val waiting = mutableListOf<Pair<Long, () -> Unit>>()

        override fun nowMs() = now

        override fun at(timeMs: Long, block: () -> Unit): Cancellable {
            val task = timeMs to block
            waiting.add(task)
            return object : Cancellable {
                override fun cancel() {
                    waiting.remove(task)
                }
            }
        }

        fun advanceBy(ms: Long) {
            now += ms
            waiting.filter { it.first <= now }.forEach {
                waiting.remove(it)
                it.second()
            }
        }
    }

    private val clock = Clock()
    private val done = mutableListOf<String>()
    private val actions = object : FieldActions {
        override fun swipedLeft() {
            done.add("left")
        }

        override fun swipedRight() {
            done.add("right")
        }

        override fun held() {
            done.add("held")
        }

        override fun tapped() {
            done.add("tapped")
        }
    }
    private val gesture = FieldGesture(clock, slop = 8f, actions = actions)

    @Test
    fun aSwipeActsOnceWhenTheDistanceIsCrossed() {
        gesture.down(100f, 10f)
        gesture.move(53f, 10f)
        assertEquals(emptyList(), done)
        gesture.move(52f, 10f)
        assertEquals(listOf("left"), done)
        gesture.move(0f, 10f)
        gesture.move(200f, 10f)
        clock.advanceBy(1000)
        gesture.up(200f, 10f)
        assertEquals(listOf("left"), done)
    }

    @Test
    fun aSwipeToTheRight() {
        gesture.down(10f, 10f)
        gesture.move(58f, 20f)
        assertEquals(listOf("right"), done)
    }

    @Test
    fun aSwipeThatEndsBeforeAnyMoveCounts() {
        gesture.down(10f, 10f)
        gesture.up(70f, 10f)
        assertEquals(listOf("right"), done)
    }

    @Test
    fun aMostlyVerticalMovementDoesNothing() {
        gesture.down(100f, 10f)
        gesture.move(40f, 80f)
        clock.advanceBy(1000)
        gesture.up(40f, 80f)
        assertEquals(emptyList(), done)
    }

    @Test
    fun aHoldInPlaceIsToldAfterHalfASecond() {
        gesture.down(100f, 10f)
        gesture.move(105f, 14f)
        clock.advanceBy(499)
        assertEquals(emptyList(), done)
        clock.advanceBy(1)
        assertEquals(listOf("held"), done)
        gesture.move(0f, 10f)
        gesture.up(0f, 10f)
        assertEquals(listOf("held"), done)
    }

    @Test
    fun leavingTheSlopEndsTheHoldAndTheTapEvenIfTheFingerComesBack() {
        gesture.down(100f, 10f)
        gesture.move(109f, 10f)
        gesture.move(100f, 10f)
        clock.advanceBy(1000)
        gesture.up(100f, 10f)
        assertEquals(emptyList(), done)
    }

    @Test
    fun aFingerLiftedInPlaceBeforeTheHoldIsATap() {
        gesture.down(100f, 10f)
        clock.advanceBy(100)
        gesture.up(104f, 12f)
        assertEquals(listOf("tapped"), done)
        clock.advanceBy(1000)
        assertEquals(listOf("tapped"), done)
    }

    @Test
    fun aFingerLiftedOutsideTheSlopIsNotATap() {
        gesture.down(100f, 10f)
        gesture.up(100f, 30f)
        assertEquals(emptyList(), done)
    }

    @Test
    fun nothingComesAfterACancel() {
        gesture.down(100f, 10f)
        gesture.cancel()
        gesture.move(0f, 10f)
        gesture.up(0f, 10f)
        clock.advanceBy(1000)
        assertEquals(emptyList(), done)
    }

    @Test
    fun theNextTouchStartsAfresh() {
        gesture.down(100f, 10f)
        gesture.move(0f, 10f)
        gesture.up(0f, 10f)
        gesture.down(100f, 10f)
        clock.advanceBy(500)
        assertEquals(listOf("left", "held"), done)
    }
}
