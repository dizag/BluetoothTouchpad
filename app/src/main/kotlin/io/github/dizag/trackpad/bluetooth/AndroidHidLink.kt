package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkControl

/**
 * The link as the rest of the app holds it. [send] belongs to the core thread; the
 * [LinkControl] calls may come from any thread and are carried over to it.
 */
class AndroidHidLink(
    private val core: TaskQueue,
    sender: HidLink,
    private val control: LinkControl,
) : HidLink by sender, LinkControl {
    override fun start(lastHost: HostId?) = core.post { control.start(lastHost) }

    override fun connect(host: HostId) = core.post { control.connect(host) }

    override fun stop() = core.post { control.stop() }
}
