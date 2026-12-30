package io.github.dizag.magnifier.ui

import android.content.Context
import android.view.ScaleGestureDetector

/** Two fingers that spread or close. A second tap that is held does not count as one: taps have their own meaning. */
fun pinch(context: Context, onSpread: (Float) -> Unit) = ScaleGestureDetector(
    context,
    object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            onSpread(detector.scaleFactor)
            return true
        }
    },
).apply { isQuickScaleEnabled = false }
