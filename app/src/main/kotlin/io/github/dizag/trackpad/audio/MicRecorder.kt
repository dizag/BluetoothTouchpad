package io.github.dizag.trackpad.audio

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.dictation.Recorder
import kotlin.concurrent.thread

/**
 * Reads the microphone on a thread of its own and keeps the sound in memory only. [open] gives
 * null when there is no microphone to use. [report] gets the unexpected errors, never
 * the sound.
 * [start] and [stop] are for the core thread.
 */
class MicRecorder(
    private val open: () -> PcmSource?,
    private val core: TaskQueue,
    private val report: (String) -> Unit,
    private val spawn: (() -> Unit) -> Unit = { thread(name = "microphone", block = it) },
) : Recorder {
    /** One recording. Its thread frees the microphone once it is stopped. */
    private class Take {
        @Volatile
        var stopped = false
        val sound = SampleBuffer()
    }

    private var current: Take? = null

    override fun start(onReady: () -> Unit, onError: () -> Unit) {
        current?.stopped = true
        val take = Take()
        current = take
        spawn { record(take, onReady, onError) }
    }

    override fun stop(): FloatArray {
        val take = current ?: return FloatArray(0)
        current = null
        take.stopped = true
        return take.sound.toFloatArray()
    }

    private fun record(take: Take, onReady: () -> Unit, onError: () -> Unit) {
        val heard = try {
            open()?.let { source ->
                try {
                    read(source, take, onReady)
                } finally {
                    source.close()
                }
            } ?: false
        } catch (e: Throwable) {
            // Errors too, or the request would stay open with no answer.
            report("Recording failed: ${e.javaClass.simpleName}")
            false
        }
        // Told only now, when the microphone is free again. The sound of a failed take is let go.
        if (!heard) {
            tell(take) {
                current = null
                onError()
            }
        }
    }

    /** Reads until the take is stopped. False if the microphone failed before that. */
    private fun read(source: PcmSource, take: Take, onReady: () -> Unit): Boolean {
        val chunk = ShortArray(CHUNK_SAMPLES)
        var ready = false
        while (!take.stopped) {
            val count = source.read(chunk)
            if (count <= 0) return false
            take.sound.append(chunk, count)
            if (!ready) tell(take, onReady)
            ready = true
        }
        return true
    }

    /** Asked on the core thread, so nothing is called after [stop]. */
    private fun tell(take: Take, callback: () -> Unit) = core.post { if (!take.stopped) callback() }

    private companion object {
        /**
         * 20 ms a read. A recording ends without the read in progress and without what is
         * still unread in the system's buffer.
         */
        const val CHUNK_SAMPLES = 320
    }
}
