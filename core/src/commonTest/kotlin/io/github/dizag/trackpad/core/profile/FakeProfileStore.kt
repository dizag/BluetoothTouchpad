package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId

/** Profiles in memory, counting the reads. */
class FakeProfileStore(vararg stored: ComputerProfile) : ProfileStore {
    val profiles = stored.associateBy { it.id }.toMutableMap()
    var loads = 0

    override fun load(id: HostId): ComputerProfile? {
        loads++
        return profiles[id]
    }

    override fun save(p: ComputerProfile) {
        profiles[p.id] = p
    }

    override fun forget(id: HostId) {
        profiles.remove(id)
    }

    override fun all(): List<ComputerProfile> = profiles.values.toList()
}
