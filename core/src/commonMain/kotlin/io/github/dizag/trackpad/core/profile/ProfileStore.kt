package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId

/** Keeps the profiles between processes. */
interface ProfileStore {
    /** Null if nothing usable is stored for [id]. */
    fun load(id: HostId): ComputerProfile?

    fun save(p: ComputerProfile)

    fun all(): List<ComputerProfile>

    /** Nothing happens without a profile for [id]. */
    fun forget(id: HostId)
}
