package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.output.PointerOut
import io.github.dizag.trackpad.core.output.Releasable

/** A seam for measuring how long a finger movement takes to leave the phone. Core thread only. */
interface LatencyProbe {
    /** A touch frame from [eventTimeMs] is about to be handled. */
    fun touched(eventTimeMs: Long)

    fun pointer(out: PointerOut): PointerOut

    fun link(link: HidLink): HidLink

    /** Releasing drops movement not sent yet, which the probe must then forget. */
    fun releasable(output: Releasable): Releasable
}
