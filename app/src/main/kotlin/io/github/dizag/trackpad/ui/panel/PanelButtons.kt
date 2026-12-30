package io.github.dizag.trackpad.ui.panel

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.panel.PanelId

/** The buttons of the panels: they tell which was pressed and show which panel is open. */
class PanelButtons(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    fun connect(onPanel: (PanelId) -> Unit) = BUTTONS.forEach { (id, panel) ->
        findViewById<View>(id).setOnClickListener { onPanel(panel) }
    }

    /** Lights the button of [shown]; the trackpad has none. */
    fun light(shown: PanelId) = BUTTONS.forEach { (id, panel) ->
        findViewById<View>(id).isActivated = panel == shown
    }

    private companion object {
        val BUTTONS = listOf(
            R.id.arrows_button to PanelId.ARROWS,
            R.id.numbers_button to PanelId.NUMBERS,
            R.id.letters_button to PanelId.LETTERS,
        )
    }
}
