package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.ProfileEditor
import java.util.concurrent.Executor

/** The known computers, for the screens. Null until they are first read. */
interface ComputerList {
    fun observe(observer: (List<ComputerProfile>?) -> Unit)

    fun stopObserving(observer: (List<ComputerProfile>?) -> Unit)
}

/**
 * The known computers for the screens: reads and changes them on [queue], where [editor] and
 * [all] live, and shows what is stored afterwards on the thread of [screens].
 */
class ScreenComputers(
    private val queue: TaskQueue,
    screens: Executor,
    private val editor: () -> ProfileEditor,
    private val all: () -> List<ComputerProfile>,
) : ComputerList, ProfileEditor {
    private val list = ScreenValue<List<ComputerProfile>?>(screens, null)

    override fun observe(observer: (List<ComputerProfile>?) -> Unit) {
        list.observe(observer)
        refresh()
    }

    override fun stopObserving(observer: (List<ComputerProfile>?) -> Unit) = list.stopObserving(observer)

    override fun edit(id: HostId, change: (ComputerProfile) -> ComputerProfile) = queue.post {
        editor().edit(id, change)
        read()
    }

    override fun forget(id: HostId) = queue.post {
        editor().forget(id)
        read()
    }

    /** Something other than a screen may have changed a profile. */
    fun refresh() = queue.post(::read)

    private fun read() = list.set(all())
}

/** The connected computer on top, the others by name. */
fun ordered(computers: List<ComputerProfile>, connected: HostId?): List<ComputerProfile> =
    computers.sortedWith(compareBy<ComputerProfile> { it.id != connected }.thenBy { it.name.lowercase() })

/**
 * The connected computer, if it is known to have no profile: there is nothing to edit until the
 * first-connect question about it is answered.
 */
fun withoutProfile(state: LinkState?, computers: List<ComputerProfile>?): LinkState.Connected? {
    val connected = state as? LinkState.Connected ?: return null
    return connected.takeIf { computers != null && computers.none { it.id == connected.host } }
}
