package io.github.dizag.trackpad.core.gesture

/** Which travel the fingers of a frame may make: by their number, or none. */
internal fun travels(config: () -> GestureConfig, emit: (Intent) -> Unit): (TouchFrame) -> Travel? = { f ->
    when (f.fingers.size) {
        // On a tie the pinch wins: with one finger still, both reach their thresholds together.
        2 -> TwoFingers(listOf(Pinch(f, config, emit), Scroll(f, config, emit)))
        3 -> Swipe(f, config, emit)
        else -> null
    }
}
