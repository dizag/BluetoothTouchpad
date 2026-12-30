package io.github.dizag.trackpad.skin

import kotlin.math.exp

/**
 * [value] after [seconds] on the way to [target]; [rate] is per second. The way covered
 * depends only on the time, not on how many frames it was cut into.
 */
fun ease(value: Float, target: Float, rate: Float, seconds: Float): Float =
    target + (value - target) * exp(-rate * seconds)
