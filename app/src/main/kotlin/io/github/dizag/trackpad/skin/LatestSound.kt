package io.github.dizag.trackpad.skin

import java.util.concurrent.atomic.AtomicReference
import java.util.function.LongSupplier

/** Told when a recording starts. */
fun interface SoundWatcher {
    /** Null when nobody wants the sound. */
    fun opened(): SoundFeed?
}

/** The sound of one recording, told on its thread, so it must not wait. */
interface SoundFeed {
    /**
     * The first [count] of [samples]. The array is the caller's: it must not be changed here,
     * and it changes afterwards.
     */
    fun heard(samples: ShortArray, count: Int)

    fun closed()
}

/**
 * The newest piece of the sound of the newest recording, in memory only. [wanted] is asked
 * once, when a recording starts. [wake] tells the skin's thread that something is new; it
 * must not wait. [nanos] is the clock of the recordings, a [LongSupplier] because a Kotlin
 * function would make an object each time a frame asks it.
 */
class LatestSound(
    private val wanted: () -> Boolean,
    private val wake: () -> Unit,
    private val nanos: LongSupplier = LongSupplier(System::nanoTime),
) : SoundWatcher {
    /**
     * Each recording keeps its piece to itself, so one that is no longer in force cannot
     * put its sound in place of the new one's.
     */
    private inner class Feed : SoundFeed {
        val recorded = Recorded(nanos)
        val piece = AtomicReference<ShortArray?>()

        override fun heard(samples: ShortArray, count: Int) {
            if (current.get() !== this) return
            piece.set(samples.copyOf(count))
            wake()
        }

        override fun closed() {
            if (current.compareAndSet(this, null)) wake()
        }
    }

    private val current = AtomicReference<Feed?>()

    /** The recording in progress; null when nothing records. */
    val recorded: Recorded? get() = current.get()?.recorded

    val recording: Boolean get() = recorded != null

    /** The newest piece of the recording [of], once; null if none is new or it is no longer in progress. */
    fun take(of: Recorded): ShortArray? = current.get()?.takeIf { it.recorded === of }?.piece?.getAndSet(null)

    /** Drops the recording in progress and its sound. */
    fun clear() = current.set(null)

    override fun opened(): SoundFeed? {
        if (!wanted()) return null
        val feed = Feed()
        current.set(feed)
        wake()
        return feed
    }
}
