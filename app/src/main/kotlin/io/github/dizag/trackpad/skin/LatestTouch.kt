package io.github.dizag.trackpad.skin

import java.util.concurrent.atomic.AtomicLong

/** Where the finger of the skin is. Told on the touch path, so it must not wait. */
interface TouchWatcher {
    fun at(x: Float, y: Float)

    fun lifted()
}

/**
 * The newest finger position, for the skin's thread to read when it comes to it.
 * [wanted] is asked at every touch: one that nobody wants wakes nobody, is not kept, and takes
 * the place of the one kept before. After a change of what is wanted, the next touch of a finger
 * that is still down decides. [wake] tells the skin's thread that something is new. Neither
 * may wait.
 */
class LatestTouch(private val wanted: () -> Boolean, private val wake: () -> Unit) : TouchWatcher {
    /** Both floats in one number, so that a reader never gets half of a position. */
    private val latest = AtomicLong(NONE)

    override fun at(x: Float, y: Float) = set(pack(x, y))

    override fun lifted() = set(NONE)

    /** Puts x and y into [into]. False when no finger is down. */
    fun read(into: FloatArray): Boolean {
        val packed = latest.get()
        val x = Float.fromBits((packed ushr Int.SIZE_BITS).toInt())
        if (x.isNaN()) return false
        into[0] = x
        into[1] = Float.fromBits(packed.toInt())
        return true
    }

    fun clear() = latest.set(NONE)

    private fun set(packed: Long) {
        val wanted = wanted()
        latest.set(if (wanted) packed else NONE)
        if (wanted) wake()
    }

    private companion object {
        val NONE = pack(Float.NaN, Float.NaN)

        fun pack(x: Float, y: Float): Long =
            (x.toRawBits().toLong() shl Int.SIZE_BITS) or (y.toRawBits().toLong() and 0xFFFFFFFFL)
    }
}
