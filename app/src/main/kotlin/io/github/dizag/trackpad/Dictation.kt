package io.github.dizag.trackpad

import android.content.Context
import android.util.Log
import io.github.dizag.trackpad.audio.AndroidPcmSource
import io.github.dizag.trackpad.audio.MicRecorder
import io.github.dizag.trackpad.core.Haptics
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.dictation.DictationActions
import io.github.dizag.trackpad.core.dictation.DictationFlow
import io.github.dizag.trackpad.core.dictation.LinkWatch
import io.github.dizag.trackpad.core.dictation.StatusSink
import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.text.TextComposer
import io.github.dizag.trackpad.core.typing.Typist
import io.github.dizag.trackpad.speech.sherpaRecognizer

/** The parts of dictation put together. Creating it starts loading the Bulgarian speech model. */
class Dictation(
    context: Context,
    queue: TaskQueue,
    scheduler: Scheduler,
    composer: TextComposer,
    typist: Typist,
    haptics: Haptics,
    status: StatusSink,
) {
    private val watch: LinkWatch = LinkWatch { flow.linkLost() }
    private val flow: DictationFlow = DictationFlow(
        MicRecorder({ AndroidPcmSource.open(context) }, queue, { Log.w("Microphone", it) }),
        sherpaRecognizer(context.assets, queue),
        composer,
        typist,
        haptics,
        status,
        scheduler,
        watch::isConnected,
    )

    /** Must hear the link before the session does. */
    val linkListener: LinkListener get() = watch

    /** For the screen's thread. */
    val input: DictationActions = CoreDictationInput(queue) { flow }

    /** No screen is left: nothing said so far gets typed and the microphone stops. Core thread. */
    fun onHidden() = flow.linkLost()
}
