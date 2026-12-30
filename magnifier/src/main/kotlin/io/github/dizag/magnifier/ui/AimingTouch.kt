package io.github.dizag.magnifier.ui

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import io.github.dizag.magnifier.camera.CameraControl

/** Fingers on the picture of the camera: two zoom, a tap focuses. */
class AimingTouch(context: Context, private val camera: CameraControl) : View.OnTouchListener {
    private val pinch = pinch(context, camera::zoomBy)

    private val tap = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(event: MotionEvent): Boolean {
                camera.focusAt(event.x, event.y)
                return true
            }
        },
    ).apply { setIsLongpressEnabled(false) }

    fun listenOn(picture: View) = picture.setOnTouchListener(this)

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        pinch.onTouchEvent(event)
        if (tap.onTouchEvent(event)) view.performClick()
        return true
    }
}
