package io.github.dizag.trackpad.core.gesture

/**
 * The thresholds of the gestures. A finger that stays within [moveSlopDp] has not moved; a touch
 * no longer than [tapMaxMs] is a tap; fingers landing within [landingGraceMs] of the first one
 * belong to the same gesture. A moving finger is sampled at least every [maxSampleGapMs]; after
 * a longer silence it was still, so its speed is not judged over the whole silence.
 */
data class GestureConfig(
    val moveSlopDp: Float = 3f,
    val tapMaxMs: Long = 200,
    val landingGraceMs: Long = 80,
    val maxSampleGapMs: Long = 16,
)
