package io.github.dizag.trackpad.bluetooth

import kotlin.test.Test
import kotlin.test.assertEquals

class ReconnectTest {
    private val scheduler = ManualScheduler()
    private val tries = mutableListOf<Long>()
    private val reconnect = Reconnect(scheduler) { tries += scheduler.nowMs() }

    /** Every try fails at once, [times] times; the pauses between them in seconds. */
    private fun delays(times: Int): List<Long> = List(times) {
        val from = scheduler.nowMs()
        val before = tries.size
        reconnect.later()
        while (tries.size == before) scheduler.advance(500)
        (tries.last() - from) / 1000
    }

    @Test
    fun `the delays grow to thirty seconds and stay there`() {
        assertEquals(listOf(1L, 2, 5, 10, 20, 30, 30, 30), delays(8))
    }

    @Test
    fun `a connection starts the delays from the beginning`() {
        delays(4)

        reconnect.reset()

        assertEquals(listOf(1L, 2), delays(2))
    }

    @Test
    fun `dropping the wait keeps the delays where they were`() {
        delays(3)
        reconnect.later()

        reconnect.drop()
        scheduler.advance(60_000)

        assertEquals(3, tries.size)
        assertEquals(listOf(20L), delays(1))
    }

    @Test
    fun `asking twice waits only once`() {
        reconnect.later()
        reconnect.later()

        scheduler.advance(10_000)

        assertEquals(1, tries.size)
    }

    @Test
    fun `now takes the place of the wait`() {
        reconnect.later()

        reconnect.now()
        scheduler.advance(60_000)

        assertEquals(listOf(0L), tries)
    }

    @Test
    fun `a try that falls due during a pause comes when it ends`() {
        reconnect.pause(120_000)
        reconnect.later()
        reconnect.now()
        scheduler.advance(119_999)
        assertEquals(emptyList(), tries)

        scheduler.advance(1)

        assertEquals(listOf(120_000L), tries)
    }

    @Test
    fun `resuming does at once what fell due and nothing else`() {
        reconnect.pause(120_000)
        reconnect.resume()
        assertEquals(emptyList(), tries)

        reconnect.pause(120_000)
        reconnect.now()
        reconnect.resume()
        scheduler.advance(200_000)

        assertEquals(1, tries.size)
    }

    @Test
    fun `a second pause counts from its own beginning`() {
        reconnect.pause(120_000)
        scheduler.advance(100_000)
        reconnect.pause(120_000)
        reconnect.now()

        scheduler.advance(119_999)
        assertEquals(emptyList(), tries)
        scheduler.advance(1)
        assertEquals(1, tries.size)
    }

    @Test
    fun `what was dropped during a pause does not come after it`() {
        reconnect.pause(120_000)
        reconnect.now()

        reconnect.drop()
        scheduler.advance(200_000)

        assertEquals(emptyList(), tries)
    }
}
