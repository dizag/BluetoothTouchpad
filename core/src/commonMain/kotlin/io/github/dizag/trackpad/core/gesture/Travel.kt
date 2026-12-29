package io.github.dizag.trackpad.core.gesture

/** What a set of fingers does by moving, measured from where they were when it was made. */
internal interface Travel {
    /** Once true the gesture stays what it is, whatever fingers come later. */
    val isRecognised: Boolean

    /** A frame with the same fingers. */
    fun on(f: TouchFrame)
}
