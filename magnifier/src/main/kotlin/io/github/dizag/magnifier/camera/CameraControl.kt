package io.github.dizag.magnifier.camera

import android.graphics.Bitmap

/** Takes photos of the page, each a [P]. */
fun interface PhotoSource<out P> {
    /**
     * [onPhotos] is called once, later, on the main thread. The photos are of the same page, the best guess first; there
     * are none if the camera could not take any. A take asked for during another one is made after it.
     */
    fun take(onPhotos: (List<P>) -> Unit)
}

/**
 * The camera as the screen works with it, on the main thread. The photos are upright and their pixels can be read.
 * While it is not open nothing happens, and [take] gives no photos.
 */
interface CameraControl : PhotoSource<Bitmap> {
    /** By how much the fingers have spread since the last call. */
    fun zoomBy(factor: Float)

    /** [x] and [y] are in the pixels of the view that shows the picture. */
    fun focusAt(x: Float, y: Float)

    /**
     * May be repeated for every frame. Nothing happens without a torch and during a [take]. A take with the torch on
     * gives a photo with it and one without it, and leaves it off.
     */
    fun torch(on: Boolean)

    /** Lets the camera and the torch go. A [take] not finished gives what it has. The photos stay good. */
    fun close()
}
