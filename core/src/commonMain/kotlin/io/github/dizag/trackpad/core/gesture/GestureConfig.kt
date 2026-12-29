package io.github.dizag.trackpad.core.gesture

/**
 * The thresholds of the gestures. A finger that stays within [moveSlopDp] has not moved; a touch
 * no longer than [tapMaxMs] is a tap; fingers landing within [landingGraceMs] of the first one
 * belong to the same gesture.
 */
data class GestureConfig(
    val moveSlopDp: Float = 3f,
    val tapMaxMs: Long = 200,
    val landingGraceMs: Long = 80,
)
