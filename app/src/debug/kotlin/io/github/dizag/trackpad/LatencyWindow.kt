package io.github.dizag.trackpad

/**
 * Collects the samples of [LENGTH_MS] of continuous movement and writes one summary line.
 * Adding a sample allocates nothing.
 */
class LatencyWindow(private val write: (String) -> Unit) {
    /** Samples by whole milliseconds; the last one also takes everything slower. */
    private val histogram = IntArray(SLOWEST_MS + 1)
    private var count = 0
    private var worstMs = 0
    private var startedMs = 0L
    private var lastMs = 0L

    fun add(latencyMs: Int, atMs: Long) {
        if (count > 0 && atMs - lastMs > PAUSE_MS) clear()
        if (count == 0) startedMs = atMs
        lastMs = atMs
        histogram[latencyMs.coerceIn(0, SLOWEST_MS)]++
        worstMs = maxOf(worstMs, latencyMs)
        count++
        if (atMs - startedMs >= LENGTH_MS) {
            write(
                "${LENGTH_MS / 1000} s of movement: p50 ${percentile(50)} ms, p95 ${percentile(95)} ms, " +
                    "worst $worstMs ms, $count samples",
            )
            clear()
        }
    }

    private fun percentile(percent: Int): Int {
        val rank = (count * percent + 99) / 100
        var seen = 0
        return histogram.indices.first {
            seen += histogram[it]
            seen >= rank
        }
    }

    private fun clear() {
        histogram.fill(0)
        count = 0
        worstMs = 0
    }

    companion object {
        /** A longer silence means the movement was not continuous. */
        private const val PAUSE_MS = 1000L
        private const val LENGTH_MS = 60_000L
        private const val SLOWEST_MS = 200
    }
}
