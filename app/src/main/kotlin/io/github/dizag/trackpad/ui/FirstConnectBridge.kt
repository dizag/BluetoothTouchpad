package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.ports.Observed

/** Carries the question from the core thread to the screens and the answers back to the core. */
class FirstConnectBridge(
    private val pending: ScreenValue<LinkState.Connected?>,
    private val core: TaskQueue,
    /** Asked for only on the core queue, where it lives. */
    private val answers: () -> FirstConnectAnswers,
) : FirstConnect, Observed<LinkState.Connected?> by pending {
    /** Called on the core thread. */
    fun publish(computer: LinkState.Connected?) = pending.set(computer)

    override fun save(profile: ComputerProfile) = core.post { answers().save(profile) }

    override fun dismiss(host: HostId) = core.post { answers().dismiss(host) }
}
