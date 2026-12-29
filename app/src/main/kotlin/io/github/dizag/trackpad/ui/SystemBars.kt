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

/** Keeps a view at the bottom of the screen clear of the camera cutout and any bar still shown. */
fun View.padForBottomInsets() {
    // Older versions lay the window out inside the bars by themselves.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val start = paddingLeft
    val end = paddingRight
    val bottom = paddingBottom
    setOnApplyWindowInsetsListener { view, insets ->
        val taken = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        view.setPadding(start + taken.left, view.paddingTop, end + taken.right, bottom + taken.bottom)
        insets
    }
}
