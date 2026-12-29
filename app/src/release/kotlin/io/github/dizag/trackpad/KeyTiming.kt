package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidLink

/** A release build measures nothing. */
fun timedKeys(link: HidLink, @Suppress("UNUSED_PARAMETER") scheduler: Scheduler): HidLink = link
