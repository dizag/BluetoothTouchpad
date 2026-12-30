package io.github.dizag.magnifier.camera

import android.hardware.display.DisplayManager
import android.view.View

/**
 * Tells when the picture in [view] must be made anew: the view has another size, or the screen is turned. A phone turned
 * upside down changes no size and starts no new screen, so the display is asked too.
 */
class PlaceWatch(private val view: View, private val onChange: () -> Unit) {
    private val displays = view.context.getSystemService(DisplayManager::class.java)
    private var change = PlaceChange()
    private val tell = Runnable { onChange() }
    private val onLayout = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> look() }
    private val onDisplay = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(display: Int) = Unit
        override fun onDisplayRemoved(display: Int) = Unit
        override fun onDisplayChanged(display: Int) {
            if (display == view.display?.displayId) look()
        }
    }

    fun start() {
        change = PlaceChange()
        look()
        view.addOnLayoutChangeListener(onLayout)
        displays.registerDisplayListener(onDisplay, view.handler)
    }

    fun stop() {
        view.removeOnLayoutChangeListener(onLayout)
        displays.unregisterDisplayListener(onDisplay)
        view.removeCallbacks(tell)
    }

    /** Told after the layout is over. */
    private fun look() {
        val rotation = view.display?.rotation ?: return
        if (!change.isNew(CameraPlace(view.width, view.height, rotation))) return
        view.removeCallbacks(tell)
        view.post(tell)
    }
}
