package io.github.dizag.trackpad.skin

/** The value at [share] of the way from [least] to [most]. */
internal fun between(least: Float, most: Float, share: Float): Float = least + (most - least) * share
