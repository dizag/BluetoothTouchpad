package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.typing.ProbeRun
import io.github.dizag.trackpad.core.typing.ProbeState
import io.github.dizag.trackpad.ui.ScreenValue
import io.github.dizag.trackpad.ui.settings.ProbeControl

/** Starts the probe on the core thread; [state] is where it says how it goes. */
class CoreProbe(
    private val queue: TaskQueue,
    private val state: ScreenValue<ProbeState>,
    private val run: () -> ProbeRun,
) : ProbeControl {
    override fun start() = queue.post { run().start() }

    override fun observe(observer: (ProbeState) -> Unit) = state.observe(observer)

    override fun stopObserving(observer: (ProbeState) -> Unit) = state.stopObserving(observer)
}
