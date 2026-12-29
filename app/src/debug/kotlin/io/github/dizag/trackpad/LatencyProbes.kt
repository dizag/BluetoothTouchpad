package io.github.dizag.trackpad

import android.util.Log

/** A debug build logs the latency under the tag TrackpadLatency. */
fun latencyProbe(nowMs: () -> Long): LatencyProbe = LatencyLog(nowMs) { Log.i("TrackpadLatency", it) }
