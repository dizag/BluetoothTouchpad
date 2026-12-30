package io.github.dizag.magnifier.core.reading

/** Whether something seen in the frames has lasted for [durationMs] without a break. */
internal class HeldFor(private val durationMs: Long) {
    private var since: Long? = null
    private var latest: Long? = null

    /** A frame older than the latest one says nothing. A long gap between frames is a break. */
    fun onFrame(timeMs: Long, holds: Boolean): Boolean {
        val before = latest
        if (before != null && timeMs < before) return false
        latest = timeMs
        if (before != null && timeMs - before > AimingLimits.LONGEST_GAP_MS) since = null
        if (!holds) {
            since = null
            return false
        }
        val start = since ?: timeMs.also { since = it }
        return timeMs - start >= durationMs
    }

    fun restart() {
        since = null
        latest = null
    }
}
