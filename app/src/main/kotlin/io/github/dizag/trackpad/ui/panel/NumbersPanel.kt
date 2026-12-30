package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.panel.PanelKey

/** The digits and what goes with them. */
class NumbersPanel(
    grid: KeyGrid,
    private val text: (Int) -> String,
    private val actions: KeyActions<PanelKey>,
) : KeyListener {
    init {
        val backspace = sign(PanelKey.BACKSPACE, R.string.key_backspace, R.string.key_backspace_description)
        val divide = sign(PanelKey.DIVIDE, R.string.key_divide, R.string.key_divide_description)
        val times = sign(PanelKey.TIMES, R.string.key_times, R.string.key_times_description)
        val minus = sign(PanelKey.MINUS, R.string.key_minus, R.string.key_minus_description)
        val plus = sign(PanelKey.PLUS, R.string.key_plus, R.string.key_plus_description)
        val comma = sign(PanelKey.COMMA, R.string.key_comma, R.string.key_comma_description)
        val point = sign(PanelKey.POINT, R.string.key_point, R.string.key_point_description)
        val enter = KeySpec(PanelKey.ENTER.ordinal, text(R.string.key_enter), weight = 2f, textSp = 20f)
        grid.show(
            listOf(
                KeyRow(listOf(backspace, divide, times, minus)),
                KeyRow(listOf(digit(PanelKey.N7), digit(PanelKey.N8), digit(PanelKey.N9), plus)),
                KeyRow(listOf(digit(PanelKey.N4), digit(PanelKey.N5), digit(PanelKey.N6), comma)),
                KeyRow(listOf(digit(PanelKey.N1), digit(PanelKey.N2), digit(PanelKey.N3), point)),
                KeyRow(listOf(digit(PanelKey.N0, weight = 2f), enter)),
            ),
            this,
        )
    }

    override fun keyDown(id: Int) = actions.keyDown(PanelKey.entries[id])

    override fun keyUp(id: Int) = actions.keyUp(PanelKey.entries[id])

    private fun digit(key: PanelKey, weight: Float = 1f) =
        KeySpec(key.ordinal, (key.ordinal - PanelKey.N0.ordinal).toString(), weight, textSp = 32f)

    private fun sign(key: PanelKey, label: Int, description: Int) =
        KeySpec(key.ordinal, text(label), description = text(description), textSp = 28f)
}
