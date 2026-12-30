package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.typing.SpokenLanguage

/** From the button to samples: when the microphone starts and stops. */
internal class Recording(
    private val recorder: Recorder,
    private val scheduler: Scheduler,
    private val connected: () -> Boolean,
    private val signals: DictationSignals,
    private val listener: RecordingListener,
    private val onSamples: (FloatArray, SpokenLanguage) -> Unit,
) {
    /** One run of the microphone; a callback of an earlier one no longer matches. */
    private class Take(val spoken: SpokenLanguage) {
        var limit: Cancellable? = null
    }

    /** The button that is down; the others do nothing until it is let go. */
    private var held: SpokenLanguage? = null

    /** The wait that tells a hold from a tap. */
    private var wait: Cancellable? = null
    private var take: Take? = null

    val isRunning: Boolean get() = take != null

    fun press(spoken: SpokenLanguage) {
        if (held != null) return
        held = spoken
        wait = scheduler.at(scheduler.nowMs() + HOLD_MS) { start(spoken) }
    }

    fun release(spoken: SpokenLanguage) {
        if (letGo(spoken)) finish()
    }

    /** Like [release], but nothing of what was said is used. */
    fun cancel(spoken: SpokenLanguage) {
        if (letGo(spoken) && discard()) signals.interrupted()
    }

    /** Stops and throws the samples away. False if nothing was being recorded. */
    fun discard(): Boolean {
        if (end() == null) return false
        recorder.stop()
        return true
    }

    /** False if [spoken] is not the button that is down. */
    private fun letGo(spoken: SpokenLanguage): Boolean {
        if (spoken != held) return false
        held = null
        wait?.cancel()
        return true
    }

    private fun start(spoken: SpokenLanguage) {
        if (!connected()) return signals.noLink()
        val mine = Take(spoken)
        take = mine
        mine.limit = scheduler.at(scheduler.nowMs() + LONGEST_RECORDING_MS) { finish() }
        listener.onRecording()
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
        val ended = end() ?: return
        onSamples(recorder.stop(), ended.spoken)
    }

    private fun end(): Take? = take?.also {
        it.limit?.cancel()
        take = null
    }

    private companion object {
        const val HOLD_MS = 200L
    }
}
