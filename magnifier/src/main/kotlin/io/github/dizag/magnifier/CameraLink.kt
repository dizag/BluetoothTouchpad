package io.github.dizag.magnifier

import io.github.dizag.magnifier.camera.PhotoSource
import io.github.dizag.shared.TaskQueue

/**
 * The camera of the present screen. A turned phone has a new screen with a new camera, and the reading goes on. Without
 * a camera there are no photos.
 */
class CameraLink<P>(private val main: TaskQueue) : PhotoSource<P> {
    private var photos: PhotoSource<P>? = null
    private var light: ((Boolean) -> Unit)? = null

    fun connect(photos: PhotoSource<P>, light: (Boolean) -> Unit) {
        this.photos = photos
        this.light = light
    }

    fun disconnect() {
        photos = null
        light = null
    }

    fun torch(on: Boolean) {
        light?.invoke(on)
    }

    override fun take(onPhotos: (List<P>) -> Unit) = photos?.take(onPhotos) ?: main.post { onPhotos(emptyList()) }
}
