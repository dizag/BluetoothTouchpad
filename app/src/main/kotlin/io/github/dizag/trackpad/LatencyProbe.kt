package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.output.PointerOut

/** A seam for measuring how long a finger movement takes to leave the phone. Core thread only. */
interface LatencyProbe {
    /** A touch frame from [eventTimeMs] is about to be handled. */
    fun touched(eventTimeMs: Long)

    fun pointer(out: PointerOut): PointerOut

    fun link(link: HidLink): HidLink
}
