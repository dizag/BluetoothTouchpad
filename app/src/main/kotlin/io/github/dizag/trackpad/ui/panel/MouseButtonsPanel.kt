package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.output.ButtonOut

/** The visible left and right button of the mouse, as two keys. */
class MouseButtonsPanel(
    grid: KeyGrid,
    private val text: (Int) -> String,
    private val buttons: ButtonOut,
) : KeyListener {
    init {
        grid.show(
            listOf(
                KeyRow(
                    listOf(
                        key(MouseButton.LEFT, R.string.left_button_label, R.string.left_button),
                        key(MouseButton.RIGHT, R.string.right_button_label, R.string.right_button),
                    ),
                ),
            ),
            this,
        )
    }

    override fun keyDown(id: Int) = buttons.button(MouseButton.entries[id], true)

    override fun keyUp(id: Int) = buttons.button(MouseButton.entries[id], false)

    private fun key(button: MouseButton, label: Int, description: Int) =
        KeySpec(button.ordinal, text(label), description = text(description), textSp = 14f)
}
