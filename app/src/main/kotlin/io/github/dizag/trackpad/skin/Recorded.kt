package io.github.dizag.trackpad.skin

import java.util.function.LongSupplier

/**
 * How long one recording has been going on, from when this was made, by the clock [nanos]. There
 * is one for each recording, so it also tells them apart. It holds no sound. Any thread.
 */
class Recorded(private val nanos: LongSupplier) {
    private val start = nanos.asLong

    val seconds: Float get() = secondsOf(nanos.asLong - start)
}
