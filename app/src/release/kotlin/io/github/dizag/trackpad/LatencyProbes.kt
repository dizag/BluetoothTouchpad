package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.output.PointerOut

private object NoLatencyProbe : LatencyProbe {
    override fun touched(eventTimeMs: Long) = Unit

    override fun pointer(out: PointerOut) = out

    override fun link(link: HidLink) = link
}

/** A release build measures nothing. */
fun latencyProbe(@Suppress("UNUSED_PARAMETER") nowMs: () -> Long): LatencyProbe = NoLatencyProbe
