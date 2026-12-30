package io.github.dizag.magnifier.camera

import androidx.camera.core.CameraState

/** Why there is no picture. */
enum class CameraTrouble {
    NO_PERMISSION,
    NO_CAMERA,

    /** Another app has it. The picture comes by itself when that app lets it go. */
    IN_USE,
    FAILED,
}

/** What an [error] of [CameraState] means for the person; null when the camera repairs it by itself. */
fun troubleOf(error: Int): CameraTrouble? = when (error) {
    CameraState.ERROR_OTHER_RECOVERABLE_ERROR -> null
    CameraState.ERROR_CAMERA_IN_USE, CameraState.ERROR_MAX_CAMERAS_IN_USE -> CameraTrouble.IN_USE
    CameraState.ERROR_CAMERA_REMOVED -> CameraTrouble.NO_CAMERA
    else -> CameraTrouble.FAILED
}
