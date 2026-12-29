package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import java.util.concurrent.Executor

/** Carries the question from the core thread to [screens] and the answers back to [core]. */
class FirstConnectBridge(
    private val screens: Executor,
    private val core: TaskQueue,
    /** Asked for only on the core queue, where it lives. */
    private val answers: () -> FirstConnectAnswers,
) : FirstConnect {
    @Volatile
    private var pending: LinkState.Connected? = null

    private val observers = mutableSetOf<(LinkState.Connected?) -> Unit>()

    /** Called on the core thread. */
    fun publish(computer: LinkState.Connected?) {
        pending = computer
        screens.execute { observers.forEach { it(computer) } }
    }

    override fun observe(observer: (LinkState.Connected?) -> Unit) {
        observers += observer
        observer(pending)
    }

    override fun stopObserving(observer: (LinkState.Connected?) -> Unit) {
        observers -= observer
    }

    override fun save(profile: ComputerProfile) = core.post { answers().save(profile) }

    override fun dismiss(host: HostId) = core.post { answers().dismiss(host) }
}
