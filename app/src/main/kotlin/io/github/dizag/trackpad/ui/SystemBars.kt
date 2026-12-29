package io.github.dizag.trackpad.ui

import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController

/** Hides the status and navigation bars until the user swipes them in. */
fun Window.hideSystemBars() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        insetsController?.run {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.systemBars())
        }
    } else {
        @Suppress("DEPRECATION")
        decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
    }
}

/** Keeps the content of a view clear of the bars and the camera cutout, at the sides named. */
fun View.padForSystemBars(
    atLeft: Boolean = true,
    atTop: Boolean = true,
    atRight: Boolean = true,
    atBottom: Boolean = true,
) {
    // Older versions lay the window out inside the bars by themselves.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val left = paddingLeft
    val top = paddingTop
    val right = paddingRight
    val bottom = paddingBottom
    setOnApplyWindowInsetsListener { view, insets ->
        val taken = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        view.setPadding(
            left + if (atLeft) taken.left else 0,
            top + if (atTop) taken.top else 0,
            right + if (atRight) taken.right else 0,
            bottom + if (atBottom) taken.bottom else 0,
        )
        insets
    }
}
