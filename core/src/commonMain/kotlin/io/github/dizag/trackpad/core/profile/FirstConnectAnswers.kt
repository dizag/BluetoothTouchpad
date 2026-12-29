package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId

/** What the user can say when asked about a new computer. */
interface FirstConnectAnswers {
    fun save(profile: ComputerProfile)

    /** Not to be asked about [host] again while it stays connected. */
    fun dismiss(host: HostId)
}
