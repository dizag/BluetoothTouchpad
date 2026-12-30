package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.Finger

val NO_FINGERS: List<Finger> = emptyList()

fun oneFinger(x: Float, y: Float): List<Finger> = listOf(Finger(0, x, y))
