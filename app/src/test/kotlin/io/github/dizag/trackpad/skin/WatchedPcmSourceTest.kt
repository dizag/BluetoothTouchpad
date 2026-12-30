package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.audio.PcmSource
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class WatchedPcmSourceTest {
    /** Gives the scripted counts one by one, then [PIECE] samples of 7 for ever. */
    private class FakeSource(vararg counts: Int, private val log: MutableList<String> = mutableListOf()) : PcmSource {
        private val counts = ArrayDeque(counts.toList())
        var failure: Exception? = null
        var reads = 0
        var closed = 0

        override fun read(buffer: ShortArray): Int {
            failure?.let { throw it }
            log.add("read")
            reads++
            val count = counts.removeFirstOrNull() ?: buffer.size
            if (count > 0) buffer.fill(7, 0, count)
            return count
        }

        override fun close() {
            log.add("close")
            closed++
            failure?.let { throw it }
        }
    }

    private class FakeFeed(
        private val fails: Boolean = false,
        private val log: MutableList<String> = mutableListOf(),
    ) : SoundFeed {
        val heard = mutableListOf<Int>()
        var closes = 0

        override fun heard(samples: ShortArray, count: Int) {
            log.add("heard")
            heard.add(count)
            if (fails) error("the skin is broken")
        }

        override fun closed() {
            log.add("closed")
            closes++
            if (fails) error("the skin is broken")
        }
    }

    private val reports = mutableListOf<String>()
    private val fault = SkinFault(reports::add) {}
    private val buffer = ShortArray(PIECE)

    @Test
    fun nobodyInterestedLeavesTheSourceAlone() {
        val source = FakeSource()

        assertSame(source, watched(source, { null }, fault))
    }

    @Test
    fun samplesAndErrorsPassUnchanged() {
        val feed = FakeFeed()
        val source = watched(FakeSource(PIECE, 0, -1), { feed }, fault)

        assertEquals(PIECE, source.read(buffer))
        assertContentEquals(ShortArray(PIECE) { 7 }, buffer)
        assertEquals(0, source.read(buffer))
        assertEquals(-1, source.read(buffer))
        source.close()

        assertEquals(listOf(PIECE), feed.heard)
        assertEquals(1, feed.closes)
    }

    @Test
    fun theSourceIsAskedBeforeTheFeedIsTold() {
        val log = mutableListOf<String>()
        val source = watched(FakeSource(log = log), { FakeFeed(log = log) }, fault)

        source.read(buffer)
        source.close()

        assertEquals(listOf("read", "heard", "close", "closed"), log)
    }

    @Test
    fun aThrowingReportStillTurnsTheSkinOff() {
        var turnedOff = 0
        assertNothingStops { SkinFault({ error("no log") }) { turnedOff++ } }

        assertEquals(3, turnedOff)
    }

    @Test
    fun aThrowingOnFailedStopsNothing() {
        assertNothingStops { SkinFault(reports::add) { error("no screen") } }
    }

    /** A skin that fails when the recording starts, when it hears and when it ends. */
    private fun assertNothingStops(fault: () -> SkinFault) {
        val unopened = FakeSource()
        assertSame(unopened, watched(unopened, { error("the skin is broken") }, fault()))

        val real = FakeSource(PIECE, 100)
        val source = watched(real, { FakeFeed(fails = true) }, fault())
        assertEquals(PIECE, source.read(buffer))
        assertEquals(100, source.read(buffer))
        source.close()
        assertEquals(1, real.closed)

        val gone = FakeSource()
        val closing = watched(gone, { FakeFeed(fails = true) }, fault())
        val failure = IllegalStateException("the device is gone")
        gone.failure = failure
        assertSame(failure, assertFailsWith<IllegalStateException> { closing.close() })
        assertEquals(1, gone.closed)
    }

    @Test
    fun aFeedThatThrowsStopsNothing() {
        val feed = FakeFeed(fails = true)
        val real = FakeSource(PIECE, 100)
        val source = watched(real, { feed }, fault)

        assertEquals(PIECE, source.read(buffer))
        assertEquals(100, source.read(buffer))
        source.close()

        assertEquals(listOf(PIECE), feed.heard)
        assertEquals(0, feed.closes)
        assertEquals(1, real.closed)
        assertEquals(listOf("IllegalStateException"), reports)
    }

    @Test
    fun anOpenedThatThrowsStopsNothing() {
        val source = FakeSource()

        assertSame(source, watched(source, { error("the skin is broken") }, fault))

        assertEquals(listOf("IllegalStateException"), reports)
    }

    @Test
    fun aFailedSkinIsNotAskedAgain() {
        fault.hit(Exception())
        val source = FakeSource()
        var asked = 0

        assertSame(source, watched(source, { asked++; FakeFeed() }, fault))

        assertEquals(0, asked)
    }

    @Test
    fun anErrorOfTheSourceIsNotTheSkins() {
        val feed = FakeFeed()
        val failure = IllegalStateException("the device is gone")
        val source = watched(FakeSource().also { it.failure = failure }, { feed }, fault)

        assertSame(failure, assertFailsWith<IllegalStateException> { source.read(buffer) })
        assertSame(failure, assertFailsWith<IllegalStateException> { source.close() })

        assertFalse(fault.failed)
        assertEquals(1, feed.closes)
    }

    @Test
    fun aSkinThatHangsDelaysNothing() {
        val sound = LatestSound({ true }, {})
        val real = FakeSource()
        val source = watched(real, sound, fault)
        source.read(buffer)

        whileTheSkinHangs(read = { sound.recorded?.let(sound::take) }) {
            repeat(1000) { source.read(buffer) }
            source.close()
        }

        assertEquals(1001, real.reads)
        assertEquals(1, real.closed)
        assertTrue(reports.isEmpty())
    }
}
