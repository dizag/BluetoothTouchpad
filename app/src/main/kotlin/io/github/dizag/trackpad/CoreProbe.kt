package io.github.dizag.trackpad

import io.github.dizag.shared.Observed
import io.github.dizag.shared.TaskQueue
import io.github.dizag.trackpad.core.typing.ProbeRun
import io.github.dizag.trackpad.core.typing.ProbeState
import io.github.dizag.trackpad.ui.settings.ProbeControl

/** Starts the probe on the core thread; [state] is where it says how it goes. */
class CoreProbe(
    private val queue: TaskQueue,
    state: Observed<ProbeState>,
    private val run: () -> ProbeRun,
) : ProbeControl, Observed<ProbeState> by state {
    override fun start() = queue.post { run().start() }
}
