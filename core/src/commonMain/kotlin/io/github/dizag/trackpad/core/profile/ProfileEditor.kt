package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId

/** Changes what the app knows about computers, as the user asks. */
interface ProfileEditor {
    /**
     * [change] gets the profile as it is now, not as a screen last saw it. A computer without
     * one stays without: only the answers to the first-connect question make a profile.
     */
    fun edit(id: HostId, change: (ComputerProfile) -> ComputerProfile)

    /** Only the profile goes: the pairing stays. */
    fun forget(id: HostId)
}
