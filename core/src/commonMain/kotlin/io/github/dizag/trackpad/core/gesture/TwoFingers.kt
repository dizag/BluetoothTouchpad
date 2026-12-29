package io.github.dizag.trackpad.core.gesture

/**
 * Two fingers, which mean one thing only: the contender that gets past its threshold first. If
 * several do in the same frame, the one furthest past it wins, and on a tie the one named first.
 */
internal class TwoFingers(private val contenders: List<Contender>) : Travel {
    private var winner: Contender? = null

    override val isRecognised: Boolean get() = winner != null

    override fun on(f: TouchFrame) {
        val leading = winner ?: furthest(f)?.also { winner = it }
        leading?.on(f)
    }

    override fun end(timeMs: Long) {
        winner?.end(timeMs)
    }

    private fun furthest(f: TouchFrame): Contender? {
        // Every contender sees every frame until one wins.
        val reaches = contenders.map { it to it.reach(f) }
        return reaches.filter { it.second >= 1f }.maxByOrNull { it.second }?.first
    }
}
