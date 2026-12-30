package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.panel.ClipboardCommand
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.ui.panel.KeyActions
import io.github.dizag.trackpad.ui.panel.PanelActions

/** Carries what is done on the panels from the screen's thread to [queue]. */
class CorePanelActions(
    private val queue: TaskQueue,
    /** Asked for only on the queue, where the target lives. */
    private val target: () -> PanelActions,
) : PanelActions, KeyActions<PanelKey> by CoreKeyActions(queue, target) {
    override fun toggle(m: PanelMod) = queue.post { target().toggle(m) }

    override fun clipboard(c: ClipboardCommand) = queue.post { target().clipboard(c) }

    override fun left() = queue.post { target().left() }
}
