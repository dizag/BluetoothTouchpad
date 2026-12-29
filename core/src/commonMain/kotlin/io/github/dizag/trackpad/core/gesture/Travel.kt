package io.github.dizag.trackpad.core.gesture

/** What a set of fingers does by moving, measured from where they were when it was made. */
internal interface Travel {
    /** Once true the gesture stays what it is, whatever fingers come later. */
    val isRecognised: Boolean

    /** A frame with the same fingers. */
    fun on(f: TouchFrame)

    /** A recognised gesture is over: one of its fingers lifted. Told at most once. */
    fun end(timeMs: Long) = Unit
}

/** A travel that competes with others for the same fingers. */
internal interface Contender : Travel {
    /** Takes in a frame and says how near to being recognised this is: from 1 on it is there. */
    fun reach(f: TouchFrame): Float
}
