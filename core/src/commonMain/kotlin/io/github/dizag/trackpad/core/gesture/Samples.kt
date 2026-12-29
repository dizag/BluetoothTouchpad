package io.github.dizag.trackpad.core.gesture

import kotlin.math.hypot

internal fun Finger.distanceTo(other: Finger) = hypot(other.x - x, other.y - y)

/** The time between two samples of a moving finger. */
internal fun GestureConfig.sampleMs(fromMs: Long, toMs: Long) = (toMs - fromMs).coerceAtMost(maxSampleGapMs)
