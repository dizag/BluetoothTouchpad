package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler

/** From the button to samples: when the microphone starts and stops. */
internal class Recording(
    private val recorder: Recorder,
    private val scheduler: Scheduler,
    private val connected: () -> Boolean,
    private val signals: DictationSignals,
    private val onSamples: (FloatArray) -> Unit,
) {
    /** One run of the microphone; a callback of an earlier one no longer matches. */
    private class Take {
        var limit: Cancellable? = null
    }

    private var held = false

    /** The wait that tells a hold from a tap. */
    private var wait: Cancellable? = null
    private var take: Take? = null

    val isRunning: Boolean get() = take != null

    fun press() {
        if (held) return
        held = true
        wait = scheduler.at(scheduler.nowMs() + HOLD_MS) { start() }
    }

    fun release() {
        held = false
        wait?.cancel()
        finish()
    }

    /** Stops and throws the samples away. False if nothing was being recorded. */
    fun discard(): Boolean {
        if (end() == null) return false
        recorder.stop()
        return true
    }

    private fun start() {
        if (!connected()) return signals.noLink()
        val mine = Take()
        take = mine
        mine.limit = scheduler.at(scheduler.nowMs() + LONGEST_MS) { finish() }
        recorder.start(
            onReady = { if (take === mine) signals.listening() },
            onError = {
                if (take === mine) {
                    end()
                    signals.micUnavailable()
                }
            },
        )
    }

    private fun finish() {
        if (end() != null) onSamples(recorder.stop())
    }

    private fun end(): Take? = take?.also {
        it.limit?.cancel()
        take = null
    }

    private companion object {
        const val HOLD_MS = 200L
        const val LONGEST_MS = 60_000L
    }
}
