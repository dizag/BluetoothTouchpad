package io.github.dizag.trackpad.skin

import java.util.concurrent.TimeUnit

internal val NANOS_PER_SECOND = TimeUnit.SECONDS.toNanos(1)

/** [nanos] in seconds. */
internal fun secondsOf(nanos: Long): Float = nanos.toFloat() / NANOS_PER_SECOND
