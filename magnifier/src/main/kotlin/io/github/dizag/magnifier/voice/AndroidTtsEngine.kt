package io.github.dizag.magnifier.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice

/** The engine that the person chose in the settings of the phone. */
class AndroidTtsEngine private constructor(private val tts: TextToSpeech) : TtsEngine {
    /** The engine's own objects for what [voices] offered last. */
    private var known = emptyMap<String, Voice>()

    override val longest: Int get() = TextToSpeech.getMaxSpeechInputLength()

    override fun voices(): List<OfferedVoice>? {
        known = tts.voices?.associateBy { it.name } ?: return null
        return known.values.map { it.offered() }
    }

    override fun speak(text: String, voice: OfferedVoice, id: String): Boolean =
        known[voice.name]?.let(tts::setVoice) == TextToSpeech.SUCCESS &&
            tts.speak(text, TextToSpeech.QUEUE_ADD, null, id) == TextToSpeech.SUCCESS

    override fun stop() {
        tts.stop()
    }

    override fun close() = tts.shutdown()

    private fun Voice.offered() = OfferedVoice(
        name = name,
        language = locale.language,
        needsNetwork = isNetworkConnectionRequired,
        installed = TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in features.orEmpty(),
        quality = quality,
    )

    /** Every piece is done in one of these ways; the phone may also stop one by itself. */
    private class Progress(private val onDone: (id: String, ok: Boolean) -> Unit) : UtteranceProgressListener() {
        override fun onStart(id: String) = Unit
        override fun onDone(id: String) = onDone(id, true)
        override fun onStop(id: String, interrupted: Boolean) = onDone(id, false)

        @Deprecated("The one with the code of the error calls it.")
        override fun onError(id: String) = onDone(id, false)
    }

    companion object {
        /**
         * Call it on the main thread, where the phone reports the start: a good start is then told only after the
         * constructor has returned.
         */
        fun open(context: Context, onReady: (TtsEngine?) -> Unit, onDone: (id: String, ok: Boolean) -> Unit) {
            var tts: TextToSpeech? = null
            tts = TextToSpeech(context.applicationContext) { status ->
                val started = tts?.takeIf { status == TextToSpeech.SUCCESS }
                started?.setOnUtteranceProgressListener(Progress(onDone))
                if (started == null) tts?.shutdown()
                onReady(started?.let { AndroidTtsEngine(it) })
            }
        }
    }
}
