package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.ProfileEditor
import io.github.dizag.trackpad.ports.Refreshed
import java.util.concurrent.Executor

/**
 * The known computers for the screens, null until they are first read. Reads and changes them on
 * [queue], where [editor] and [all] live, and shows what is stored afterwards.
 */
class ScreenComputers(
    private val queue: TaskQueue,
    screens: Executor,
    private val editor: () -> ProfileEditor,
    all: () -> List<ComputerProfile>,
) : ProfileEditor, Refreshed<List<ComputerProfile>?> by StoredValue(queue, screens, null, all) {
    override fun edit(id: HostId, change: (ComputerProfile) -> ComputerProfile) = changed { editor().edit(id, change) }

    override fun forget(id: HostId) = changed { editor().forget(id) }

    private fun changed(change: () -> Unit) {
        queue.post(change)
        refresh()
    }
}

/** The connected computer on top, the others by name. */
fun ordered(computers: List<ComputerProfile>, connected: HostId?): List<ComputerProfile> =
    computers.sortedWith(compareBy<ComputerProfile> { it.id != connected }.thenBy { it.name.lowercase() })

/** The profile of the connected computer, if there is one. */
fun connectedProfile(state: LinkState?, computers: List<ComputerProfile>?): ComputerProfile? {
    val connected = state as? LinkState.Connected ?: return null
    return computers?.find { it.id == connected.host }
}

/**
 * The connected computer, if it is known to have no profile: there is nothing to edit until the
 * first-connect question about it is answered.
 */
fun withoutProfile(state: LinkState?, computers: List<ComputerProfile>?): LinkState.Connected? {
    val connected = state as? LinkState.Connected ?: return null
    return connected.takeIf { computers != null && computers.none { it.id == connected.host } }
}
