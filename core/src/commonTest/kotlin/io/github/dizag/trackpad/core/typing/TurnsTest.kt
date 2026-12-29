package io.github.dizag.trackpad.core.typing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TurnsTest {
    private val turns = Turns()
    private val log = mutableListOf<String>()
    private val running = mutableListOf<TurnOver>()

    private fun turn(name: String, then: () -> Unit = {}) = Turn(
        start = { over ->
            log += "start $name"
            running += over
        },
        drop = {
            log += "drop $name"
            then()
        },
    )

    private fun over(completed: Boolean = true, report: () -> Unit = {}) =
        running.removeFirst()(completed, report)

    @Test
    fun oneRunsAtATimeInOrder() {
        assertTrue(turns.isIdle)
        turns.add(turn("a"))
        turns.add(turn("b"))
        assertFalse(turns.isIdle)
        assertEquals(listOf("start a"), log)
        over()
        assertEquals(listOf("start a", "start b"), log)
        over()
        assertTrue(turns.isIdle)
    }

    @Test
    fun theReportSeesTheQueueIdle() {
        var idle = false
        turns.add(turn("a"))
        over { idle = turns.isIdle }
        assertTrue(idle)
    }

    @Test
    fun aTurnAddedByAReportGoesAfterTheWaitingOnes() {
        turns.add(turn("a"))
        turns.add(turn("b"))
        over { turns.add(turn("c")) }
        over()
        assertEquals(listOf("start a", "start b", "start c"), log)
    }

    @Test
    fun anInterruptedTurnDropsTheWaitingOnesButNotOnesAddedAfterwards() {
        turns.add(turn("a"))
        turns.add(turn("b"))
        turns.add(turn("c"))
        over(completed = false) {
            log += "report a"
            turns.add(turn("d"))
        }
        assertEquals(listOf("start a", "report a", "drop b", "drop c", "start d"), log)
    }

    @Test
    fun turnsThatEndAtOnceDoNotNest() {
        var depth = 0
        var deepest = 0
        var left = 5
        fun immediate(): Turn = Turn(
            start = { over ->
                depth++
                deepest = maxOf(deepest, depth)
                over(true) { if (--left > 0) turns.add(immediate()) }
                depth--
            },
            drop = {},
        )
        turns.add(immediate())
        assertEquals(0, left)
        assertEquals(1, deepest)
        assertTrue(turns.isIdle)
    }
}
