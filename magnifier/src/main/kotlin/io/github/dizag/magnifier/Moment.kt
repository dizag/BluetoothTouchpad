package io.github.dizag.magnifier

import io.github.dizag.magnifier.camera.CameraTrouble
import io.github.dizag.magnifier.core.reading.ReadingState
import io.github.dizag.magnifier.core.reading.Stage
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** All that the magnifier knows at one moment; the screen draws it. */
data class Moment<out P>(
    val reading: ReadingState = ReadingState(Stage.AIMING, "", ReadingLanguage.ENGLISH, null, null),
    /** The page being read or shown. Null while the camera is to be seen. */
    val photo: P? = null,
    val camera: CameraCondition = CameraCondition.Opening,
    val isTorchOn: Boolean = false,
    val permission: CameraPermission = CameraPermission.NOT_ASKED,
)

/** Whether there is a picture from the camera. */
sealed interface CameraCondition {
    data object Opening : CameraCondition
    data class Ready(val hasTorch: Boolean) : CameraCondition
    data class Broken(val trouble: CameraTrouble) : CameraCondition
}

/** What became of the question whether the camera may be used. */
enum class CameraPermission {
    /** Also after a question that was interrupted, for that is no answer. */
    NOT_ASKED,
    BEING_ASKED,
    REFUSED,
}
