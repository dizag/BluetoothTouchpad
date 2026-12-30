package io.github.dizag.magnifier.camera

/** Where the picture of the camera is shown: the size of its view and how the screen is turned. */
data class CameraPlace(val width: Int, val height: Int, val rotation: Int)

/** Notices that the picture must be made for another place. */
class PlaceChange {
    private var known: CameraPlace? = null

    /** The first place is not a change. A view that is not laid out has no place yet. */
    fun isNew(place: CameraPlace): Boolean {
        if (place.width == 0 || place.height == 0) return false
        val before = known
        known = place
        return before != null && before != place
    }
}
