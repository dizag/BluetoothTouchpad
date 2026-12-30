package io.github.dizag.trackpad.skin

import kotlin.math.abs
import kotlin.math.exp

/**
 * [value] after [seconds] on the way to [target]; [rate] is per second. The way covered
 * depends only on the time, not on how many frames it was cut into.
 */
fun ease(value: Float, target: Float, rate: Float, seconds: Float): Float =
    ease(value, target, wayLeft(rate, seconds))

/** The same for many values that share a rate and a time: [left] is their [wayLeft], worked out once. */
fun ease(value: Float, target: Float, left: Float): Float = target + (value - target) * left

/** The share of the way to a target that is still left after [seconds]. */
fun wayLeft(rate: Float, seconds: Float): Float = exp(-rate * seconds)

/** [ease] that ends: once within [rest] of the target, it is the target itself. */
fun settle(value: Float, target: Float, rate: Float, seconds: Float, rest: Float): Float =
    settle(value, target, wayLeft(rate, seconds), rest)

/** The same for many values that share a rate and a time: [left] is their [wayLeft], worked out once. */
fun settle(value: Float, target: Float, left: Float, rest: Float): Float {
    val eased = ease(value, target, left)
    return if (abs(eased - target) <= rest) target else eased
}
