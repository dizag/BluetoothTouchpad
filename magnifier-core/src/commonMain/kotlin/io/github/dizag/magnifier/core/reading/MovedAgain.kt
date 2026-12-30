package io.github.dizag.magnifier.core.reading

/**
 * Whether the phone was moved after a photo without text: the same still picture would only give the same photo. The
 * torch changes the picture too, so for a while after it nothing is taken for a move.
 */
class MovedAgain {
    private var isAwaited = false
    private var wasLit = false
    private var litOrPutOutAt: Long? = null

    fun await() {
        isAwaited = true
        wasLit = false
        litOrPutOutAt = null
    }

    fun forget() {
        isAwaited = false
    }

    /** True from the first move on, and always when none is awaited. */
    fun onFrame(look: FrameLook, isLit: Boolean): Boolean {
        if (isLit != wasLit) litOrPutOutAt = look.timeMs
        wasLit = isLit
        val isNewLight = litOrPutOutAt?.let { look.timeMs - it < AimingLimits.NEW_LIGHT_FOR_MS } ?: false
        if (!isNewLight && look.movement > AimingLimits.STILL_UP_TO) isAwaited = false
        return !isAwaited
    }
}
