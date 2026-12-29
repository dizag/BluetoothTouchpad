package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId

/** Says whether a computer has a profile and takes new ones. */
interface ProfileKeeper {
    fun isKnown(host: HostId): Boolean

    fun save(p: ComputerProfile)
}
