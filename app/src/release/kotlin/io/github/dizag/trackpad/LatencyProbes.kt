package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.output.PointerOut
import io.github.dizag.trackpad.core.output.Releasable

private object NoLatencyProbe : LatencyProbe {
    override fun touched(eventTimeMs: Long) = Unit

    override fun pointer(out: PointerOut) = out

    override fun link(link: HidLink) = link

    override fun releasable(output: Releasable) = output
}

/** A release build measures nothing. */
fun latencyProbe(@Suppress("UNUSED_PARAMETER") nowMs: () -> Long): LatencyProbe = NoLatencyProbe
