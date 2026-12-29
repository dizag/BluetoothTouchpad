package io.github.dizag.trackpad.core.gesture

/**
 * The thresholds of the gestures. A finger that stays within [moveSlopDp] has not moved; a touch
 * no longer than [tapMaxMs] is a tap; fingers landing within [landingGraceMs] of the first one
 * belong to the same gesture. A moving finger is sampled at least every [maxSampleGapMs]; after
 * a longer silence it was still, so its speed is not judged over the whole silence.
 *
 * A finger that rests for [holdMs] is held; with [holdDrag] it then drags. A drag survives a lift
 * of up to [dragLiftGraceMs]. With [fastDrag] a tap waits [fastDragWaitMs] for a second touch that
 * drags. Several fingers that are up within [multiTapMaxMs] without moving have tapped; three
 * swipe after [swipeDp]; two pinch after their distance changes by [pinchStartDp] and zoom a step
 * for every [zoomStepDp], or scroll after both move [scrollStartDp] the same way. The speed a scroll
 * ends with is judged over the last [velocityWindowMs].
 */
data class GestureConfig(
    val moveSlopDp: Float = 3f,
    val tapMaxMs: Long = 200,
    val landingGraceMs: Long = 80,
    val maxSampleGapMs: Long = 16,
    val holdMs: Long = 300,
    val dragLiftGraceMs: Long = 400,
    val multiTapMaxMs: Long = 250,
    val swipeDp: Float = 40f,
    val pinchStartDp: Float = 16f,
    val zoomStepDp: Float = 40f,
    val scrollStartDp: Float = 8f,
    val velocityWindowMs: Long = 40,
    val holdDrag: Boolean = true,
    val fastDrag: Boolean = false,
    val fastDragWaitMs: Long = 200,
)
