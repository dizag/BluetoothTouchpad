package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.audio.PcmSource

/** [source] itself when nobody wants the sound. */
fun watched(source: PcmSource, watcher: SoundWatcher, fault: SkinFault): PcmSource {
    val feed = fault.guarded { watcher.opened() } ?: return source
    return WatchedPcmSource(source, feed, fault)
}

/** Gives the recorder what [source] gives, and only then lets [feed] hear it. */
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
