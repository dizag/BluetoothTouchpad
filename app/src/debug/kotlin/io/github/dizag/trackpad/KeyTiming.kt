package io.github.dizag.trackpad

import android.util.Log
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidLink

/** A debug build logs the timing of the keys under the tag TrackpadKeys. */
fun timedKeys(link: HidLink, scheduler: Scheduler): HidLink =
    KeyTimingLog(link, scheduler) { Log.i("TrackpadKeys", it) }
