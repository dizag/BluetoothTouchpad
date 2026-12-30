package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.hid.HostId

/** The radio links under the profiles: one link carries every profile two devices share. */
interface RadioLinks {
    /** [onChange] is called on the core thread each time a link comes up or goes down from now on. */
    fun watch(onChange: (host: HostId, up: Boolean) -> Unit): Cancellable
}
