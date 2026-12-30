package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.LoadedOnce
import io.github.dizag.magnifier.TaskQueue
import io.github.dizag.magnifier.core.reading.Speaker
import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.text.ReadingLanguage
import io.github.dizag.magnifier.core.voice.SentenceVoice

/**
 * Speaks with a voice of the app, one speech at a time: a new one stops the one before it. All calls come on the thread
 * of [main], where [voice] and [player] answer too. The first sound comes sooner when the voice is prepared early, with
 * [LoadedOnce.prepare].
 */
class BulgarianVoice(
    private val voice: LoadedOnce<SentenceVoice>,
    private val player: PcmPlayer,
    main: TaskQueue,
) : Speaker {
    private val speeches = OneSpeech<BulgarianSpeech>(main)

    /** The voice has one language, so [language] changes nothing. */
    override fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech =
        speeches.begin(onEnd) { onOver ->
            BulgarianSpeech(voice, player) {
                player.stop()
                onOver(it)
            }
        }
}
