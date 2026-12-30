package io.github.dizag.magnifier.core.reading

import io.github.dizag.magnifier.core.text.ReadingLanguage

/** Keeps every request; the test answers them by number, the first being 0. */
class FakePageReader : PageReader {
    var cancels = 0
    private val requests = mutableListOf<(PageResult) -> Unit>()

    val reads: Int get() = requests.size

    override fun read(onResult: (PageResult) -> Unit) {
        requests += onResult
    }

    override fun cancel() {
        cancels++
    }

    fun answer(result: PageResult, request: Int = requests.lastIndex) = requests[request](result)
}

/** Keeps every speech; the test decides when and how each is over. */
class FakeSpeaker : Speaker {
    val speeches = mutableListOf<FakeSpeech>()

    override fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech =
        FakeSpeech(language, onEnd).also { speeches += it }
}

/** A speech that refuses what makes no sense to a real one. */
class FakeSpeech(val language: ReadingLanguage, private val onEnd: (SpeechEnd) -> Unit) : Speech {
    val said = mutableListOf<String>()
    var ended = false
        private set
    var stopped = false
        private set
    private var over = false

    override fun say(text: String) {
        check(!ended && !stopped && !over) { "Said after the end: $text" }
        said += text
    }

    override fun end() {
        check(!ended && !stopped && !over) { "Ended twice" }
        ended = true
    }

    override fun stop() {
        check(!stopped && !over) { "Stopped when already over" }
        stopped = true
    }

    /** The one news of the end, which comes later than what caused it. */
    fun over(how: SpeechEnd) {
        check(!over) { "Over twice" }
        check(how != SpeechEnd.FINISHED || ended) { "Finished while more could come" }
        over = true
        onEnd(how)
    }
}
