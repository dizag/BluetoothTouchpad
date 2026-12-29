package io.github.dizag.trackpad.core.gesture

/** One reading of the fingers on the pad. */
internal interface Gesture {
    /** A frame with fingers on the pad; returns the gesture that leads from here on. */
    fun onFrame(f: TouchFrame): Gesture

    /** All fingers are up. */
    fun onLift(timeMs: Long)

    /** The touch means nothing any more: withdraw what is scheduled, let go of what is held. */
    fun cancel()
}

/** Nothing more comes of this touch. */
internal object Silent : Gesture {
    override fun onFrame(f: TouchFrame): Gesture = this

    override fun onLift(timeMs: Long) = Unit

    override fun cancel() = Unit
}
