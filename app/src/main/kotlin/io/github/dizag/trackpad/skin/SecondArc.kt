package io.github.dizag.trackpad.skin

/** A part of a circle, in turns from the top, clockwise: where it starts and how much of the circle it is. */
class Arc(var from: Float, var share: Float)

/**
 * The arc that shows the parts of the second. It grows from nothing to the whole circle during one
 * second; during the next its start follows until nothing is left.
 */
fun secondArc(seconds: Float, into: Arc) {
    val phase = seconds % 2
    into.from = (phase - 1).coerceAtLeast(0f)
    into.share = phase.coerceAtMost(1f) - into.from
}
