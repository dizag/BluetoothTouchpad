package io.github.dizag.magnifier.core.reading

/** All that decides when a photo is taken and the torch lit, in the measures of [FrameLook]. To be tuned on a phone. */
object AimingLimits {
    const val SHARP_FROM = 0.3f
    const val STILL_UP_TO = 0.35f
    const val DARK_BELOW = 20f

    const val STILL_FOR_MS = 600L
    const val DARK_FOR_MS = 500L

    /** The camera needs this long at most to get used to the torch. */
    const val NEW_LIGHT_FOR_MS = 1000L

    /** Frames come about every 100 ms. What was between two that are farther apart than this is not known. */
    const val LONGEST_GAP_MS = 400L
}
