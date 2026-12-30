package io.github.dizag.magnifier.voice

/** An offline English voice, unless the test says otherwise. */
fun offered(
    name: String,
    language: String = "en",
    quality: Int = 300,
    needsNetwork: Boolean = false,
    installed: Boolean = true,
) = OfferedVoice(name, language, needsNetwork, installed, quality)

/** Keeps what it is given; the test decides when each piece is said. */
class FakeEngine(override val longest: Int = 100) : TtsEngine {
    data class Piece(val text: String, val voice: OfferedVoice, val id: String)

    /** Null is an engine that died. */
    var offers: List<OfferedVoice>? = listOf(offered("english"), offered("french", language = "fr"))
    var refuses = false
    val pieces = mutableListOf<Piece>()
    var stops = 0
        private set
    var closes = 0
        private set
    var timesAsked = 0
        private set

    val texts: List<String> get() = pieces.map { it.text }

    override fun voices(): List<OfferedVoice>? {
        checkOpen()
        timesAsked++
        return offers
    }

    override fun speak(text: String, voice: OfferedVoice, id: String): Boolean {
        checkOpen()
        check(text.length <= longest) { "Too long" }
        check(pieces.none { it.id == id }) { "The same id twice" }
        if (!refuses) pieces += Piece(text, voice, id)
        return !refuses
    }

    override fun stop() {
        checkOpen()
        stops++
    }

    override fun close() {
        checkOpen()
        closes++
    }

    private fun checkOpen() = check(closes == 0) { "Used after it was closed" }
}

/** The start of engines; the test decides when and how each start ends. */
class FakeStart {
    private val ready = mutableListOf<(TtsEngine?) -> Unit>()
    private lateinit var done: (String, Boolean) -> Unit

    val count: Int get() = ready.size

    fun open(onReady: (TtsEngine?) -> Unit, onDone: (String, Boolean) -> Unit) {
        ready += onReady
        done = onDone
    }

    fun answer(engine: TtsEngine?) = ready.last()(engine)

    fun done(piece: FakeEngine.Piece, ok: Boolean = true) = done(piece.id, ok)
}
