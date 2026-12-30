package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.audio.PcmSource

/** [source] itself when nobody wants the sound. */
fun watched(source: PcmSource, watcher: SoundWatcher, fault: SkinFault): PcmSource {
    val feed = fault.guarded { watcher.opened() } ?: return source
    return WatchedPcmSource(source, feed, fault)
}

/**
 * Passes on what [source] gives. [feed] hears the samples in the recorder's own array before
 * [read] returns, so it must not wait.
 */
private class WatchedPcmSource(
    private val source: PcmSource,
    private val feed: SoundFeed,
    private val fault: SkinFault,
) : PcmSource {
    override fun read(buffer: ShortArray): Int {
        val count = source.read(buffer)
        if (count > 0) fault.guarded { feed.heard(buffer, count) }
        return count
    }

    override fun close() {
        try {
            source.close()
        } finally {
            fault.guarded { feed.closed() }
        }
    }
}
