package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.Haptics
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.text.TextComposer
import io.github.dizag.trackpad.core.typing.Typist

/** Push to talk: hold, speak, let go, and the text is typed on the computer. */
class DictationFlow(
    recorder: Recorder,
    recognizer: SpeechRecognizer,
    composer: TextComposer,
    typist: Typist,
    haptics: Haptics,
    status: StatusSink,
    scheduler: Scheduler,
    connected: () -> Boolean,
) : DictationActions {
    private val signals = DictationSignals(haptics, status)
    private val delivery = Delivery(composer, typist, connected, signals)
    private val recording = Recording(recorder, scheduler, connected, signals) { samples ->
        recognizer.recognize(samples, delivery.expect())
    }
    private val corrections = Corrections(typist, composer, signals) {
        recording.isRunning || delivery.isBusy
    }

    override fun press() = recording.press()

    override fun release() = recording.release()

    /** Nothing said up to now gets typed, not even after a new connection. */
    fun linkLost() {
        delivery.linkLost()
        if (recording.discard()) signals.noLink()
    }

    override fun undo() = corrections.undo()

    override fun retype() = corrections.retype()
}
