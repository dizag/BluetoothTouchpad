package io.github.dizag.trackpad.audio

import io.github.dizag.trackpad.ManualQueue
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MicRecorderTest {
    /** Gives the scripted reads one by one; [onRead] lets a test act while a read waits. */
    private class FakeSource(vararg reads: Int) : PcmSource {
        private val reads = ArrayDeque(reads.toList())
        var onRead: (Int) -> Unit = {}
        var readCount = 0
        var closed = 0

        override fun read(buffer: ShortArray): Int {
            onRead(++readCount)
            val count = reads.removeFirstOrNull() ?: -1
            if (count > 0) buffer.fill(16384, 0, count)
            return count
        }

        override fun close() {
            closed++
        }
    }

    private val core = ManualQueue()
    private var reading: (() -> Unit)? = null
    private var source: FakeSource? = FakeSource()
    private var ready = 0
    private var errors = 0
    private val reports = mutableListOf<String>()
    private val recorder = MicRecorder({ source }, core, reports::add) { reading = it }

    private fun start() = recorder.start(onReady = { ready++ }, onError = { errors++ })

    private fun read() {
        reading!!.invoke()
        core.runAll()
    }

    @Test
    fun isReadyOnceAfterTheFirstReadSamples() {
        val source = FakeSource(2, 2, 2).also { source = it }
        var readyBeforeSecondRead = 0
        source.onRead = {
            if (it == 2) {
                core.runAll()
                readyBeforeSecondRead = ready
            }
        }
        start()
        assertEquals(0, ready)

        read()

        assertEquals(1, readyBeforeSecondRead)
        assertEquals(1, ready)
    }

    @Test
    fun givesWhatWasReadAndFreesTheMicrophoneAfterStop() {
        val source = FakeSource(2, 1, 5).also { source = it }
        var samples = FloatArray(0)
        source.onRead = { if (it == 3) samples = recorder.stop() }
        start()

        read()

        assertContentEquals(floatArrayOf(0.5f, 0.5f, 0.5f), samples)
        assertEquals(3, source.readCount)
        assertEquals(1, source.closed)
        assertEquals(0, errors)
    }

    @Test
    fun stopBeforeReadyFreesTheMicrophoneAndCallsNothing() {
        val source = FakeSource(2).also { source = it }
        start()

        assertTrue(recorder.stop().isEmpty())
        read()

        assertEquals(0, source.readCount)
        assertEquals(1, source.closed)
        assertEquals(0, ready + errors)
    }

    @Test
    fun noCallbackThatIsStillWaitingComesAfterStop() {
        source = FakeSource(2)
        start()
        reading!!.invoke()

        recorder.stop()
        core.runAll()

        assertEquals(0, ready + errors)
    }

    @Test
    fun reportsAMicrophoneThatCannotBeOpenedOnce() {
        source = null
        start()

        read()

        assertEquals(1, errors)
        assertEquals(0, ready)
    }

    @Test
    fun reportsAReadErrorOnceAndFreesTheMicrophone() {
        val source = FakeSource(2, -3).also { source = it }
        start()

        read()

        assertEquals(1, errors)
        assertEquals(1, source.closed)
    }

    @Test
    fun reportsAReadThatThrows() {
        val source = FakeSource(2).also { source = it }
        source.onRead = { error("the device is gone") }
        start()

        read()

        assertEquals(1, errors)
        assertEquals(1, source.closed)
        assertEquals(listOf("Recording failed: IllegalStateException"), reports)
    }

    @Test
    fun aNewStartBeginsWithNoSamples() {
        source = FakeSource(2)
        start()
        read()
        recorder.stop()

        source = FakeSource()
        start()

        assertTrue(recorder.stop().isEmpty())
    }

    @Test
    fun reportsAnErrorThatIsNotAnException() {
        val source = FakeSource(2).also { source = it }
        source.onRead = { throw NoClassDefFoundError() }
        start()

        read()

        assertEquals(1, errors)
        assertEquals(1, source.closed)
    }

    @Test
    fun keepsNoSoundAfterAnError() {
        source = FakeSource(2, -3)
        start()

        read()

        assertTrue(recorder.stop().isEmpty())
    }
}
