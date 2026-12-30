package io.github.dizag.magnifier

import io.github.dizag.magnifier.camera.PhotoSource
import io.github.dizag.magnifier.core.reading.PageReader
import io.github.dizag.magnifier.core.reading.PageResult
import io.github.dizag.magnifier.core.reading.Speaker
import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** Takes the photo from the camera it is given; the test answers what is on it. */
class FakeReader(private val camera: PhotoSource<String>, private val onPhoto: (String) -> Unit) : PageReader {
    private var answer: ((PageResult) -> Unit)? = null
    var reads = 0
        private set

    override fun read(onResult: (PageResult) -> Unit) {
        reads++
        answer = onResult
        camera.take { photos ->
            if (answer === onResult) photos.firstOrNull()?.let(onPhoto) ?: onResult(PageResult.NoPhoto)
        }
    }

    override fun cancel() {
        answer = null
    }

    fun answer(result: PageResult) = checkNotNull(answer)(result)
}

/** Keeps what is said; the test decides how the latest speech is over. */
class FakeSpeaker : Speaker {
    val said = mutableListOf<String>()
    private var onEnd: ((SpeechEnd) -> Unit)? = null
    val isSpeaking: Boolean get() = onEnd != null

    override fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech {
        this.onEnd = onEnd
        return object : Speech {
            override fun say(text: String) {
                said += text
            }

            override fun end() = Unit

            override fun stop() {
                this@FakeSpeaker.onEnd = null
            }
        }
    }

    fun over(end: SpeechEnd) = checkNotNull(onEnd).also { onEnd = null }(end)
}
