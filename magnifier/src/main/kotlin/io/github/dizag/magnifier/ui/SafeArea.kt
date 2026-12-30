package io.github.dizag.magnifier.ui

import android.os.Build
import android.view.View
import android.view.WindowInsets

/** Keeps what is in this view away from the bars of the phone and the cutout. Before Android 11 the phone does it. */
fun View.keepInSafeArea() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    setOnApplyWindowInsetsListener { view, insets ->
        val taken = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        view.setPadding(taken.left, taken.top, taken.right, taken.bottom)
        WindowInsets.CONSUMED
    }
}
